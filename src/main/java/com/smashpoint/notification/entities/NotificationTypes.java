package com.smashpoint.notification.entities;

import java.util.List;
import java.util.Locale;

/**
 * Notification type keys used to look up the matching HTML email template in the database.
 * Every email send must use one of these keys.
 */
public final class NotificationTypes {

    public static final String WELCOME = "WELCOME";
    public static final String ACCOUNT_DISABLED = "ACCOUNT_DISABLED";
    public static final String TEMPORARY_PASSWORD = "TEMPORARY_PASSWORD";
    public static final String OTP = "OTP";
    public static final String ADMIN_2FA = "ADMIN_2FA";
    public static final String STOCK_ALERT = "STOCK_ALERT";

    public static final String ORDER_CONFIRMED = "ORDER_CONFIRMED";
    public static final String INVOICE_GENERATED = "INVOICE_GENERATED";
    public static final String ORDER_PACKED = "ORDER_PACKED";
    public static final String ORDER_SHIPPED = "ORDER_SHIPPED";
    public static final String ORDER_DELIVERED = "ORDER_DELIVERED";
    public static final String ORDER_RTO = "ORDER_RTO";
    public static final String ORDER_CANCELLED = "ORDER_CANCELLED";
    public static final String ORDER_TIMEOUT = "ORDER_TIMEOUT";

    public static final String PAYMENT_FAILED = "PAYMENT_FAILED";
    public static final String PAYMENT_REFUNDED = "PAYMENT_REFUNDED";
    public static final String REFUND_INITIATED = "REFUND_INITIATED";
    public static final String REFUND_COMPLETED = "REFUND_COMPLETED";
    public static final String REFUND_FAILED = "REFUND_FAILED";

    public static final String RETURN_REQUESTED = "RETURN_REQUESTED";
    public static final String RETURN_APPROVED = "RETURN_APPROVED";
    public static final String RETURN_REJECTED = "RETURN_REJECTED";
    public static final String RETURN_RECEIVED = "RETURN_RECEIVED";
    public static final String RETURN_COMPLETED = "RETURN_COMPLETED";

    public static final String REVIEW_APPROVED = "REVIEW_APPROVED";
    public static final String REVIEW_REJECTED = "REVIEW_REJECTED";
    public static final String REVIEW_REPLIED = "REVIEW_REPLIED";

    public static final String COMPLAINT_RECEIVED = "COMPLAINT_RECEIVED";
    public static final String COMPLAINT_ACKNOWLEDGED = "COMPLAINT_ACKNOWLEDGED";
    public static final String COMPLAINT_UPDATE = "COMPLAINT_UPDATE";
    public static final String COMPLAINT_RESOLVED = "COMPLAINT_RESOLVED";
    public static final String COMPLAINT_CLOSED = "COMPLAINT_CLOSED";
    public static final String COMPLAINT_TEAM_NEW = "COMPLAINT_TEAM_NEW";
    public static final String COMPLAINT_TEAM_CUSTOMER_REPLY = "COMPLAINT_TEAM_CUSTOMER_REPLY";
    public static final String COMPLAINT_TEAM_REOPENED = "COMPLAINT_TEAM_REOPENED";
    public static final String COMPLAINT_ESCALATION = "COMPLAINT_ESCALATION";

    public static final List<String> ALL = List.of(
            WELCOME, ACCOUNT_DISABLED, TEMPORARY_PASSWORD, OTP, ADMIN_2FA, STOCK_ALERT,
            ORDER_CONFIRMED, INVOICE_GENERATED, ORDER_PACKED, ORDER_SHIPPED, ORDER_DELIVERED,
            ORDER_RTO, ORDER_CANCELLED, ORDER_TIMEOUT,
            PAYMENT_FAILED, PAYMENT_REFUNDED, REFUND_INITIATED, REFUND_COMPLETED, REFUND_FAILED,
            RETURN_REQUESTED, RETURN_APPROVED, RETURN_REJECTED, RETURN_RECEIVED, RETURN_COMPLETED,
            REVIEW_APPROVED, REVIEW_REJECTED, REVIEW_REPLIED,
            COMPLAINT_RECEIVED, COMPLAINT_ACKNOWLEDGED, COMPLAINT_UPDATE, COMPLAINT_RESOLVED,
            COMPLAINT_CLOSED, COMPLAINT_TEAM_NEW, COMPLAINT_TEAM_CUSTOMER_REPLY,
            COMPLAINT_TEAM_REOPENED, COMPLAINT_ESCALATION
    );

    private NotificationTypes() {
    }

    public static String normalize(String type) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException("Notification type is required.");
        }
        return type.trim().toUpperCase(Locale.ROOT);
    }
}
