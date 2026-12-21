package com.smashpoint.order.service.impl;

import com.smashpoint.common.ApiException;
import com.smashpoint.common.ContactUtils;
import com.smashpoint.common.PagedResponse;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.inventory.beans.Reservation;
import com.smashpoint.inventory.service.InventoryService;
import com.smashpoint.invoice.service.InvoiceService;
import com.smashpoint.notification.entities.NotificationTypes;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.notification.service.NotificationVariables;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.beans.AdminStatusRequest;
import com.smashpoint.order.beans.InvoiceDownload;
import com.smashpoint.order.beans.LineCancelRequest;
import com.smashpoint.order.beans.OrderListItem;
import com.smashpoint.order.beans.OrderNoteRequest;
import com.smashpoint.order.beans.OrderView;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderEvent;
import com.smashpoint.order.entities.OrderEventType;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.order.entities.OrderItemStatus;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.entities.PaymentStatus;
import com.smashpoint.order.entities.Shipment;
import com.smashpoint.order.entities.ShipmentStatus;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.repository.OrderItemRepository;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.order.repository.ShipmentRepository;
import com.smashpoint.order.service.*;
import com.smashpoint.order.service.OrderFinalizer;
import com.smashpoint.order.service.OrderService;
import com.smashpoint.order.service.OrderViewAssembler;
import com.smashpoint.payment.entities.Payment;
import com.smashpoint.payment.entities.PaymentAttemptStatus;
import com.smashpoint.payment.repository.PaymentRepository;
import com.smashpoint.payment.service.PaymentService;
import com.smashpoint.security.AuthUser;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ShipmentRepository shipmentRepository;
    private final OrderViewAssembler assembler;
    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;
    private final OrderFinalizer orderFinalizer;
    private final ContentService contentService;
    private final NotificationService notificationService;
    private final InvoiceService invoiceService;

    // ------------------------------------------------------------------ customer

    @Transactional(readOnly = true)
    public PagedResponse<OrderListItem> myOrders(AuthUser auth, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Order> orders = orderRepository.findForCustomer(requireCustomer(auth).id(), pageable);
        return PagedResponse.of(orders, assembler::listItem);
    }

    @Transactional(readOnly = true)
    public OrderView myOrder(AuthUser auth, String orderNumber) {
        return assembler.assemble(ownedOrder(auth, orderNumber), true);
    }

    @Transactional(readOnly = true)
    public OrderView track(String orderNumber, String contact) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> ApiException.notFound("Order not found. Check the order number and try again."));
        String normalized;
        try {
            normalized = ContactUtils.normalize(contact);
        } catch (ApiException ex) {
            throw ApiException.badRequest("Enter the email address or mobile number used for the order.");
        }
        boolean match = normalized.equalsIgnoreCase(order.getGuestEmail())
                || normalized.equals(order.getGuestPhone())
                || normalized.equalsIgnoreCase(order.getCustomerEmail())
                || normalized.equals(order.getCustomerPhone())
                || (order.getShippingAddress() != null
                && normalized.equals(order.getShippingAddress().getPhone()));
        if (!match) {
            // Avoid disclosing whether an order exists for that contact.
            throw ApiException.notFound("Order not found. Check the order number and contact details.");
        }
        return assembler.assemble(order, true);
    }

    @Transactional
    public OrderView cancel(AuthUser auth, String orderNumber, String reason) {
        Order order = ownedOrder(auth, orderNumber);
        return cancelInternal(order, reason, displayActor(auth), false);
    }

    @Transactional
    public OrderView cancelLine(AuthUser auth, String orderNumber, Long itemId,
                                          LineCancelRequest request) {
        Order order = ownedOrder(auth, orderNumber);
        if (order.getStatus() != OrderStatus.PAYMENT_PENDING && order.getStatus() != OrderStatus.CONFIRMED
                && order.getStatus() != OrderStatus.PACKED) {
            throw ApiException.conflict("CANNOT_CANCEL_ITEM",
                    "Items can be cancelled only before the order is shipped.");
        }
        OrderItem item = order.getItems().stream().filter(i -> i.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> ApiException.notFound("Order item not found."));
        if (request.quantity() > item.activeQuantity()) {
            throw ApiException.badRequest("You can cancel at most " + item.activeQuantity() + " unit(s).");
        }
        releaseOrRestock(order, item, request.quantity(), "ITEM_CANCELLED");
        long refundAmount = Math.round(item.getLineTotal() * (request.quantity() / (double) item.getQuantity()));
        refundAmount = Math.min(refundAmount, item.getLineTotal() - item.getRefundedAmount());
        item.setCancelledQuantity(item.getCancelledQuantity() + request.quantity());
        item.setStatus(item.activeQuantity() <= 0 ? OrderItemStatus.CANCELLED
                : OrderItemStatus.PARTIALLY_CANCELLED);
        if (refundAmount > 0 && order.isPaid()) {
            paymentService.refundOrder(order, refundAmount,
                    "Item cancellation: " + request.reason(), displayActor(auth),
                    "ITEM-CANCEL-" + item.getId() + "-" + System.nanoTime());
            item.setRefundedAmount(item.getRefundedAmount() + refundAmount);
        }
        order.getEvents().add(OrderEvent.of(order, OrderEventType.CANCELLED,
                request.quantity() + " × " + item.getProductName() + " cancelled. " + request.reason(),
                displayActor(auth)));
        if (order.getItems().stream().allMatch(i -> i.activeQuantity() <= 0)) {
            markCancelled(order, request.reason(), displayActor(auth), true);
        }
        orderRepository.save(order);
        notifyCancellation(order, refundAmount);
        return assembler.assemble(order, true);
    }

    @Transactional
    public OrderView addCustomerNote(AuthUser auth, String orderNumber,
                                               OrderNoteRequest request) {
        Order order = ownedOrder(auth, orderNumber);
        if (order.getStatus().isShipped() || order.getStatus().isTerminal()) {
            throw ApiException.conflict("NOTE_CLOSED", "This order can no longer be changed.");
        }
        order.setCustomerNote(request.note());
        order.getEvents().add(OrderEvent.of(order, OrderEventType.NOTE,
                "Delivery note updated by customer.", displayActor(auth)));
        orderRepository.save(order);
        return assembler.assemble(order, true);
    }

    @Transactional(readOnly = true)
    public InvoiceDownload invoice(AuthUser auth, String orderNumber, String guestContact) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> ApiException.notFound("Order not found."));
        boolean allowed = false;
        if (auth != null && auth.id() != null && order.getUser() != null
                && auth.id().equals(order.getUser().getId())) {
            allowed = true;
        } else if (auth != null && auth.isGuest() && guestContact != null) {
            String contact = ContactUtils.normalize(guestContact);
            allowed = contact.equalsIgnoreCase(order.getGuestEmail())
                    || contact.equals(order.getGuestPhone());
        } else if (guestContact != null) {
            String contact = ContactUtils.normalize(guestContact);
            allowed = contact.equalsIgnoreCase(order.getCustomerEmail())
                    || contact.equals(order.getCustomerPhone());
        }
        if (!allowed) {
            throw ApiException.forbidden("You do not have access to this invoice.");
        }
        return invoiceService.invoice(order);
    }

    // ------------------------------------------------------------------ admin

    @Transactional(readOnly = true)
    public PagedResponse<OrderListItem> adminSearch(OrderStatus status, String q,
                                                              Instant from, Instant to,
                                                              int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by("createdAt").descending());
        Page<Order> orders = orderRepository.adminSearch(status,
                q == null || q.isBlank() ? null : q.trim(), from, to, pageable);
        return PagedResponse.of(orders, assembler::listItem);
    }

    @Transactional(readOnly = true)
    public OrderView adminOrder(String orderNumber) {
        return assembler.assemble(requireOrder(orderNumber), true);
    }

    @Transactional
    public OrderView adminStatus(String orderNumber, AdminStatusRequest request,
                                           String actor) {
        Order order = requireOrder(orderNumber);
        OrderStatus target = request.status();
        if (order.getStatus() == target) {
            return assembler.assemble(order, true);
        }
        switch (target) {
            case PACKED -> pack(order, request.note(), actor);
            case SHIPPED -> ship(order, request, actor);
            case DELIVERED -> deliver(order, actor);
            case CANCELLED -> {
                return cancelInternal(order, request.note() == null ? "Cancelled by store" : request.note(),
                        actor, true);
            }
            case RTO -> rto(order, request.note(), actor);
            default -> throw ApiException.badRequest("Use the payment or returns workflow to reach "
                    + target.name() + ".");
        }
        orderRepository.save(order);
        return assembler.assemble(order, true);
    }

    @Transactional
    public OrderView adminNote(String orderNumber, String note, String actor) {
        Order order = requireOrder(orderNumber);
        order.setAdminNote(note);
        order.getEvents().add(OrderEvent.of(order, OrderEventType.NOTE,
                "Internal note added.", actor));
        orderRepository.save(order);
        return assembler.assemble(order, true);
    }

    @Transactional(readOnly = true)
    public InvoiceDownload adminInvoice(String orderNumber) {
        return invoiceService.invoice(requireOrder(orderNumber));
    }

    @Transactional(readOnly = true)
    public InvoiceDownload adminPackingSlip(String orderNumber) {
        return invoiceService.packingSlip(requireOrder(orderNumber));
    }

    @Transactional(readOnly = true)
    public InvoiceDownload adminPickList(String orderNumber) {
        return invoiceService.pickList(requireOrder(orderNumber));
    }

    // ------------------------------------------------------------------ transitions

    private void pack(Order order, String note, String actor) {
        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw ApiException.conflict("INVALID_TRANSITION", "Only confirmed orders can be packed.");
        }
        order.setPackedAt(Instant.now());
        order.setStatus(OrderStatus.PACKED);
        order.getEvents().add(OrderEvent.of(order, OrderEventType.PACKED,
                "Your order is packed and ready for pickup." + (note == null ? "" : " " + note), actor));
        notifyOrder(order, NotificationTypes.ORDER_PACKED,
                NotificationVariables.of("customerName", order.displayName(),
                        "orderNumber", order.getOrderNumber()),
                "Order " + order.getOrderNumber() + " is packed and will be handed to the courier shortly.");
    }

    private void ship(Order order, AdminStatusRequest request, String actor) {
        if (order.getStatus() != OrderStatus.PACKED && order.getStatus() != OrderStatus.CONFIRMED) {
            throw ApiException.conflict("INVALID_TRANSITION", "Only confirmed or packed orders can be shipped.");
        }
        if (order.getPackedAt() == null) {
            order.setPackedAt(Instant.now());
        }
        Shipment shipment = shipmentRepository.findByOrderId(order.getId()).orElseGet(() -> {
            Shipment created = new Shipment();
            created.setOrder(order);
            return created;
        });
        shipment.setCourierName(request.courierName() == null || request.courierName().isBlank()
                ? "SmashPoint Express" : request.courierName());
        shipment.setAwb(request.awb() == null || request.awb().isBlank()
                ? "SPX" + order.getOrderNumber().replaceAll("[^A-Za-z0-9]", "") : request.awb());
        shipment.setTrackingUrl(request.trackingUrl() == null || request.trackingUrl().isBlank()
                ? "https://smashpoint.in/track/" + shipment.getAwb() : request.trackingUrl());
        shipment.setStatus(ShipmentStatus.IN_TRANSIT);
        shipment.setShippedAt(Instant.now());
        shipment.setEtaAt(request.etaAt());
        shipmentRepository.save(shipment);
        order.setShippedAt(Instant.now());
        order.setStatus(OrderStatus.SHIPPED);
        order.getEvents().add(OrderEvent.of(order, OrderEventType.SHIPPED,
                "Shipped via " + shipment.getCourierName() + ". AWB " + shipment.getAwb() + ".", actor));
        notifyOrder(order, NotificationTypes.ORDER_SHIPPED,
                NotificationVariables.of("customerName", order.displayName(),
                        "orderNumber", order.getOrderNumber(),
                        "courierName", shipment.getCourierName(),
                        "awb", shipment.getAwb(),
                        "trackingUrl", shipment.getTrackingUrl()),
                "Order " + order.getOrderNumber() + " has shipped via " + shipment.getCourierName()
                        + ". AWB " + shipment.getAwb() + ".");
    }

    private void deliver(Order order, String actor) {
        if (order.getStatus() != OrderStatus.SHIPPED) {
            throw ApiException.conflict("INVALID_TRANSITION", "Only shipped orders can be delivered.");
        }
        Instant now = Instant.now();
        Shipment shipment = shipmentRepository.findByOrderId(order.getId()).orElseGet(() -> {
            Shipment created = new Shipment();
            created.setOrder(order);
            return created;
        });
        shipment.setStatus(ShipmentStatus.DELIVERED);
        shipment.setDeliveredAt(now);
        shipmentRepository.save(shipment);
        order.setDeliveredAt(now);
        order.setStatus(OrderStatus.DELIVERED);
        int window = order.getItems().stream()
                .mapToInt(i -> i.getProduct().effectiveReturnWindow()).max().orElse(0);
        if (window <= 0) {
            window = contentService.settings().getDefaultReturnWindowDays();
        }
        order.setReturnDeadline(now.plusSeconds(Math.max(window, 1) * 86_400L));
        orderFinalizer.markCodCollected(order);
        order.getEvents().add(OrderEvent.of(order, OrderEventType.DELIVERED,
                "Delivered. You can request a return or exchange until "
                        + order.getReturnDeadline() + ".", actor));
        notifyOrder(order, NotificationTypes.ORDER_DELIVERED,
                NotificationVariables.of("customerName", order.displayName(),
                        "orderNumber", order.getOrderNumber(),
                        "returnWindowDays", window),
                "Order " + order.getOrderNumber() + " was delivered. Returns/exchanges are open for "
                        + window + " days.");
    }

    private void rto(Order order, String note, String actor) {
        if (order.getStatus() != OrderStatus.SHIPPED && order.getStatus() != OrderStatus.DELIVERED) {
            throw ApiException.conflict("INVALID_TRANSITION", "An RTO can be recorded only after shipping.");
        }
        restockAll(order, "RTO");
        long refundable = order.getRefundedAmount() < order.getTotal()
                ? order.getTotal() - order.getRefundedAmount() : 0;
        if (refundable > 0 && order.isPaid()) {
            paymentService.refundOrder(order, refundable,
                    note == null ? "Returned to origin (RTO)" : note, actor,
                    "RTO-" + order.getOrderNumber());
        } else if (order.getPaymentStatus() == PaymentStatus.COD_PENDING) {
            order.setPaymentStatus(PaymentStatus.CANCELLED);
        }
        Shipment shipment = shipmentRepository.findByOrderId(order.getId()).orElse(null);
        if (shipment != null) {
            shipment.setStatus(ShipmentStatus.RTO);
            shipmentRepository.save(shipment);
        }
        order.setStatus(OrderStatus.RTO);
        order.getEvents().add(OrderEvent.of(order, OrderEventType.RTO,
                "Returned to origin." + (note == null ? "" : " " + note), actor));
        notifyOrder(order, NotificationTypes.ORDER_RTO,
                NotificationVariables.of("customerName", order.displayName(),
                        "orderNumber", order.getOrderNumber()),
                "Order " + order.getOrderNumber()
                        + " is on its way back to us. Any eligible refund will be processed automatically.");
    }

    // ------------------------------------------------------------------ cancellation internals

    private OrderView cancelInternal(Order order, String reason, String actor, boolean admin) {
        if (order.getStatus() != OrderStatus.PAYMENT_PENDING && order.getStatus() != OrderStatus.FAILED
                && order.getStatus() != OrderStatus.CONFIRMED && order.getStatus() != OrderStatus.PACKED) {
            throw ApiException.conflict("CANNOT_CANCEL",
                    "This order can no longer be cancelled. Contact support for help.");
        }
        long refundable = 0;
        if (order.isPaid() && order.getRefundedAmount() < order.getTotal()) {
            refundable = order.getTotal() - order.getRefundedAmount();
        }
        if (order.getStatus() == OrderStatus.CONFIRMED || order.getStatus() == OrderStatus.PACKED) {
            restockAll(order, "CANCELLED");
        } else {
            orderFinalizer.releaseAll(order, "CANCELLED");
        }
        for (OrderItem item : order.getItems()) {
            item.setCancelledQuantity(item.getQuantity() - item.getReturnedQuantity());
            item.setStatus(OrderItemStatus.CANCELLED);
        }
        if (refundable > 0) {
            paymentService.refundOrder(order, refundable, "Order cancellation: " + reason, actor,
                    "CANCEL-" + order.getOrderNumber());
        } else if (order.getPaymentStatus() == PaymentStatus.COD_PENDING) {
            order.setPaymentStatus(PaymentStatus.CANCELLED);
        }
        cancelOpenPaymentAttempts(order, "Order cancelled.");
        markCancelled(order, reason, actor, refundable > 0);
        order.getEvents().add(OrderEvent.of(order, OrderEventType.CANCELLED,
                (admin ? "Store cancelled the order: " : "You cancelled the order: ") + reason, actor));
        orderRepository.save(order);
        notifyCancellation(order, refundable);
        return assembler.assemble(order, true);
    }

    private void markCancelled(Order order, String reason, String actor, boolean refunded) {
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(Instant.now());
        order.setCancelledBy(actor);
        order.setCancelReason(reason);
        order.setReservationExpiresAt(null);
        if (order.getPaymentStatus() == PaymentStatus.PENDING
                || order.getPaymentStatus() == PaymentStatus.FAILED
                || order.getPaymentStatus() == PaymentStatus.COD_PENDING) {
            order.setPaymentStatus(PaymentStatus.CANCELLED);
        }
    }

    private void releaseOrRestock(Order order, OrderItem item, int quantity, String reference) {
        if (order.getStatus() == OrderStatus.PAYMENT_PENDING || order.getStatus() == OrderStatus.FAILED) {
            if (item.getInventoryId() != null) {
                inventoryService.releaseReservation(new Reservation(item.getInventoryId(),
                                item.getWarehouseId(), item.getVariant().getId(), item.getSku(), quantity),
                        reference, order.getOrderNumber(), "Order item cancelled");
            }
        } else {
            inventoryService.restock(item.getVariant(), item.getWarehouseId(), quantity, "ORDER",
                    order.getOrderNumber(), "Cancelled item restocked", "system");
        }
    }

    private void restockAll(Order order, String reference) {
        for (OrderItem item : order.getItems()) {
            int quantity = item.activeQuantity();
            if (quantity <= 0 || item.getWarehouseId() == null) {
                continue;
            }
            inventoryService.restock(item.getVariant(), item.getWarehouseId(), quantity, reference,
                    order.getOrderNumber(), "Stock returned from " + reference.toLowerCase(), "system");
        }
    }

    private void cancelOpenPaymentAttempts(Order order, String reason) {
        for (Payment payment : paymentRepository.findByOrderIdOrderByCreatedAtDesc(order.getId())) {
            if (payment.getStatus() == PaymentAttemptStatus.CREATED
                    || payment.getStatus() == PaymentAttemptStatus.PENDING) {
                payment.setStatus(PaymentAttemptStatus.CANCELLED);
                payment.setFailureReason(reason);
                paymentRepository.save(payment);
            }
        }
    }

    // ------------------------------------------------------------------ access helpers

    private Order ownedOrder(AuthUser auth, String orderNumber) {
        AuthUser user = requireCustomer(auth);
        return orderRepository.findByOrderNumberAndUserId(orderNumber, user.id())
                .orElseThrow(() -> ApiException.notFound("Order not found."));
    }

    private AuthUser requireCustomer(AuthUser auth) {
        if (auth == null || auth.id() == null || auth.isGuest()) {
            throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "ACCOUNT_REQUIRED",
                    "Please sign in to continue.");
        }
        return auth;
    }

    private Order requireOrder(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> ApiException.notFound("Order not found."));
    }

    private String displayActor(AuthUser auth) {
        if (auth == null) {
            return "customer";
        }
        return auth.name() == null ? "customer" : auth.name();
    }

    private void notifyCancellation(Order order, long refundable) {
        String refundMessage = refundable > 0
                ? "A refund of " + money(refundable) + " has been initiated and will reach your "
                + "original payment method in 5–7 business days."
                : "No payment was captured for this order.";
        notifyOrder(order, NotificationTypes.ORDER_CANCELLED,
                NotificationVariables.of("customerName", order.displayName(),
                        "orderNumber", order.getOrderNumber(),
                        "refundMessage", refundMessage),
                "Order " + order.getOrderNumber() + " has been cancelled. " + refundMessage);
    }

    private void notifyOrder(Order order, String type, Map<String, Object> variables, String smsMessage) {
        try {
            if (order.getContactEmail() != null) {
                notificationService.sendEmail(type, order.getContactEmail(), variables,
                        "ORDER_STATUS", order.getOrderNumber());
            }
            if (order.getContactPhone() != null) {
                notificationService.sms(order.getContactPhone(), "SmashPoint: " + smsMessage,
                        "ORDER_STATUS", order.getOrderNumber());
            }
        } catch (Exception ex) {
            log.warn("Could not send order update for {}: {}", order.getOrderNumber(), ex.getMessage());
        }
    }

    private static String money(long paise) {
        return "Rs. " + String.format("%,.2f", paise / 100.0);
    }

}
