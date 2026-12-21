package com.smashpoint.order.entities;

import com.smashpoint.auth.entities.User;
import com.smashpoint.common.BaseEntity;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.service.*;
import com.smashpoint.payment.entities.PaymentMethod;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "shop_orders", indexes = {
        @Index(name = "idx_order_number", columnList = "orderNumber"),
        @Index(name = "idx_order_user", columnList = "user_id"),
        @Index(name = "idx_order_status", columnList = "status"),
        @Index(name = "idx_order_created", columnList = "createdAt")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_order_number", columnNames = "orderNumber"),
        @UniqueConstraint(name = "uk_order_idempotency", columnNames = "idempotencyKey"),
        @UniqueConstraint(name = "uk_order_invoice", columnNames = "invoiceNumber")
})
@Getter
@Setter
@NoArgsConstructor
public class Order extends BaseEntity {

    @Column(nullable = false, length = 30)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(length = 120)
    private String guestName;

    @Column(length = 160)
    private String guestEmail;

    @Column(length = 20)
    private String guestPhone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status = OrderStatus.PAYMENT_PENDING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PaymentMethod paymentMethod;

    @Column(nullable = false)
    private long subtotal;

    @Column(nullable = false)
    private long discount;

    @Column(nullable = false)
    private long shippingFee;

    @Column(nullable = false)
    private long codFee;

    @Column(nullable = false)
    private long taxIncluded;

    @Column(nullable = false)
    private long total;

    @Column(nullable = false)
    private long refundedAmount;

    @Column(length = 40)
    private String couponCode;

    @Column(length = 140)
    private String couponTitle;

    @Column(length = 160)
    private String customerName;

    @Column(length = 160)
    private String customerEmail;

    @Column(length = 20)
    private String customerPhone;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "fullName", column = @Column(name = "ship_full_name")),
            @AttributeOverride(name = "phone", column = @Column(name = "ship_phone")),
            @AttributeOverride(name = "line1", column = @Column(name = "ship_line1")),
            @AttributeOverride(name = "line2", column = @Column(name = "ship_line2")),
            @AttributeOverride(name = "city", column = @Column(name = "ship_city")),
            @AttributeOverride(name = "state", column = @Column(name = "ship_state")),
            @AttributeOverride(name = "pincode", column = @Column(name = "ship_pincode")),
            @AttributeOverride(name = "country", column = @Column(name = "ship_country"))
    })
    private AddressSnapshot shippingAddress;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "fullName", column = @Column(name = "bill_full_name")),
            @AttributeOverride(name = "phone", column = @Column(name = "bill_phone")),
            @AttributeOverride(name = "line1", column = @Column(name = "bill_line1")),
            @AttributeOverride(name = "line2", column = @Column(name = "bill_line2")),
            @AttributeOverride(name = "city", column = @Column(name = "bill_city")),
            @AttributeOverride(name = "state", column = @Column(name = "bill_state")),
            @AttributeOverride(name = "pincode", column = @Column(name = "bill_pincode")),
            @AttributeOverride(name = "country", column = @Column(name = "bill_country"))
    })
    private AddressSnapshot billingAddress;

    @Column(length = 1000)
    private String customerNote;

    @Column(columnDefinition = "text", length = 2000)
    private String adminNote;

    private Instant reservationExpiresAt;
    private Instant placedAt;
    private Instant confirmedAt;
    private Instant packedAt;
    private Instant shippedAt;
    private Instant deliveredAt;
    private Instant cancelledAt;
    private Instant returnDeadline;

    @Column(length = 300)
    private String cancelReason;

    @Column(length = 120)
    private String cancelledBy;

    @Column(length = 80)
    private String idempotencyKey;

    @Column(length = 40)
    private String invoiceNumber;

    private Instant invoiceDate;

    @Column(length = 200)
    private String sellerLegalName;

    @Column(length = 500)
    private String sellerAddress;

    @Column(length = 20)
    private String sellerGstin;

    @Column(length = 60)
    private String placeOfSupply;

    @Column(nullable = false, length = 40)
    private String sellerId = "SELF";

    @Column(length = 40)
    private String parentOrderNumber;

    private boolean exchangeOrder;

    @Column(length = 40)
    private String source = "WEB";

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<OrderItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<OrderEvent> events = new ArrayList<>();

    public long activeItemTotal() {
        return items.stream().mapToLong(OrderItem::getLineTotal).sum();
    }

    public String contactEmail() {
        return user != null ? user.getEmail() : guestEmail;
    }

    public String getContactEmail() {
        return contactEmail();
    }

    public String contactPhone() {
        return user != null ? user.getPhone() : guestPhone;
    }

    public String getContactPhone() {
        return contactPhone();
    }

    public String displayName() {
        return user != null ? user.getName() : guestName;
    }

    public boolean isPaid() {
        return paymentStatus == PaymentStatus.PAID
                || paymentStatus == PaymentStatus.PARTIALLY_REFUNDED
                || paymentStatus == PaymentStatus.REFUNDED;
    }

    public boolean isCod() {
        return paymentMethod == PaymentMethod.COD;
    }
}
