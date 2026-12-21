package com.smashpoint.payment.controller;

import com.smashpoint.common.ApiException;
import com.smashpoint.common.ContactUtils;
import com.smashpoint.config.AppProperties;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.payment.beans.*;
import com.smashpoint.payment.beans.MockPaymentRequest;
import com.smashpoint.payment.beans.PaymentInitView;
import com.smashpoint.payment.beans.PaymentStatusView;
import com.smashpoint.payment.beans.RetryPaymentRequest;
import com.smashpoint.payment.beans.WebhookResponse;
import com.smashpoint.payment.entities.*;
import com.smashpoint.payment.repository.*;
import com.smashpoint.payment.repository.PaymentRepository;
import com.smashpoint.payment.service.*;
import com.smashpoint.payment.service.impl.*;
import com.smashpoint.payment.service.PaymentService;
import com.smashpoint.security.AuthUser;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final CurrentUserService currentUserService;
    private final AppProperties properties;

    @GetMapping("/orders/{orderNumber}/status")
    public ResponseEntity<PaymentStatusView> status(
            @PathVariable String orderNumber,
            @RequestParam(required = false) String contact) {
        requireAccess(orderNumber, contact);
        return ResponseEntity.ok(paymentService.status(orderNumber));
    }

    @PostMapping("/orders/{orderNumber}/retry")
    public ResponseEntity<PaymentInitView> retry(@PathVariable String orderNumber,
                                             @Valid @RequestBody RetryPaymentRequest request) {
        requireAccess(orderNumber, null);
        return ResponseEntity.ok(paymentService.retry(orderNumber, request.method()));
    }

    @PostMapping("/mock/{orderNumber}/complete")
    public ResponseEntity<PaymentStatusView> completeMock(@PathVariable String orderNumber,
                                                      @Valid @RequestBody MockPaymentRequest request) {
        if (!"mock".equalsIgnoreCase(properties.getPayment().getProvider())) {
            throw ApiException.badRequest("The mock payment gateway is disabled in this environment.");
        }
        requireAccess(orderNumber, null);
        return ResponseEntity.ok(paymentService.completeMockPayment(orderNumber, request.success(), request.note()));
    }

    @PostMapping("/webhook/razorpay")
    public ResponseEntity<WebhookResponse> razorpayWebhook(
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestHeader Map<String, String> headers) {
        return ResponseEntity.ok(paymentService.handleWebhook(rawBody, signature, headers));
    }

    /**
     * Allows a customer to view the payment page/status after returning from a gateway.
     * Guests may supply the contact they used at checkout instead of a session token.
     */
    private void requireAccess(String orderNumber, String guestContact) {
        AuthUser auth = currentUserService.currentOrNull();
        if (auth != null && auth.isStaff()) {
            return;
        }
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> ApiException.notFound("Order not found."));
        if (auth != null && auth.id() != null && order.getUser() != null
                && auth.id().equals(order.getUser().getId())) {
            return;
        }
        if (auth != null && auth.isGuest() && auth.guestContact() != null
                && (auth.guestContact().equalsIgnoreCase(order.getGuestEmail())
                || auth.guestContact().equals(order.getGuestPhone()))) {
            return;
        }
        if (guestContact != null) {
            String normalized = ContactUtils.normalize(guestContact);
            if (normalized.equalsIgnoreCase(order.getGuestEmail())
                    || normalized.equals(order.getGuestPhone())
                    || normalized.equalsIgnoreCase(order.getCustomerEmail())
                    || normalized.equals(order.getCustomerPhone())) {
                return;
            }
        }
        throw ApiException.forbidden("You do not have access to this payment.");
    }
}
