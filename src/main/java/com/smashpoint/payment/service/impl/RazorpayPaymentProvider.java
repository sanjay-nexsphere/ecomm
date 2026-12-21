package com.smashpoint.payment.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smashpoint.common.ApiException;
import com.smashpoint.config.AppProperties;
import com.smashpoint.order.entities.Order;
import com.smashpoint.payment.beans.*;
import com.smashpoint.payment.beans.InitResult;
import com.smashpoint.payment.beans.LinkStatus;
import com.smashpoint.payment.beans.RefundResult;
import com.smashpoint.payment.beans.WebhookEvent;
import com.smashpoint.payment.beans.WebhookOutcome;
import com.smashpoint.payment.controller.*;
import com.smashpoint.payment.entities.*;
import com.smashpoint.payment.entities.Payment;
import com.smashpoint.payment.entities.PaymentMethod;
import com.smashpoint.payment.entities.PaymentProviderType;
import com.smashpoint.payment.entities.Refund;
import com.smashpoint.payment.repository.*;
import com.smashpoint.payment.service.*;
import com.smashpoint.payment.service.PaymentProvider;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Razorpay Payment Links integration. Payment Links provide a hosted checkout URL that
 * works in a browser and in a mobile WebView, covering UPI, cards, netbanking and wallets.
 * Webhooks are the source of truth; the reconciliation job is a safety net for missed
 * webhooks.
 */
@Component
@Slf4j
public class RazorpayPaymentProvider implements PaymentProvider {

    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public RazorpayPaymentProvider(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder()
                .baseUrl(properties.getRazorpay().getApiBase())
                .build();
    }

    @Override
    public PaymentProviderType type() {
        return PaymentProviderType.RAZORPAY;
    }

    @Override
    public InitResult createPayment(Order order, Payment payment, PaymentMethod method) {
        requireConfigured();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("amount", payment.getAmount());
        body.put("currency", payment.getCurrency());
        body.put("accept_partial", false);
        body.put("reference_id", order.getOrderNumber());
        body.put("description", "SmashPoint order " + order.getOrderNumber());
        Map<String, Object> customer = new LinkedHashMap<>();
        String name = order.getCustomerName() != null ? order.getCustomerName() : order.displayName();
        String email = order.getContactEmail();
        String phone = order.getContactPhone();
        if (name != null) {
            customer.put("name", name);
        }
        if (email != null) {
            customer.put("email", email);
        }
        if (phone != null) {
            customer.put("contact", phone);
        }
        if (!customer.isEmpty()) {
            body.put("customer", customer);
        }
        body.put("notify", Map.of("email", email != null, "sms", phone != null));
        body.put("reminder_enable", false);
        body.put("callback_url", properties.getFrontendUrl() + "/payment/" + order.getOrderNumber());
        body.put("callback_method", "get");
        body.put("notes", Map.of("orderNumber", order.getOrderNumber(), "paymentId",
                payment.getId() == null ? "" : String.valueOf(payment.getId())));
        if (order.getReservationExpiresAt() != null) {
            body.put("expire_by", order.getReservationExpiresAt().getEpochSecond());
        }
        try {
            JsonNode response = post("/payment_links", body);
            String linkId = response.path("id").asText(null);
            String shortUrl = response.path("short_url").asText(null);
            if (linkId == null || shortUrl == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR",
                        "The payment gateway did not return a checkout link. Please try again.");
            }
            Instant expiresAt = order.getReservationExpiresAt();
            long expireBy = response.path("expire_by").asLong(0);
            if (expireBy > 0) {
                expiresAt = Instant.ofEpochSecond(expireBy);
            }
            return new InitResult(linkId, shortUrl, expiresAt,
                    "Opening the Razorpay secure checkout.");
        } catch (ApiException ex) {
            throw ex;
        } catch (RestClientResponseException ex) {
            log.warn("Razorpay payment link creation failed: {} {}", ex.getStatusCode(),
                    ex.getResponseBodyAsString());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR",
                    providerMessage(ex.getResponseBodyAsString(),
                            "We could not start the payment. Please try again."));
        } catch (Exception ex) {
            log.error("Razorpay payment link creation failed", ex);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR",
                    "We could not reach the payment gateway. Please try again.");
        }
    }

    @Override
    public RefundResult refund(Order order, Payment payment, Refund refund) {
        requireConfigured();
        if (payment.getProviderPaymentId() == null || payment.getProviderPaymentId().isBlank()) {
            return new RefundResult(null, false,
                    "Razorpay payment reference is missing for this order.");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("amount", refund.getAmount());
        body.put("speed", "normal");
        body.put("notes", Map.of("orderNumber", order.getOrderNumber(),
                "reason", refund.getReason() == null ? "Customer refund" : refund.getReason()));
        try {
            JsonNode response = post("/payments/" + payment.getProviderPaymentId() + "/refund", body);
            String refundId = response.path("id").asText(null);
            String status = response.path("status").asText("");
            boolean completed = "processed".equalsIgnoreCase(status);
            return new RefundResult(refundId, completed,
                    completed ? null : "Refund is being processed by the bank.");
        } catch (RestClientResponseException ex) {
            log.warn("Razorpay refund failed for {}: {} {}", order.getOrderNumber(), ex.getStatusCode(),
                    ex.getResponseBodyAsString());
            return new RefundResult(null, false,
                    providerMessage(ex.getResponseBodyAsString(), "The refund could not be initiated."));
        } catch (Exception ex) {
            log.error("Razorpay refund failed for {}", order.getOrderNumber(), ex);
            return new RefundResult(null, false, "The payment gateway could not be reached.");
        }
    }

    @Override
    public WebhookEvent parseWebhook(String rawBody, String signature, Map<String, String> headers) {
        if (properties.getRazorpay().getWebhookSecret() == null
                || properties.getRazorpay().getWebhookSecret().isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "WEBHOOK_NOT_CONFIGURED",
                    "Razorpay webhooks are not configured.");
        }
        if (signature == null || !verifySignature(rawBody, signature)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WEBHOOK_SIGNATURE",
                    "The webhook signature is invalid.");
        }
        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String event = root.path("event").asText("");
            String eventId = headers != null && headers.get("X-Razorpay-Event-Id") != null
                    ? headers.get("X-Razorpay-Event-Id")
                    : root.path("id").asText(null);
            String providerOrderId = null;
            String providerPaymentId = null;
            String providerRefundId = null;
            long amount = 0;
            String failure = null;
            switch (event) {
                case "payment_link.paid" -> {
                    JsonNode link = root.path("payload").path("payment_link").path("entity");
                    JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
                    providerOrderId = link.path("id").asText(null);
                    providerPaymentId = paymentEntity.path("id").asText(null);
                    amount = paymentEntity.path("amount").asLong(link.path("amount").asLong(0));
                    return new WebhookEvent(eventId, providerOrderId, providerPaymentId, null,
                            WebhookOutcome.PAID, amount, null);
                }
                case "payment_link.cancelled" -> {
                    JsonNode link = root.path("payload").path("payment_link").path("entity");
                    providerOrderId = link.path("id").asText(null);
                    return new WebhookEvent(eventId, providerOrderId, null, null,
                            WebhookOutcome.CANCELLED, link.path("amount").asLong(0), "Checkout cancelled");
                }
                case "payment_link.expired" -> {
                    JsonNode link = root.path("payload").path("payment_link").path("entity");
                    providerOrderId = link.path("id").asText(null);
                    return new WebhookEvent(eventId, providerOrderId, null, null,
                            WebhookOutcome.EXPIRED, link.path("amount").asLong(0), "Payment link expired");
                }
                case "payment.failed" -> {
                    JsonNode entity = root.path("payload").path("payment").path("entity");
                    providerPaymentId = entity.path("id").asText(null);
                    providerOrderId = entity.path("payment_link_id").asText(null);
                    amount = entity.path("amount").asLong(0);
                    failure = entity.path("error_description").asText("Payment failed");
                    return new WebhookEvent(eventId, providerOrderId, providerPaymentId, null,
                            WebhookOutcome.FAILED, amount, failure);
                }
                case "payment.captured" -> {
                    JsonNode entity = root.path("payload").path("payment").path("entity");
                    providerPaymentId = entity.path("id").asText(null);
                    providerOrderId = entity.path("payment_link_id").asText(null);
                    amount = entity.path("amount").asLong(0);
                    return new WebhookEvent(eventId, providerOrderId, providerPaymentId, null,
                            WebhookOutcome.PAID, amount, null);
                }
                case "refund.processed" -> {
                    JsonNode entity = root.path("payload").path("refund").path("entity");
                    providerRefundId = entity.path("id").asText(null);
                    providerPaymentId = entity.path("payment_id").asText(null);
                    amount = entity.path("amount").asLong(0);
                    return new WebhookEvent(eventId, null, providerPaymentId, providerRefundId,
                            WebhookOutcome.REFUND_PROCESSED, amount, null);
                }
                default -> {
                    return new WebhookEvent(eventId, null, null, null,
                            WebhookOutcome.IGNORED, 0, event);
                }
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WEBHOOK_PAYLOAD",
                    "The webhook payload could not be read.");
        }
    }

    @Override
    public LinkStatus fetchLink(String providerOrderId) {
        if (!isConfigured() || providerOrderId == null || providerOrderId.isBlank()) {
            return null;
        }
        try {
            JsonNode node = get("/payment_links/" + providerOrderId);
            String status = node.path("status").asText("");
            String paymentId = null;
            JsonNode payments = node.path("payments");
            if (payments.isArray() && !payments.isEmpty()) {
                JsonNode first = payments.get(0);
                if (first.isTextual()) {
                    paymentId = first.asText();
                } else {
                    paymentId = first.path("payment_id").asText(first.path("id").asText(null));
                }
            }
            return new LinkStatus(status, paymentId, node.path("amount").asLong(0));
        } catch (Exception ex) {
            log.debug("Could not reconcile Razorpay payment link {}: {}", providerOrderId, ex.getMessage());
            return null;
        }
    }

    private JsonNode post(String path, Map<String, Object> body) {
        String response = restClient.post()
                .uri(path)
                .header("Authorization", basicAuth())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);
        try {
            return objectMapper.readTree(response == null ? "{}" : response);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR",
                    "The payment gateway returned an unreadable response.");
        }
    }

    private JsonNode get(String path) throws Exception {
        String response = restClient.get()
                .uri(path)
                .header("Authorization", basicAuth())
                .retrieve()
                .body(String.class);
        return objectMapper.readTree(response == null ? "{}" : response);
    }

    private String basicAuth() {
        String credentials = properties.getRazorpay().getKeyId() + ":"
                + properties.getRazorpay().getKeySecret();
        return "Basic " + java.util.Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }

    private boolean verifySignature(String rawBody, String signature) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getRazorpay().getWebhookSecret()
                    .getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8));
            String expected = String.format("%064x", new BigInteger(1, digest));
            return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            return false;
        }
    }

    private String providerMessage(String body, String fallback) {
        try {
            JsonNode node = objectMapper.readTree(body == null ? "{}" : body);
            String description = node.path("error").path("description").asText(null);
            return description == null || description.isBlank() ? fallback : description;
        } catch (Exception ex) {
            return fallback;
        }
    }

    private boolean isConfigured() {
        return properties.getRazorpay().getKeyId() != null
                && !properties.getRazorpay().getKeyId().isBlank()
                && properties.getRazorpay().getKeySecret() != null
                && !properties.getRazorpay().getKeySecret().isBlank();
    }

    private void requireConfigured() {
        if (!isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "PAYMENT_NOT_CONFIGURED",
                    "Online payments are not configured yet. Please choose cash on delivery or try again later.");
        }
    }
}
