package com.smashpoint.payment.service.impl;

import com.smashpoint.common.ApiException;
import com.smashpoint.config.AppProperties;
import com.smashpoint.content.entities.DeliveryPincode;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.notification.entities.NotificationTypes;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.notification.service.NotificationVariables;
import com.smashpoint.order.beans.Result;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderEvent;
import com.smashpoint.order.entities.OrderEventType;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.entities.PaymentStatus;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.order.service.OrderFinalizer;
import com.smashpoint.payment.beans.*;
import com.smashpoint.payment.beans.InitResult;
import com.smashpoint.payment.beans.LinkStatus;
import com.smashpoint.payment.beans.PaymentAttemptView;
import com.smashpoint.payment.beans.PaymentInitView;
import com.smashpoint.payment.beans.PaymentStatusView;
import com.smashpoint.payment.beans.RefundResult;
import com.smashpoint.payment.beans.WebhookEvent;
import com.smashpoint.payment.beans.WebhookOutcome;
import com.smashpoint.payment.beans.WebhookResponse;
import com.smashpoint.payment.controller.*;
import com.smashpoint.payment.entities.*;
import com.smashpoint.payment.entities.Payment;
import com.smashpoint.payment.entities.PaymentAttemptStatus;
import com.smashpoint.payment.entities.PaymentMethod;
import com.smashpoint.payment.entities.PaymentProviderType;
import com.smashpoint.payment.entities.Refund;
import com.smashpoint.payment.entities.RefundStatus;
import com.smashpoint.payment.repository.*;
import com.smashpoint.payment.repository.PaymentRepository;
import com.smashpoint.payment.repository.RefundRepository;
import com.smashpoint.payment.service.*;
import com.smashpoint.payment.service.impl.*;
import com.smashpoint.payment.service.PaymentProvider;
import com.smashpoint.payment.service.PaymentService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final AppProperties properties;
    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final OrderRepository orderRepository;
    private final OrderFinalizer orderFinalizer;
    private final ContentService contentService;
    private final NotificationService notificationService;
    private final List<PaymentProvider> providers;

    // ------------------------------------------------------------------ initiation

    @Transactional
    public PaymentInitView initiate(Order order, PaymentMethod method) {
        if (method == PaymentMethod.COD) {
            throw ApiException.badRequest("Cash on delivery is confirmed separately.");
        }
        if (order.getStatus() != OrderStatus.PAYMENT_PENDING && order.getStatus() != OrderStatus.FAILED) {
            throw ApiException.conflict("ORDER_NOT_PAYABLE", "This order can no longer be paid online.");
        }
        if (order.getReservationExpiresAt() != null
                && order.getReservationExpiresAt().isBefore(Instant.now())) {
            throw ApiException.conflict("PAYMENT_WINDOW_EXPIRED",
                    "The payment window expired. Please place the order again.");
        }
        PaymentProvider provider = activeProvider();
        int attempt = (int) paymentRepository.countByOrderId(order.getId()) + 1;
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setProvider(provider.type());
        payment.setMethod(method);
        payment.setAmount(order.getTotal());
        payment.setCurrency("INR");
        payment.setAttemptNumber(attempt);
        payment.setStatus(PaymentAttemptStatus.CREATED);
        payment.setIdempotencyKey(order.getOrderNumber() + ":PAY:" + attempt);
        paymentRepository.save(payment);
        try {
            InitResult result = provider.createPayment(order, payment, method);
            payment.setProviderOrderId(result.providerOrderId());
            payment.setCheckoutUrl(result.checkoutUrl());
            payment.setExpiresAt(result.expiresAt());
            payment.setStatus(PaymentAttemptStatus.PENDING);
            payment.setNotes(result.message());
            paymentRepository.save(payment);
            order.setPaymentMethod(method);
            order.setPaymentStatus(PaymentStatus.PENDING);
            if (order.getStatus() == OrderStatus.FAILED) {
                order.setStatus(OrderStatus.PAYMENT_PENDING);
            }
            orderRepository.save(order);
            order.getEvents().add(OrderEvent.of(order, attempt > 1
                            ? OrderEventType.PAYMENT_RETRY
                            : OrderEventType.PAYMENT_PENDING,
                    "Secure " + method.name().toLowerCase() + " payment started (attempt " + attempt + ").",
                    "system"));
            return initView(payment);
        } catch (RuntimeException ex) {
            payment.setStatus(PaymentAttemptStatus.FAILED);
            payment.setFailureReason(ex.getMessage());
            paymentRepository.save(payment);
            log.warn("Payment initiation failed for {}: {}", order.getOrderNumber(), ex.getMessage());
            throw ex instanceof ApiException apiException ? apiException : new ApiException(
                    HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR",
                    "We could not start the payment. Please try again.");
        }
    }

    @Transactional
    public Payment createCodAttempt(Order order) {
        int attempt = (int) paymentRepository.countByOrderId(order.getId()) + 1;
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setProvider(PaymentProviderType.MOCK);
        payment.setMethod(PaymentMethod.COD);
        payment.setAmount(order.getTotal());
        payment.setCurrency("INR");
        payment.setAttemptNumber(attempt);
        payment.setStatus(PaymentAttemptStatus.CREATED);
        payment.setProviderOrderId("cod_" + order.getOrderNumber() + "_" + attempt);
        payment.setIdempotencyKey(order.getOrderNumber() + ":COD:" + attempt);
        payment.setNotes("Cash on delivery. Collect the full amount at the doorstep.");
        paymentRepository.save(payment);
        return payment;
    }

    @Transactional
    public PaymentInitView retry(String orderNumber, PaymentMethod method) {
        Order order = requireOrder(orderNumber);
        if (order.getStatus() != OrderStatus.PAYMENT_PENDING) {
            throw ApiException.conflict("ORDER_NOT_PAYABLE", "This order can no longer be paid online.");
        }
        if (order.getReservationExpiresAt() != null
                && order.getReservationExpiresAt().isBefore(Instant.now())) {
            orderFinalizer.expirePendingOrder(order.getId());
            throw ApiException.conflict("PAYMENT_WINDOW_EXPIRED",
                    "The payment window expired. Please place the order again.");
        }
        if (method == PaymentMethod.COD) {
            DeliveryPincode pincode = contentService.requireServiceable(order.getShippingAddress().getPincode());
            if (!pincode.isCodAvailable()) {
                throw ApiException.badRequest("Cash on delivery is not available for this PIN code.");
            }
            if (order.getTotal() > contentService.settings().getCodOrderLimit()) {
                throw ApiException.badRequest("Cash on delivery is not available for orders above Rs. "
                        + contentService.settings().getCodOrderLimit() / 100 + ".");
            }
            closePendingAttempts(order, null, "Customer switched to cash on delivery.");
            order.setPaymentMethod(PaymentMethod.COD);
            orderRepository.save(order);
            Payment cod = createCodAttempt(order);
            Result result = orderFinalizer.confirmCod(order, cod, "customer");
            if (!result.confirmed()) {
                throw ApiException.conflict("RESERVATION_LOST", result.message());
            }
            return new PaymentInitView(cod.getId(), order.getOrderNumber(), order.getTotal(),
                    "INR", cod.getProvider().name(), PaymentMethod.COD.name(), cod.getStatus().name(),
                    null, cod.getProviderOrderId(), null, "Cash on delivery confirmed.");
        }
        order.setReservationExpiresAt(Instant.now()
                .plusSeconds(properties.getPayment().getReservationMinutes() * 60L));
        orderRepository.save(order);
        return initiate(order, method);
    }

    // ------------------------------------------------------------------ status

    @Transactional(readOnly = true)
    public PaymentStatusView status(String orderNumber) {
        Order order = requireOrder(orderNumber);
        List<Payment> attempts = paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId());
        Payment active = attempts.stream()
                .filter(p -> p.getStatus() == PaymentAttemptStatus.PENDING)
                .findFirst().orElse(null);
        long paid = attempts.stream()
                .filter(p -> p.getStatus() == PaymentAttemptStatus.CAPTURED)
                .mapToLong(Payment::getAmount).sum();
        boolean expired = order.getReservationExpiresAt() != null
                && order.getReservationExpiresAt().isBefore(Instant.now())
                && order.getStatus() == OrderStatus.PAYMENT_PENDING;
        boolean paidOrder = order.isPaid() || order.getPaymentStatus() == PaymentStatus.COD_PENDING;
        return new PaymentStatusView(
                order.getOrderNumber(), order.getStatus().name(), order.getPaymentStatus().name(),
                order.getPaymentMethod() == null ? null : order.getPaymentMethod().name(),
                order.getTotal(), paid, order.getRefundedAmount(),
                order.getStatus() == OrderStatus.PAYMENT_PENDING && !expired, paidOrder, expired,
                order.getReservationExpiresAt(),
                attempts.stream().map(this::attemptView).toList(),
                active == null ? null : initView(active)
        );
    }

    // ------------------------------------------------------------------ mock gateway

    @Transactional
    public PaymentStatusView completeMockPayment(String orderNumber, boolean success,
                                                             String note) {
        Order order = requireOrder(orderNumber);
        Payment payment = paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId()).stream()
                .filter(p -> p.getProvider() == PaymentProviderType.MOCK
                        && p.getMethod() != PaymentMethod.COD)
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("No mock payment attempt found for this order."));
        if (payment.getStatus() == PaymentAttemptStatus.CAPTURED) {
            return status(orderNumber);
        }
        if (payment.getStatus() == PaymentAttemptStatus.EXPIRED
                || payment.getStatus() == PaymentAttemptStatus.CANCELLED) {
            throw ApiException.conflict("PAYMENT_ATTEMPT_CLOSED",
                    "This payment attempt is closed. Start a new payment.");
        }
        if (success) {
            payment.setStatus(PaymentAttemptStatus.CAPTURED);
            payment.setProviderPaymentId("mockpay_" + UUID.randomUUID().toString().replace("-", ""));
            payment.setPaidAt(Instant.now());
            payment.setNotes(note == null ? "Mock payment captured." : note);
            paymentRepository.save(payment);
            Result result = orderFinalizer.confirmPrepaid(order, payment, "mock-gateway");
            if (!result.confirmed()) {
                refundCapturedPayment(order, payment, payment.getAmount(),
                        "We could not fulfil the order because the reserved stock was released.",
                        "system", "AUTO-REFUND-" + order.getOrderNumber() + "-" + payment.getId());
                order.setStatus(OrderStatus.REFUNDED);
                order.setCancelReason("Payment captured after the stock reservation expired. "
                        + "The amount has been refunded automatically.");
                orderRepository.save(order);
                notifyPaymentIssue(order, NotificationTypes.PAYMENT_REFUNDED);
                throw ApiException.conflict("ORDER_REFUNDED", "The reserved stock was no longer available, "
                        + "so your payment has been refunded automatically.");
            }
            closePendingAttempts(order, payment, "Another payment attempt succeeded.");
            return status(orderNumber);
        }
        payment.setStatus(PaymentAttemptStatus.FAILED);
        payment.setFailureReason(note == null ? "Mock payment declined by the customer." : note);
        paymentRepository.save(payment);
        if (order.getStatus() == OrderStatus.PAYMENT_PENDING) {
            order.setPaymentStatus(PaymentStatus.FAILED);
            order.getEvents().add(OrderEvent.of(order, OrderEventType.PAYMENT_FAILED,
                    "Payment attempt " + payment.getAttemptNumber() + " failed. You can retry.",
                    "system"));
            orderRepository.save(order);
            notifyPaymentIssue(order, NotificationTypes.PAYMENT_FAILED);
        }
        return status(orderNumber);
    }

    // ------------------------------------------------------------------ webhooks

    @Transactional
    public WebhookResponse handleWebhook(String rawBody, String signature,
                                                     Map<String, String> headers) {
        PaymentProvider provider = providers.stream()
                .filter(p -> p.type() == PaymentProviderType.RAZORPAY)
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                        "PAYMENT_NOT_CONFIGURED", "Razorpay is not configured."));
        WebhookEvent event = provider.parseWebhook(rawBody, signature, headers);
        if (event == null || event.outcome() == WebhookOutcome.IGNORED) {
            return new WebhookResponse(true, "Event ignored.");
        }
        if (event.eventId() != null && event.outcome() != WebhookOutcome.REFUND_PROCESSED
                && paymentRepository.existsByProviderEventId(event.eventId())) {
            return new WebhookResponse(true, "Duplicate event.");
        }
        return switch (event.outcome()) {
            case PAID -> handlePaidEvent(event);
            case FAILED -> handleFailedEvent(event);
            case EXPIRED, CANCELLED -> handleClosedEvent(event);
            case REFUND_PROCESSED -> handleRefundEvent(event);
            case IGNORED -> new WebhookResponse(true, "Event ignored.");
        };
    }

    private WebhookResponse handlePaidEvent(WebhookEvent event) {
        Payment payment = findPayment(event.providerOrderId(), event.providerPaymentId());
        if (payment == null) {
            log.warn("Razorpay payment event {} does not match a known payment", event.eventId());
            return new WebhookResponse(false, "Payment not found.");
        }
        Order order = payment.getOrder();
        if (payment.getStatus() == PaymentAttemptStatus.CAPTURED) {
            return new WebhookResponse(true, "Payment already captured.");
        }
        if (event.amount() > 0 && event.amount() != payment.getAmount()) {
            log.error("Payment amount mismatch for {}: expected {}, got {}", order.getOrderNumber(),
                    payment.getAmount(), event.amount());
            return new WebhookResponse(false, "Amount mismatch.");
        }
        payment.setProviderPaymentId(event.providerPaymentId());
        payment.setProviderEventId(event.eventId());
        payment.setStatus(PaymentAttemptStatus.CAPTURED);
        payment.setPaidAt(Instant.now());
        payment.setFailureReason(null);
        paymentRepository.save(payment);

        if (order.isPaid() || order.getPaymentStatus() == PaymentStatus.COD_PENDING
                || order.getStatus() == OrderStatus.CONFIRMED || order.getStatus() == OrderStatus.PACKED
                || order.getStatus() == OrderStatus.SHIPPED || order.getStatus() == OrderStatus.DELIVERED) {
            refundCapturedPayment(order, payment, event.amount() > 0 ? event.amount() : payment.getAmount(),
                    "Duplicate payment received for an already confirmed order.",
                    "system", "DUP-REFUND-" + payment.getId());
            return new WebhookResponse(true, "Duplicate payment refunded.");
        }
        Result result = orderFinalizer.confirmPrepaid(order, payment, "razorpay-webhook");
        if (!result.confirmed()) {
            refundCapturedPayment(order, payment, payment.getAmount(),
                    "Reserved stock was released before payment confirmation.",
                    "system", "AUTO-REFUND-" + order.getOrderNumber() + "-" + payment.getId());
            order.setStatus(OrderStatus.REFUNDED);
            order.setCancelReason("The reserved stock was no longer available, so the payment was refunded.");
            orderRepository.save(order);
            notifyPaymentIssue(order, NotificationTypes.PAYMENT_REFUNDED);
            return new WebhookResponse(true, "Payment captured after reservation expiry; refunded.");
        }
        closePendingAttempts(order, payment, "Another payment attempt succeeded.");
        return new WebhookResponse(true, "Payment captured and order confirmed.");
    }

    private WebhookResponse handleFailedEvent(WebhookEvent event) {
        Payment payment = findPayment(event.providerOrderId(), event.providerPaymentId());
        if (payment == null) {
            return new WebhookResponse(true, "No matching payment attempt.");
        }
        if (payment.getStatus() == PaymentAttemptStatus.CAPTURED) {
            return new WebhookResponse(true, "Payment already captured.");
        }
        payment.setStatus(PaymentAttemptStatus.FAILED);
        payment.setFailureReason(event.failureReason() == null ? "Payment failed." : event.failureReason());
        paymentRepository.save(payment);
        Order order = payment.getOrder();
        if (order.getStatus() == OrderStatus.PAYMENT_PENDING) {
            order.setPaymentStatus(PaymentStatus.FAILED);
            order.getEvents().add(OrderEvent.of(order, OrderEventType.PAYMENT_FAILED,
                    "Payment attempt " + payment.getAttemptNumber() + " failed. You can retry.",
                    "system"));
            orderRepository.save(order);
        }
        return new WebhookResponse(true, "Failure recorded.");
    }

    private WebhookResponse handleClosedEvent(WebhookEvent event) {
        Payment payment = findPayment(event.providerOrderId(), event.providerPaymentId());
        if (payment == null || payment.getStatus() == PaymentAttemptStatus.CAPTURED) {
            return new WebhookResponse(true, "Nothing to update.");
        }
        payment.setStatus(event.outcome() == WebhookOutcome.EXPIRED
                ? PaymentAttemptStatus.EXPIRED : PaymentAttemptStatus.CANCELLED);
        payment.setFailureReason(event.failureReason());
        paymentRepository.save(payment);
        return new WebhookResponse(true, "Payment attempt closed.");
    }

    private WebhookResponse handleRefundEvent(WebhookEvent event) {
        Refund refund = event.providerRefundId() == null ? null
                : refundRepository.findByProviderRefundId(event.providerRefundId()).orElse(null);
        if (refund == null) {
            return new WebhookResponse(true, "Refund not tracked.");
        }
        if (refund.getStatus() == RefundStatus.COMPLETED) {
            return new WebhookResponse(true, "Refund already completed.");
        }
        completeRefund(refund, "Refund processed by Razorpay.");
        return new WebhookResponse(true, "Refund completed.");
    }

    // ------------------------------------------------------------------ refunds

    @Transactional
    public Refund refundOrder(Order order, long amount, String reason, String actor, String idempotencyKey) {
        if (order.getRefundedAmount() + amount > order.getTotal()) {
            throw ApiException.badRequest("The refund amount exceeds the refundable balance.");
        }
        Payment payment = paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId()).stream()
                .filter(p -> p.getStatus() == PaymentAttemptStatus.CAPTURED)
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest(
                        "No captured payment exists for this order. Cash on delivery orders can only be "
                                + "refunded after delivery."));
        return refundCapturedPayment(order, payment, amount, reason, actor, idempotencyKey);
    }

    @Transactional
    public Refund refundCapturedPayment(Order order, Payment payment, long amount, String reason,
                                        String actor, String idempotencyKey) {
        if (amount <= 0) {
            throw ApiException.badRequest("Refund amount must be greater than zero.");
        }
        if (idempotencyKey != null) {
            Refund existing = refundRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
            if (existing != null) {
                return existing;
            }
        }
        Refund refund = new Refund();
        refund.setOrder(order);
        refund.setPayment(payment);
        refund.setAmount(amount);
        refund.setReason(reason == null ? "Customer refund" : reason);
        refund.setRequestedBy(actor);
        refund.setIdempotencyKey(idempotencyKey);
        refund.setStatus(RefundStatus.PROCESSING);
        refundRepository.save(refund);
        order.getEvents().add(OrderEvent.of(order, OrderEventType.REFUND_INITIATED,
                "Refund of Rs. " + amount / 100 + " initiated. " + refund.getReason(), actor));

        if (payment.getMethod() == PaymentMethod.COD) {
            refund.setStatus(RefundStatus.PENDING);
            refund.setFailureReason("Cash on delivery refund. Complete the bank/UPI transfer and mark it processed.");
            refundRepository.save(refund);
            orderRepository.save(order);
            notifyRefund(order, amount, NotificationTypes.REFUND_INITIATED);
            return refund;
        }
        PaymentProvider provider = providerFor(payment.getProvider());
        RefundResult result = provider.refund(order, payment, refund);
        refund.setProviderRefundId(result.providerRefundId());
        if (result.failureReason() != null && !result.completed()) {
            refund.setStatus(RefundStatus.FAILED);
            refund.setFailureReason(result.failureReason());
            refundRepository.save(refund);
            order.getEvents().add(OrderEvent.of(order, OrderEventType.NOTE,
                    "Refund attempt failed: " + result.failureReason(), actor));
            orderRepository.save(order);
            notifyRefund(order, amount, NotificationTypes.REFUND_FAILED);
            return refund;
        }
        if (result.completed()) {
            refund.setStatus(RefundStatus.COMPLETED);
            refund.setProcessedAt(Instant.now());
            refund.setFailureReason(null);
            refundRepository.save(refund);
            applyRefundAccounting(refund);
            order.getEvents().add(OrderEvent.of(order, OrderEventType.REFUND_COMPLETED,
                    "Refund of Rs. " + amount / 100 + " completed.", actor));
            orderRepository.save(order);
            notifyRefund(order, amount, NotificationTypes.REFUND_COMPLETED);
        } else {
            refund.setStatus(RefundStatus.PROCESSING);
            refund.setFailureReason(result.failureReason());
            refundRepository.save(refund);
            orderRepository.save(order);
            notifyRefund(order, amount, NotificationTypes.REFUND_INITIATED);
        }
        return refund;
    }

    @Transactional
    public Refund retryRefund(Long refundId) {
        Refund refund = refundRepository.findById(refundId)
                .orElseThrow(() -> ApiException.notFound("Refund not found."));
        if (refund.getStatus() == RefundStatus.COMPLETED) {
            return refund;
        }
        Payment payment = refund.getPayment();
        if (payment.getMethod() == PaymentMethod.COD) {
            return markRefundProcessed(refundId, "Manual COD refund completed.");
        }
        PaymentProvider provider = providerFor(payment.getProvider());
        RefundResult result = provider.refund(refund.getOrder(), payment, refund);
        refund.setProviderRefundId(result.providerRefundId());
        if (result.failureReason() != null && !result.completed()) {
            refund.setStatus(RefundStatus.FAILED);
            refund.setFailureReason(result.failureReason());
            refundRepository.save(refund);
            return refund;
        }
        if (result.completed()) {
            completeRefund(refund, "Retry completed.");
        } else {
            refund.setStatus(RefundStatus.PROCESSING);
            refund.setFailureReason(result.failureReason());
            refundRepository.save(refund);
        }
        return refund;
    }

    @Transactional
    public Refund markRefundProcessed(Long refundId, String note) {
        Refund refund = refundRepository.findById(refundId)
                .orElseThrow(() -> ApiException.notFound("Refund not found."));
        if (refund.getStatus() == RefundStatus.COMPLETED) {
            return refund;
        }
        if (refund.getProviderRefundId() == null) {
            refund.setProviderRefundId("manual_" + refund.getId());
        }
        refund.setFailureReason(note);
        completeRefund(refund, note);
        return refund;
    }

    private void completeRefund(Refund refund, String note) {
        refund.setStatus(RefundStatus.COMPLETED);
        refund.setProcessedAt(Instant.now());
        refundRepository.save(refund);
        applyRefundAccounting(refund);
        Order order = refund.getOrder();
        order.getEvents().add(OrderEvent.of(order, OrderEventType.REFUND_COMPLETED,
                "Refund of Rs. " + refund.getAmount() / 100 + " completed. "
                        + (note == null ? "" : note), "system"));
        orderRepository.save(order);
        notifyRefund(order, refund.getAmount(), NotificationTypes.REFUND_COMPLETED);
    }

    private void applyRefundAccounting(Refund refund) {
        if (refund.isAccounted()) {
            return;
        }
        Order order = refund.getOrder();
        long refunded = order.getRefundedAmount() + refund.getAmount();
        order.setRefundedAmount(refunded);
        if (refunded >= order.getTotal()) {
            order.setPaymentStatus(PaymentStatus.REFUNDED);
            if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.FAILED
                    || order.getStatus() == OrderStatus.RTO) {
                order.setStatus(OrderStatus.REFUNDED);
            }
        } else {
            order.setPaymentStatus(PaymentStatus.PARTIALLY_REFUNDED);
        }
        refund.setAccounted(true);
        refundRepository.save(refund);
        orderRepository.save(order);
    }

    // ------------------------------------------------------------------ reconciliation

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void reconcileAttempt(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId).orElse(null);
        if (payment == null || payment.getStatus() != PaymentAttemptStatus.PENDING
                || payment.getProvider() != PaymentProviderType.RAZORPAY
                || payment.getProviderOrderId() == null) {
            return;
        }
        PaymentProvider provider = providerFor(PaymentProviderType.RAZORPAY);
        LinkStatus link = provider.fetchLink(payment.getProviderOrderId());
        if (link == null) {
            return;
        }
        if ("paid".equalsIgnoreCase(link.status()) && link.providerPaymentId() != null) {
            WebhookEvent event = new WebhookEvent(
                    "reconcile-" + payment.getProviderOrderId() + "-" + link.providerPaymentId(),
                    payment.getProviderOrderId(), link.providerPaymentId(), null,
                    WebhookOutcome.PAID, link.amount(), null);
            handlePaidEvent(event);
        } else if ("expired".equalsIgnoreCase(link.status()) || "cancelled".equalsIgnoreCase(link.status())) {
            payment.setStatus("expired".equalsIgnoreCase(link.status())
                    ? PaymentAttemptStatus.EXPIRED : PaymentAttemptStatus.CANCELLED);
            paymentRepository.save(payment);
        }
    }

    @Transactional(readOnly = true)
    public List<Long> pendingRazorpayPaymentIds() {
        return paymentRepository.findTop50ByProviderAndStatusOrderByCreatedAtDesc(
                        PaymentProviderType.RAZORPAY, PaymentAttemptStatus.PENDING)
                .stream().map(Payment::getId).toList();
    }

    // ------------------------------------------------------------------ helpers

    private PaymentProvider activeProvider() {
        String configured = properties.getPayment().getProvider();
        PaymentProviderType type = "razorpay".equalsIgnoreCase(configured)
                ? PaymentProviderType.RAZORPAY : PaymentProviderType.MOCK;
        return providerFor(type);
    }

    private PaymentProvider providerFor(PaymentProviderType type) {
        return providers.stream().filter(p -> p.type() == type).findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                        "PAYMENT_NOT_CONFIGURED", "The selected payment provider is not available."));
    }

    private Payment findPayment(String providerOrderId, String providerPaymentId) {
        if (providerOrderId != null) {
            Payment byOrder = paymentRepository.findByProviderOrderId(providerOrderId).orElse(null);
            if (byOrder != null) {
                return byOrder;
            }
        }
        if (providerPaymentId != null) {
            return paymentRepository.findByProviderPaymentId(providerPaymentId).orElse(null);
        }
        return null;
    }

    private void closePendingAttempts(Order order, Payment successful, String reason) {
        for (Payment attempt : paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId())) {
            if (attempt.getStatus() == PaymentAttemptStatus.PENDING
                    || attempt.getStatus() == PaymentAttemptStatus.CREATED) {
                if (successful != null && attempt.getId().equals(successful.getId())) {
                    continue;
                }
                attempt.setStatus(PaymentAttemptStatus.CANCELLED);
                attempt.setFailureReason(reason);
                paymentRepository.save(attempt);
            }
        }
    }

    private Order requireOrder(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> ApiException.notFound("Order not found."));
    }

    private PaymentInitView initView(Payment payment) {
        return new PaymentInitView(payment.getId(), payment.getOrder().getOrderNumber(),
                payment.getAmount(), payment.getCurrency(), payment.getProvider().name(),
                payment.getMethod() == null ? null : payment.getMethod().name(),
                payment.getStatus().name(), payment.getCheckoutUrl(), payment.getProviderOrderId(),
                payment.getExpiresAt(), payment.getNotes());
    }

    private PaymentAttemptView attemptView(Payment payment) {
        return new PaymentAttemptView(payment.getId(), payment.getProvider().name(),
                payment.getMethod() == null ? null : payment.getMethod().name(),
                payment.getStatus().name(), payment.getAmount(), payment.getProviderOrderId(),
                payment.getProviderPaymentId(), payment.getFailureReason(), payment.getAttemptNumber(),
                payment.getCreatedAt(), payment.getPaidAt());
    }

    private void notifyPaymentIssue(Order order, String type) {
        try {
            boolean refunded = NotificationTypes.PAYMENT_REFUNDED.equals(type);
            if (order.getContactEmail() != null) {
                notificationService.sendEmail(type, order.getContactEmail(),
                        NotificationVariables.of("customerName", order.displayName(),
                                "orderNumber", order.getOrderNumber()),
                        "PAYMENT_ISSUE", order.getOrderNumber());
            }
            if (order.getContactPhone() != null) {
                String sms = refunded
                        ? "Payment refunded for order " + order.getOrderNumber()
                        + ". Retry from your order page or contact support."
                        : "Payment failed for order " + order.getOrderNumber()
                        + ". Retry from your order page or contact support.";
                notificationService.sms(order.getContactPhone(), "SmashPoint: " + sms,
                        "PAYMENT_ISSUE", order.getOrderNumber());
            }
        } catch (Exception ex) {
            log.warn("Could not send payment issue notification: {}", ex.getMessage());
        }
    }

    private void notifyRefund(Order order, long amount, String type) {
        try {
            if (order.getContactEmail() != null) {
                notificationService.sendEmail(type, order.getContactEmail(),
                        NotificationVariables.of("customerName", order.displayName(),
                                "orderNumber", order.getOrderNumber(),
                                "refundAmount", money(amount)),
                        "REFUND", order.getOrderNumber());
            }
            if (order.getContactPhone() != null) {
                String label = switch (type) {
                    case NotificationTypes.REFUND_COMPLETED -> "Refund completed";
                    case NotificationTypes.REFUND_FAILED -> "Refund failed";
                    default -> "Refund initiated";
                };
                notificationService.sms(order.getContactPhone(), "SmashPoint: " + label + " of Rs "
                        + amount / 100 + " for order " + order.getOrderNumber() + ".",
                        "REFUND", order.getOrderNumber());
            }
        } catch (Exception ex) {
            log.warn("Could not send refund notification: {}", ex.getMessage());
        }
    }

    private static String money(long paise) {
        return "Rs. " + String.format("%,.2f", paise / 100.0);
    }
}
