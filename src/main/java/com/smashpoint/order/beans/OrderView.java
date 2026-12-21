package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record OrderView(
            String orderNumber, String status, String paymentStatus, String paymentMethod,
            CustomerSummary customer, AddressView shippingAddress, AddressView billingAddress,
            List<ItemView> items, List<EventView> timeline, ShipmentView shipment,
            List<PaymentSummary> payments, List<RefundSummary> refunds,
            long subtotal, long discount, long shippingFee, long codFee, long taxIncluded,
            long total, long refundedAmount, String couponCode, String couponTitle,
            String invoiceNumber, Instant invoiceDate, String invoiceUrl,
            String customerNote, String adminNote, Instant placedAt, Instant confirmedAt,
            Instant packedAt, Instant shippedAt, Instant deliveredAt, Instant cancelledAt,
            Instant returnDeadline, String cancelReason, String parentOrderNumber, boolean exchangeOrder,
            int itemCount, boolean canCancel, boolean canReturn, boolean invoiceAvailable,
            String contactEmail, String contactPhone
    ) {
    }
