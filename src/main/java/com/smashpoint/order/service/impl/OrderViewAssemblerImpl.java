package com.smashpoint.order.service.impl;

import com.smashpoint.common.StorageService;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.beans.AddressView;
import com.smashpoint.order.beans.CustomerSummary;
import com.smashpoint.order.beans.EventView;
import com.smashpoint.order.beans.ItemView;
import com.smashpoint.order.beans.OrderListItem;
import com.smashpoint.order.beans.OrderView;
import com.smashpoint.order.beans.PaymentSummary;
import com.smashpoint.order.beans.RefundSummary;
import com.smashpoint.order.beans.ShipmentView;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.order.entities.OrderItemStatus;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.entities.Shipment;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.repository.ShipmentRepository;
import com.smashpoint.order.service.*;
import com.smashpoint.order.service.OrderViewAssembler;
import com.smashpoint.payment.entities.Payment;
import com.smashpoint.payment.entities.Refund;
import com.smashpoint.payment.repository.PaymentRepository;
import com.smashpoint.payment.repository.RefundRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderViewAssemblerImpl implements OrderViewAssembler {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;
    private final ShipmentRepository shipmentRepository;
    private final StorageService storageService;

    public OrderView assemble(Order order, boolean includeHistory) {
        List<ItemView> items = order.getItems().stream().map(item -> {
            var product = item.getProduct();
            int active = item.activeQuantity();
            int returnableQuantity = canReturn(order, item) ? active : 0;
            return new ItemView(item.getId(), product.getId(), product.getSlug(),
                    item.getProductName(), item.getSku(), item.getBrand(), item.getOptionSummary(),
                    storageService.url(item.getImageUrl()), item.getQuantity(), active, item.getCancelledQuantity(),
                    item.getReturnedQuantity(), item.getUnitPrice(), item.getMrp(), item.getLineTotal(),
                    item.getTaxRate(), item.getTaxAmount(), item.getStatus().name(),
                    item.getRefundedAmount(), returnableQuantity, returnableQuantity > 0);
        }).toList();
        List<EventView> events = includeHistory
                ? order.getEvents().stream()
                .map(event -> new EventView(event.getType().name(), event.getMessage(),
                        event.getActor(), event.getCreatedAt()))
                .toList()
                : List.of();
        ShipmentView shipment = shipmentRepository.findByOrderId(order.getId())
                .map(s -> new ShipmentView(s.getCourierName(), s.getAwb(), s.getTrackingUrl(),
                        s.getLabelUrl(), s.getStatus().name(), s.getShippedAt(), s.getDeliveredAt(),
                        s.getEtaAt()))
                .orElse(null);
        List<PaymentSummary> payments = paymentRepository
                .findByOrderIdOrderByCreatedAtDesc(order.getId()).stream()
                .map(this::paymentSummary).toList();
        List<RefundSummary> refunds = refundRepository
                .findByOrderIdOrderByCreatedAtDesc(order.getId()).stream()
                .map(this::refundSummary).toList();
        int itemCount = order.getItems().stream().mapToInt(OrderItem::activeQuantity).sum();
        boolean canCancel = order.getStatus() == OrderStatus.PAYMENT_PENDING
                || order.getStatus() == OrderStatus.CONFIRMED
                || order.getStatus() == OrderStatus.PACKED;
        boolean canReturn = order.getStatus() == OrderStatus.DELIVERED
                && order.getReturnDeadline() != null
                && order.getReturnDeadline().isAfter(Instant.now())
                && items.stream().anyMatch(ItemView::returnable);
        return new OrderView(order.getOrderNumber(), order.getStatus().name(),
                order.getPaymentStatus().name(),
                order.getPaymentMethod() == null ? null : order.getPaymentMethod().name(),
                new CustomerSummary(order.displayName(), order.getContactEmail(),
                        order.getContactPhone()),
                AddressView.from(order.getShippingAddress()),
                AddressView.from(order.getBillingAddress()),
                items, events, shipment, payments, refunds,
                order.getSubtotal(), order.getDiscount(), order.getShippingFee(), order.getCodFee(),
                order.getTaxIncluded(), order.getTotal(), order.getRefundedAmount(),
                order.getCouponCode(), order.getCouponTitle(), order.getInvoiceNumber(),
                order.getInvoiceDate(), order.getInvoiceNumber() == null ? null
                : "/api/orders/" + order.getOrderNumber() + "/invoice",
                order.getCustomerNote(), order.getAdminNote(), order.getPlacedAt(),
                order.getConfirmedAt(), order.getPackedAt(), order.getShippedAt(),
                order.getDeliveredAt(), order.getCancelledAt(), order.getReturnDeadline(),
                order.getCancelReason(), order.getParentOrderNumber(), order.isExchangeOrder(),
                itemCount, canCancel, canReturn, order.getInvoiceNumber() != null,
                order.getContactEmail(), order.getContactPhone());
    }

    public OrderListItem listItem(Order order) {
        String itemSummary = order.getItems().stream()
                .filter(i -> i.activeQuantity() > 0)
                .map(i -> i.getProductName() + " × " + i.activeQuantity())
                .reduce((a, b) -> a + ", " + b).orElse("No active items");
        String imageUrl = order.getItems().stream()
                .filter(i -> i.activeQuantity() > 0)
                .map(OrderItem::getImageUrl)
                .filter(java.util.Objects::nonNull)
                .findFirst().orElse(null);
        String shipmentStatus = shipmentRepository.findByOrderId(order.getId())
                .map(s -> s.getStatus().name()).orElse(null);
        String awb = shipmentRepository.findByOrderId(order.getId())
                .map(Shipment::getAwb).orElse(null);
        int itemCount = order.getItems().stream().mapToInt(OrderItem::activeQuantity).sum();
        boolean canCancel = order.getStatus() == OrderStatus.PAYMENT_PENDING
                || order.getStatus() == OrderStatus.CONFIRMED
                || order.getStatus() == OrderStatus.PACKED;
        boolean canReturn = order.getStatus() == OrderStatus.DELIVERED
                && order.getReturnDeadline() != null
                && order.getReturnDeadline().isAfter(Instant.now())
                && order.getItems().stream().anyMatch(i -> canReturn(order, i));
        return new OrderListItem(order.getOrderNumber(), order.getStatus().name(),
                order.getPaymentStatus().name(), order.getTotal(), itemCount, itemSummary,
                storageService.url(imageUrl),
                order.getPlacedAt(), order.getDeliveredAt(), canCancel, canReturn, shipmentStatus, awb);
    }

    private boolean canReturn(Order order, OrderItem item) {
        if (order.getStatus() != OrderStatus.DELIVERED
                && order.getStatus() != OrderStatus.RETURN_REQUESTED) {
            return false;
        }
        if (order.getReturnDeadline() != null && !order.getReturnDeadline().isAfter(Instant.now())) {
            return false;
        }
        return item.activeQuantity() > 0
                && (item.getStatus() == OrderItemStatus.ACTIVE
                || item.getStatus() == OrderItemStatus.PARTIALLY_RETURNED);
    }

    private PaymentSummary paymentSummary(Payment payment) {
        return new PaymentSummary(payment.getId(), payment.getProvider().name(),
                payment.getMethod() == null ? null : payment.getMethod().name(),
                payment.getStatus().name(), payment.getAmount(), payment.getProviderPaymentId(),
                payment.getPaidAt(), payment.getCreatedAt());
    }

    private RefundSummary refundSummary(Refund refund) {
        return new RefundSummary(refund.getId(), refund.getAmount(),
                refund.getStatus().name(), refund.getReason(), refund.getProviderRefundId(),
                refund.getProcessedAt(), refund.getCreatedAt());
    }
}
