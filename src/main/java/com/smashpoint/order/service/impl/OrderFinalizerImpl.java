package com.smashpoint.order.service.impl;

import com.smashpoint.common.ApiException;
import com.smashpoint.config.AppProperties;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.inventory.beans.Reservation;
import com.smashpoint.inventory.service.InventoryService;
import com.smashpoint.marketing.service.CouponService;
import com.smashpoint.notification.entities.NotificationTypes;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.notification.service.NotificationVariables;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.beans.Outcome;
import com.smashpoint.order.beans.Result;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderEvent;
import com.smashpoint.order.entities.OrderEventType;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.entities.PaymentStatus;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.order.service.*;
import com.smashpoint.order.service.OrderFinalizer;
import com.smashpoint.payment.entities.Payment;
import com.smashpoint.payment.entities.PaymentAttemptStatus;
import com.smashpoint.payment.entities.PaymentMethod;
import com.smashpoint.payment.repository.PaymentRepository;
import java.time.Instant;
import java.time.Month;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Owns the irreversible order-confirmation steps: committing reserved stock, assigning a
 * GST invoice number, recording coupon usage and notifying the customer. Shared by the
 * checkout, payment webhook and admin flows so the same invariants are enforced everywhere.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderFinalizerImpl implements OrderFinalizer {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final InventoryService inventoryService;
    private final CouponService couponService;
    private final ContentService contentService;
    private final NotificationService notificationService;
    private final AppProperties appProperties;

    private static final DateTimeFormatter INVOICE_DATE = DateTimeFormatter
            .ofPattern("d MMM yyyy").withZone(ZoneId.of("Asia/Kolkata"));

    @Transactional
    public Result confirmPrepaid(Order order, Payment payment, String actor) {
        if (order.isPaid() && order.getStatus() != OrderStatus.PAYMENT_PENDING
                && order.getStatus() != OrderStatus.FAILED) {
            return new Result(Outcome.ALREADY_CONFIRMED, "Order is already confirmed.");
        }
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.RTO
                || order.getStatus() == OrderStatus.REFUNDED) {
            return new Result(Outcome.RESERVATION_LOST,
                    "This order was cancelled before the payment was confirmed.");
        }
        boolean recovered = false;
        if (order.getStatus() == OrderStatus.FAILED) {
            if (!reReserveAll(order)) {
                return new Result(Outcome.RESERVATION_LOST,
                        "The reserved stock is no longer available.");
            }
            recovered = true;
        }
        commitAll(order);
        if (payment != null) {
            payment.setStatus(PaymentAttemptStatus.CAPTURED);
            payment.setPaidAt(Instant.now());
            paymentRepository.save(payment);
        }
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setStatus(OrderStatus.CONFIRMED);
        order.setConfirmedAt(Instant.now());
        order.setCancelledAt(null);
        order.setCancelledBy(null);
        order.setCancelReason(null);
        order.setReservationExpiresAt(null);
        finishConfirmation(order, "PAYMENT_SUCCESS", "Payment received. Your order is confirmed.");
        if (recovered) {
            addEvent(order, OrderEventType.PAYMENT_SUCCESS,
                    "Late payment captured after the reservation expired; stock was re-reserved.",
                    "system");
        }
        orderRepository.save(order);
        notifyConfirmed(order);
        return new Result(Outcome.CONFIRMED, "Payment confirmed. Your order is on its way.");
    }

    @Transactional
    public Result confirmCod(Order order, Payment payment, String actor) {
        if (order.getStatus() != OrderStatus.PAYMENT_PENDING && order.getStatus() != OrderStatus.FAILED) {
            return new Result(Outcome.ALREADY_CONFIRMED, "Order is already processed.");
        }
        if (order.getStatus() == OrderStatus.FAILED && !reReserveAll(order)) {
            return new Result(Outcome.RESERVATION_LOST, "The reserved stock is no longer available.");
        }
        commitAll(order);
        if (payment != null) {
            payment.setStatus(PaymentAttemptStatus.PENDING);
            paymentRepository.save(payment);
        }
        order.setPaymentStatus(PaymentStatus.COD_PENDING);
        order.setStatus(OrderStatus.CONFIRMED);
        order.setConfirmedAt(Instant.now());
        order.setReservationExpiresAt(null);
        finishConfirmation(order, "CONFIRMED",
                "Cash on delivery order confirmed. Please keep exact change ready.");
        orderRepository.save(order);
        notifyConfirmed(order);
        return new Result(Outcome.CONFIRMED, "Order confirmed. Pay on delivery.");
    }

    /** Marks the COD amount as collected when the order is delivered. */
    @Transactional
    public void markCodCollected(Order order) {
        if (order.getPaymentMethod() != com.smashpoint.payment.entities.PaymentMethod.COD
                || order.getPaymentStatus() != PaymentStatus.COD_PENDING) {
            return;
        }
        List<Payment> attempts = paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId());
        for (Payment attempt : attempts) {
            if (attempt.getMethod() == com.smashpoint.payment.entities.PaymentMethod.COD
                    && attempt.getStatus() != PaymentAttemptStatus.CAPTURED) {
                attempt.setStatus(PaymentAttemptStatus.CAPTURED);
                attempt.setPaidAt(Instant.now());
                attempt.setProviderPaymentId("cod_" + order.getOrderNumber());
                paymentRepository.save(attempt);
                break;
            }
        }
        order.setPaymentStatus(PaymentStatus.PAID);
        addEvent(order, OrderEventType.PAYMENT_SUCCESS,
                "Cash collected on delivery.", "system");
        orderRepository.save(order);
    }

    @Transactional
    public void expirePendingOrder(Long orderId) {
        Order order = orderRepository.findById(orderId).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.PAYMENT_PENDING) {
            return;
        }
        if (order.getReservationExpiresAt() != null
                && order.getReservationExpiresAt().isAfter(Instant.now())) {
            return;
        }
        releaseAll(order, "PAYMENT_TIMEOUT");
        order.setStatus(OrderStatus.FAILED);
        order.setPaymentStatus(PaymentStatus.FAILED);
        order.setCancelledAt(Instant.now());
        order.setCancelledBy("system");
        order.setCancelReason("Payment was not completed in time, so the stock reservation was released.");
        order.setReservationExpiresAt(null);
        addEvent(order, OrderEventType.PAYMENT_FAILED,
                "Payment timed out after 15 minutes. Stock was released; no money was captured.", "system");
        List<Payment> attempts = paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId());
        for (Payment payment : attempts) {
            if (payment.getStatus() == PaymentAttemptStatus.CREATED
                    || payment.getStatus() == PaymentAttemptStatus.PENDING) {
                payment.setStatus(PaymentAttemptStatus.EXPIRED);
                payment.setFailureReason("Payment window expired.");
                paymentRepository.save(payment);
            }
        }
        orderRepository.save(order);
        notifyOrder(order, NotificationTypes.ORDER_TIMEOUT,
                NotificationVariables.of("customerName", order.displayName(),
                        "orderNumber", order.getOrderNumber(),
                        "timeoutMinutes", Math.max(1, appProperties.getPayment().getReservationMinutes())),
                "Payment for order " + order.getOrderNumber()
                        + " timed out. No money captured. Re-order anytime.");
    }

    @Transactional
    public void releaseAll(Order order, String referenceType) {
        for (OrderItem item : order.getItems()) {
            int quantity = item.activeQuantity();
            if (quantity <= 0 || item.getInventoryId() == null) {
                continue;
            }
            inventoryService.releaseReservation(reservation(item, quantity), referenceType,
                    order.getOrderNumber(), "Reservation released");
        }
    }

    private void commitAll(Order order) {
        for (OrderItem item : order.getItems()) {
            int quantity = item.activeQuantity();
            if (quantity <= 0) {
                continue;
            }
            if (item.getInventoryId() == null) {
                throw ApiException.conflict("RESERVATION_INVALID",
                        "The stock reservation for " + item.getSku() + " is missing.");
            }
            inventoryService.commitReservation(reservation(item, quantity), "ORDER",
                    order.getOrderNumber());
        }
        if (order.getItems().stream().allMatch(i -> i.activeQuantity() <= 0)) {
            throw ApiException.badRequest("There are no active items in this order.");
        }
    }

    private boolean reReserveAll(Order order) {
        List<Reservation> acquired = new ArrayList<>();
        for (OrderItem item : order.getItems()) {
            int quantity = item.activeQuantity();
            if (quantity <= 0) {
                continue;
            }
            try {
                Reservation reservation = inventoryService.reserve(
                        item.getVariant().getId(), quantity, item.getWarehouseId(), "ORDER",
                        order.getOrderNumber());
                item.setInventoryId(reservation.inventoryId());
                item.setWarehouseId(reservation.warehouseId());
                acquired.add(reservation);
            } catch (ApiException ex) {
                for (Reservation reservation : acquired) {
                    inventoryService.releaseReservation(reservation, "ORDER", order.getOrderNumber(),
                            "Late payment could not be fulfilled");
                }
                log.warn("Late payment for {} could not be fulfilled: {}", order.getOrderNumber(),
                        ex.getMessage());
                return false;
            }
        }
        return true;
    }

    private void finishConfirmation(Order order, String eventType, String message) {
        StoreSettings settings = contentService.settings();
        order.setInvoiceNumber(invoiceNumber(order, settings));
        order.setInvoiceDate(Instant.now());
        order.setSellerLegalName(settings.getLegalName());
        order.setSellerAddress(settings.getAddressLine1() + ", " + settings.getCity() + ", "
                + settings.getState() + " " + settings.getPincode());
        order.setSellerGstin(settings.getGstin());
        order.setPlaceOfSupply(order.getShippingAddress() == null ? settings.getState()
                : order.getShippingAddress().getState());
        if (order.getCouponCode() != null) {
            couponService.incrementUsage(order.getCouponCode());
        }
        addEvent(order, OrderEventType.valueOf(eventType), message, "system");
        addEvent(order, OrderEventType.CONFIRMED,
                "Order confirmed. We will notify you when it is packed and shipped.", "system");
    }

    private void notifyConfirmed(Order order) {
        String customerName = order.displayName();
        String orderTotal = money(order.getTotal());
        String paymentMethod = order.isCod() ? "Cash on delivery"
                : order.getPaymentMethod() == null ? "Online" : order.getPaymentMethod().name();
        String deliveryLocation = order.getShippingAddress() == null ? "Your saved address"
                : (order.getShippingAddress().getCity() + " " + order.getShippingAddress().getPincode()).trim();
        notifyOrder(order, NotificationTypes.ORDER_CONFIRMED,
                NotificationVariables.of("customerName", customerName,
                        "orderNumber", order.getOrderNumber(),
                        "orderTotal", orderTotal,
                        "paymentMethod", paymentMethod,
                        "deliveryLocation", deliveryLocation),
                "Order " + order.getOrderNumber() + " confirmed. Total " + orderTotal + ".");
        if (order.getInvoiceNumber() != null && order.getContactEmail() != null) {
            try {
                String invoiceDate = order.getInvoiceDate() == null ? ""
                        : INVOICE_DATE.format(order.getInvoiceDate());
                String invoiceUrl = trimTrailingSlash(appProperties.getPublicUrl())
                        + "/api/orders/" + order.getOrderNumber() + "/invoice";
                notificationService.sendEmail(NotificationTypes.INVOICE_GENERATED, order.getContactEmail(),
                        NotificationVariables.of("customerName", customerName,
                                "orderNumber", order.getOrderNumber(),
                                "invoiceNumber", order.getInvoiceNumber(),
                                "invoiceDate", invoiceDate,
                                "orderTotal", orderTotal,
                                "invoiceUrl", invoiceUrl),
                        "INVOICE", order.getOrderNumber());
            } catch (Exception ex) {
                log.warn("Could not send invoice notification for {}: {}", order.getOrderNumber(),
                        ex.getMessage());
            }
        }
    }

    private void notifyOrder(Order order, String type, Map<String, Object> variables, String smsMessage) {
        try {
            if (order.getContactEmail() != null) {
                notificationService.sendEmail(type, order.getContactEmail(), variables, type,
                        order.getOrderNumber());
            }
            if (order.getContactPhone() != null) {
                notificationService.sms(order.getContactPhone(), "SmashPoint: " + smsMessage, type,
                        order.getOrderNumber());
            }
        } catch (Exception ex) {
            log.warn("Could not send order notification for {}: {}", order.getOrderNumber(), ex.getMessage());
        }
    }

    private static String money(long paise) {
        return "Rs. " + String.format("%,.2f", paise / 100.0);
    }

    private static String trimTrailingSlash(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private void addEvent(Order order, OrderEventType type, String message, String actor) {
        order.getEvents().add(OrderEvent.of(order, type, message, actor));
    }

    private Reservation reservation(OrderItem item, int quantity) {
        return new Reservation(item.getInventoryId(), item.getWarehouseId(),
                item.getVariant().getId(), item.getSku(), quantity);
    }

    private String invoiceNumber(Order order, StoreSettings settings) {
        if (order.getInvoiceNumber() != null) {
            return order.getInvoiceNumber();
        }
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("Asia/Kolkata"));
        int startYear = now.getMonthValue() < Month.APRIL.getValue() ? now.getYear() - 1 : now.getYear();
        String fy = String.format("%02d-%02d", startYear % 100, (startYear + 1) % 100);
        String prefix = settings.getInvoicePrefix() == null || settings.getInvoicePrefix().isBlank()
                ? "SP/INV" : settings.getInvoicePrefix();
        long sequence = order.getId() == null ? System.currentTimeMillis() % 1_000_000 : order.getId();
        return String.format("%s/%s/%06d", prefix, fy, sequence);
    }
}
