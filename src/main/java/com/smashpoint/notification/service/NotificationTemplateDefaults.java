package com.smashpoint.notification.service;

import static com.smashpoint.notification.entities.NotificationTypes.*;

import com.smashpoint.notification.entities.NotificationTypes;
import java.util.List;

/**
 * Built-in HTML email templates inserted on startup when missing. Administrators can edit
 * the stored rows through the admin API; existing rows are never overwritten on restart.
 */
public final class NotificationTemplateDefaults {

    private NotificationTemplateDefaults() {
    }

    public record Definition(String type, String name, String description, String subject, String htmlBody) {
    }

    public static List<Definition> all() {
        return List.of(
                new Definition(WELCOME, "Welcome email",
                        "Sent when a customer registers a new account.",
                        "Welcome to {{storeName}}, {{customerName}}!",
                        layout(h1("Welcome to {{storeName}}, {{customerName}}!")
                                + p("Your {{storeName}} account is ready. Find your perfect racket, "
                                + "shuttlecocks, court shoes and kit bags — all picked for players who "
                                + "love the game.")
                                + button("{{storeUrl}}/shop", "Start shopping")
                                + muted("Play hard,<br>Team {{storeName}}"))),

                new Definition(ACCOUNT_DISABLED, "Account disabled",
                        "Sent when an administrator disables a customer account.",
                        "Your {{storeName}} account has been disabled",
                        layout(h1("Account disabled")
                                + p("Hi {{customerName}},")
                                + p("Your {{storeName}} account has been disabled by an administrator.")
                                + box("<strong>Reason:</strong> {{reason}}")
                                + p("If you believe this was a mistake, contact us at "
                                + mail("{{supportEmail}}") + "."))),

                new Definition(TEMPORARY_PASSWORD, "Temporary password",
                        "Sent when an administrator resets a user's password and issues a temporary one.",
                        "Your {{storeName}} temporary password",
                        layout(h1("Your temporary password")
                                + p("Hi {{customerName}},")
                                + p("An administrator has reset your {{storeName}} password. Use this "
                                + "temporary password to sign in:")
                                + code("{{temporaryPassword}}")
                                + p("Sign in at " + link("{{storeUrl}}/login", "{{storeUrl}}/login")
                                + " and change it immediately from Account &gt; Security.")
                                + muted("If you did not request this reset, contact "
                                + mail("{{supportEmail}}") + " right away."))),

                new Definition(OTP, "Login / guest verification OTP",
                        "Sent with a one-time verification code for login, signup or guest checkout.",
                        "Your {{storeName}} verification code",
                        layout(h1("Verify your contact")
                                + p("{{purposeLine}}")
                                + code("{{code}}")
                                + p("This code expires in {{expiryMinutes}} minutes. Never share it with "
                                + "anyone — {{storeName}} will never ask for your code.")
                                + muted("If you did not request this code, you can safely ignore this email."))),

                new Definition(ADMIN_2FA, "Staff 2FA code",
                        "Sent with the second-factor verification code for staff sign-in.",
                        "Your {{storeName}} staff verification code",
                        layout(h1("Staff sign-in verification")
                                + p("Your staff sign-in code is:")
                                + code("{{code}}")
                                + p("It expires in {{expiryMinutes}} minutes. If this was not you, contact "
                                + "security immediately.")
                                + muted("Never share this code with anyone, including other staff members."))),

                new Definition(STOCK_ALERT, "Back-in-stock alert",
                        "Sent when a product variant a customer watches returns to stock.",
                        "Back in stock: {{productName}}",
                        layout(h1("Good news — it's back in stock")
                                + p("Hi {{customerName}},")
                                + p("<strong>{{productName}}</strong> (SKU {{sku}}) is back in stock at "
                                + "{{storeName}}. Order before it sells out again.")
                                + button("{{storeUrl}}/product/{{slug}}", "View product"))),

                new Definition(ORDER_CONFIRMED, "Order confirmed",
                        "Sent when an order is confirmed after payment or for cash on delivery.",
                        "Order {{orderNumber}} confirmed",
                        layout(h1("Your order is confirmed")
                                + p("Hi {{customerName}},")
                                + p("Your {{storeName}} order <strong>{{orderNumber}}</strong> is confirmed. "
                                + "We're getting it ready for you.")
                                + infoTable("Order number", "{{orderNumber}}",
                                        "Total", "{{orderTotal}}",
                                        "Payment", "{{paymentMethod}}",
                                        "Delivery", "{{deliveryLocation}}")
                                + button("{{storeUrl}}/orders/{{orderNumber}}", "View your order")
                                + muted("Track your order any time from your account."))),

                new Definition(INVOICE_GENERATED, "GST invoice generated",
                        "Sent when the GST invoice number is assigned on order confirmation.",
                        "GST invoice {{invoiceNumber}} for order {{orderNumber}}",
                        layout(h1("Your GST invoice is ready")
                                + p("Hi {{customerName}},")
                                + p("The GST invoice for your {{storeName}} order "
                                + "<strong>{{orderNumber}}</strong> is now available.")
                                + infoTable("Invoice number", "{{invoiceNumber}}",
                                        "Invoice date", "{{invoiceDate}}",
                                        "Order number", "{{orderNumber}}",
                                        "Order total", "{{orderTotal}}")
                                + button("{{invoiceUrl}}", "Download invoice (PDF)")
                                + muted("The download link opens the invoice on our web store. Keep it "
                                + "handy for warranty and tax records."))),

                new Definition(ORDER_PACKED, "Order packed",
                        "Sent when an order is packed and ready for courier pickup.",
                        "Order {{orderNumber}} is packed",
                        layout(h1("Your order is packed")
                                + p("Hi {{customerName}},")
                                + p("Good news — order <strong>{{orderNumber}}</strong> is packed and will "
                                + "be handed to the courier shortly.")
                                + button("{{storeUrl}}/orders/{{orderNumber}}", "View your order"))),

                new Definition(ORDER_SHIPPED, "Order shipped",
                        "Sent when an order is shipped with courier and tracking details.",
                        "Order {{orderNumber}} has shipped",
                        layout(h1("Your order has shipped")
                                + p("Hi {{customerName}},")
                                + p("Order <strong>{{orderNumber}}</strong> is on its way with "
                                + "{{courierName}}.")
                                + infoTable("Courier", "{{courierName}}",
                                        "AWB / tracking number", "{{awb}}")
                                + button("{{trackingUrl}}", "Track shipment")
                                + muted("You can also view order details any time at "
                                + link("{{storeUrl}}/orders/{{orderNumber}}",
                                "{{storeUrl}}/orders/{{orderNumber}}") + "."))),

                new Definition(ORDER_DELIVERED, "Order delivered",
                        "Sent when an order is marked delivered.",
                        "Order {{orderNumber}} delivered",
                        layout(h1("Delivered — enjoy your gear!")
                                + p("Hi {{customerName}},")
                                + p("Order <strong>{{orderNumber}}</strong> was delivered. We hope you "
                                + "love it!")
                                + p("Returns and exchanges are open for <strong>{{returnWindowDays}} days</strong> "
                                + "from delivery.")
                                + button("{{storeUrl}}/orders/{{orderNumber}}", "View your order"))),

                new Definition(ORDER_RTO, "Order returned to origin",
                        "Sent when a shipment is returned to origin (RTO).",
                        "Order {{orderNumber}} returned to origin",
                        layout(h1("Order returned to origin")
                                + p("Hi {{customerName}},")
                                + p("Delivery for order <strong>{{orderNumber}}</strong> could not be "
                                + "completed, so it is on its way back to us.")
                                + p("Any eligible refund will be processed automatically. If you have "
                                + "questions, contact " + mail("{{supportEmail}}") + ".")
                                + button("{{storeUrl}}/orders/{{orderNumber}}", "View your order"))),

                new Definition(ORDER_CANCELLED, "Order cancelled",
                        "Sent when an order is cancelled by the customer or the store.",
                        "Order {{orderNumber}} cancelled",
                        layout(h1("Your order was cancelled")
                                + p("Hi {{customerName}},")
                                + p("Order <strong>{{orderNumber}}</strong> has been cancelled. "
                                + "{{refundMessage}}")
                                + p("If this was unexpected, contact us at " + mail("{{supportEmail}}") + ".")
                                + button("{{storeUrl}}/orders/{{orderNumber}}", "View your order"))),

                new Definition(ORDER_TIMEOUT, "Order payment timeout",
                        "Sent when an unpaid order expires and its stock reservation is released.",
                        "Payment window expired for order {{orderNumber}}",
                        layout(h1("Your payment window expired")
                                + p("Hi {{customerName}},")
                                + p("We did not receive payment for order <strong>{{orderNumber}}</strong> "
                                + "within {{timeoutMinutes}} minutes, so we released the reserved stock.")
                                + p("No money has been captured. You can place the order again any time.")
                                + button("{{storeUrl}}/shop", "Shop again")
                                + muted("Need help? Write to " + mail("{{supportEmail}}") + "."))),

                new Definition(PAYMENT_FAILED, "Payment failed",
                        "Sent when a payment attempt fails and the customer can retry.",
                        "Payment failed for order {{orderNumber}}",
                        layout(h1("Payment could not be completed")
                                + p("Hi {{customerName}},")
                                + p("There was a problem with the payment for order "
                                + "<strong>{{orderNumber}}</strong>.")
                                + p("If any money was captured, it will be refunded automatically. You can "
                                + "retry the payment from your order page.")
                                + button("{{storeUrl}}/orders/{{orderNumber}}", "Retry payment")
                                + muted("Need help? Write to " + mail("{{supportEmail}}") + "."))),

                new Definition(PAYMENT_REFUNDED, "Payment auto-refunded",
                        "Sent when a captured payment could not be fulfilled and was refunded automatically.",
                        "Payment refunded for order {{orderNumber}}",
                        layout(h1("Your payment has been refunded")
                                + p("Hi {{customerName}},")
                                + p("We captured a payment for order <strong>{{orderNumber}}</strong>, but "
                                + "the order could not be confirmed. The amount has been refunded "
                                + "automatically to your original payment method.")
                                + p("Banks usually take 5–7 business days to credit refunds.")
                                + button("{{storeUrl}}/orders/{{orderNumber}}", "View your order")
                                + muted("Need help? Write to " + mail("{{supportEmail}}") + "."))),

                new Definition(REFUND_INITIATED, "Refund initiated",
                        "Sent when a refund starts processing (including COD refunds).",
                        "Refund initiated for order {{orderNumber}}",
                        layout(h1("Your refund has been initiated")
                                + p("Hi {{customerName}},")
                                + p("A refund of <strong>{{refundAmount}}</strong> for order "
                                + "<strong>{{orderNumber}}</strong> has been initiated.")
                                + p("For online payments, the amount usually reaches your original payment "
                                + "method in 5–7 business days. For cash on delivery orders, our team will "
                                + "transfer the refund to your bank or UPI details.")
                                + button("{{storeUrl}}/orders/{{orderNumber}}", "View your order")
                                + muted("Need help? Write to " + mail("{{supportEmail}}") + "."))),

                new Definition(REFUND_COMPLETED, "Refund completed",
                        "Sent when a refund has been completed.",
                        "Refund completed for order {{orderNumber}}",
                        layout(h1("Your refund is complete")
                                + p("Hi {{customerName}},")
                                + p("A refund of <strong>{{refundAmount}}</strong> for order "
                                + "<strong>{{orderNumber}}</strong> has been completed.")
                                + p("Depending on your bank, the credit may take 5–7 business days to "
                                + "appear in your account.")
                                + button("{{storeUrl}}/orders/{{orderNumber}}", "View your order")
                                + muted("Need help? Write to " + mail("{{supportEmail}}") + "."))),

                new Definition(REFUND_FAILED, "Refund failed",
                        "Sent when a refund attempt fails and the team will retry.",
                        "Refund could not be processed for order {{orderNumber}}",
                        layout(h1("We couldn't process your refund")
                                + p("Hi {{customerName}},")
                                + p("We could not process the refund of <strong>{{refundAmount}}</strong> "
                                + "for order <strong>{{orderNumber}}</strong>.")
                                + p("Our team has been notified and will retry or contact you. If you need "
                                + "help, write to " + mail("{{supportEmail}}") + ".")
                                + button("{{storeUrl}}/orders/{{orderNumber}}", "View your order"))),

                new Definition(RETURN_REQUESTED, "Return requested",
                        "Sent when a customer submits a return or exchange request.",
                        "Return {{returnNumber}} request received",
                        layout(h1("We received your return request")
                                + p("Hi {{customerName}},")
                                + p("We received your {{resolution}} request for "
                                + "<strong>{{productName}}</strong> (order {{orderNumber}}, return "
                                + "{{returnNumber}}).")
                                + p("Our team will review it within 48 hours and keep you updated.")
                                + button("{{storeUrl}}/returns", "View your returns"))),

                new Definition(RETURN_APPROVED, "Return approved",
                        "Sent when a return or exchange request is approved.",
                        "Return {{returnNumber}} approved",
                        layout(h1("Your return is approved")
                                + p("Hi {{customerName}},")
                                + p("Your {{resolution}} request <strong>{{returnNumber}}</strong> for "
                                + "order {{orderNumber}} has been approved.")
                                + box("Keep the item unused with tags and original packaging. A courier "
                                + "partner will contact you for pickup. If you chose an exchange, the "
                                + "replacement ships after we receive the original item.")
                                + button("{{storeUrl}}/returns", "View your returns"))),

                new Definition(RETURN_REJECTED, "Return rejected",
                        "Sent when a return or exchange request is rejected.",
                        "Return {{returnNumber}} could not be approved",
                        layout(h1("We couldn't approve your return")
                                + p("Hi {{customerName}},")
                                + p("We reviewed your request <strong>{{returnNumber}}</strong> for order "
                                + "{{orderNumber}} and could not approve it.")
                                + box("<strong>Reason:</strong> {{reason}}")
                                + p("If you have questions, contact " + mail("{{supportEmail}}")
                                + " or our Grievance Officer at " + mail("{{grievanceOfficerEmail}}") + "."))),

                new Definition(RETURN_RECEIVED, "Return item received",
                        "Sent when a returned item is received and passes quality check.",
                        "Return {{returnNumber}} received",
                        layout(h1("We received your returned item")
                                + p("Hi {{customerName}},")
                                + p("The returned item for <strong>{{returnNumber}}</strong> (order "
                                + "{{orderNumber}}) passed our quality check.")
                                + box("{{nextStep}}")
                                + button("{{storeUrl}}/returns", "View your returns"))),

                new Definition(RETURN_COMPLETED, "Return completed",
                        "Sent when a return refund or exchange is completed.",
                        "Return {{returnNumber}} completed",
                        layout(h1("Your return is complete")
                                + p("Hi {{customerName}},")
                                + p("Return <strong>{{returnNumber}}</strong> for order {{orderNumber}} is "
                                + "now complete.")
                                + box("{{resolutionMessage}}")
                                + button("{{storeUrl}}/returns", "View your returns"))),

                new Definition(REVIEW_APPROVED, "Review approved",
                        "Sent when a customer review is approved and published.",
                        "Your review is live on {{storeName}}",
                        layout(h1("Your review is live")
                                + p("Hi {{customerName}},")
                                + p("Thanks for reviewing <strong>{{productName}}</strong>. Your "
                                + "{{rating}}-star review is now visible on {{storeName}}.")
                                + button("{{storeUrl}}/product/{{slug}}", "View product"))),

                new Definition(REVIEW_REJECTED, "Review rejected",
                        "Sent when a customer review is rejected during moderation.",
                        "Your {{storeName}} review could not be published",
                        layout(h1("Your review could not be published")
                                + p("Hi {{customerName}},")
                                + p("We could not publish your review for "
                                + "<strong>{{productName}}</strong>.")
                                + box("<strong>Reason:</strong> {{reason}}")
                                + p("If you have questions, contact " + mail("{{supportEmail}}") + "."))),

                new Definition(REVIEW_REPLIED, "Review replied",
                        "Sent when the store replies to a customer review.",
                        "{{storeName}} replied to your review",
                        layout(h1("We replied to your review")
                                + p("Hi {{customerName}},")
                                + p("Our team replied to your review of <strong>{{productName}}</strong>:")
                                + box("{{replyMessage}}")
                                + button("{{storeUrl}}/product/{{slug}}", "View product"))),

                new Definition(COMPLAINT_RECEIVED, "Complaint received",
                        "Customer acknowledgement sent when a complaint ticket is created.",
                        "We received your complaint {{ticketNumber}}",
                        layout(h1("We received your complaint")
                                + p("Hi {{customerName}},")
                                + p("We have received your complaint \"{{complaintSubject}}\" (ticket "
                                + "<strong>{{ticketNumber}}</strong>).")
                                + p("Our grievance team will acknowledge it by <strong>{{slaDue}}</strong> "
                                + "and work to resolve it within 30 days.")
                                + p("Track updates any time under SmashPoint &gt; Help &gt; Complaints using "
                                + "ticket {{ticketNumber}}.")
                                + button("{{storeUrl}}/complaints", "View your complaints"))),

                new Definition(COMPLAINT_ACKNOWLEDGED, "Complaint acknowledged",
                        "Sent to the customer when a complaint is acknowledged.",
                        "Complaint {{ticketNumber}} acknowledged",
                        layout(h1("Your complaint has been acknowledged")
                                + p("Hi {{customerName}},")
                                + p("We have acknowledged complaint <strong>{{ticketNumber}}</strong>.")
                                + box("{{note}}")
                                + p("We will keep you updated until it is resolved."))),

                new Definition(COMPLAINT_UPDATE, "Complaint update",
                        "Sent to the customer when staff post a public reply on a complaint.",
                        "Update on complaint {{ticketNumber}}",
                        layout(h1("New update on your complaint")
                                + p("Hi {{customerName}},")
                                + p("Our team posted an update on complaint "
                                + "<strong>{{ticketNumber}}</strong>:")
                                + box("{{updateMessage}}")
                                + button("{{storeUrl}}/complaints", "View complaint"))),

                new Definition(COMPLAINT_RESOLVED, "Complaint resolved",
                        "Sent to the customer when a complaint is resolved.",
                        "Complaint {{ticketNumber}} resolved",
                        layout(h1("Your complaint has been resolved")
                                + p("Hi {{customerName}},")
                                + p("Our team has resolved complaint <strong>{{ticketNumber}}</strong>.")
                                + box("{{resolution}}")
                                + p("If you are not satisfied, reply to this ticket or contact our "
                                + "Grievance Officer {{grievanceOfficerName}} at "
                                + mail("{{grievanceOfficerEmail}}") + "."))),

                new Definition(COMPLAINT_CLOSED, "Complaint closed",
                        "Sent to the customer when a complaint is closed.",
                        "Complaint {{ticketNumber}} closed",
                        layout(h1("Your complaint has been closed")
                                + p("Hi {{customerName}},")
                                + p("Complaint <strong>{{ticketNumber}}</strong> has been closed.")
                                + p("If you still need help, reopen it from your account or contact our "
                                + "Grievance Officer {{grievanceOfficerName}} at "
                                + mail("{{grievanceOfficerEmail}}") + ".")
                                + button("{{storeUrl}}/complaints", "View your complaints"))),

                new Definition(COMPLAINT_TEAM_NEW, "New complaint (support team)",
                        "Internal alert to support and the grievance officer when a complaint is filed.",
                        "New complaint {{ticketNumber}}",
                        layout(h1("New complaint received")
                                + p("A new complaint has been filed and needs review.")
                                + infoTable("Ticket", "{{ticketNumber}}",
                                        "Category", "{{complaintCategory}}",
                                        "Priority", "{{priority}}",
                                        "Subject", "{{complaintSubject}}",
                                        "Customer", "{{customerName}}",
                                        "Email", "{{customerEmail}}",
                                        "Phone", "{{customerPhone}}",
                                        "Order", "{{orderNumber}}",
                                        "SLA due", "{{slaDue}}")
                                + muted("This is an internal notification from {{storeName}}."))),

                new Definition(COMPLAINT_TEAM_CUSTOMER_REPLY, "Complaint customer reply (support team)",
                        "Internal alert when a customer adds a message to a complaint.",
                        "Customer replied on {{ticketNumber}}",
                        layout(h1("Customer replied to a complaint")
                                + p("<strong>{{customerName}}</strong> replied on ticket "
                                + "<strong>{{ticketNumber}}</strong>:")
                                + box("{{customerMessage}}")
                                + muted("Sign in to the support console to respond."))),

                new Definition(COMPLAINT_TEAM_REOPENED, "Complaint reopened (support team)",
                        "Internal alert when a customer reopens a complaint.",
                        "Complaint {{ticketNumber}} reopened",
                        layout(h1("Complaint reopened")
                                + p("<strong>{{customerName}}</strong> reopened complaint "
                                + "<strong>{{ticketNumber}}</strong>.")
                                + muted("Sign in to the support console to review the ticket."))),

                new Definition(COMPLAINT_ESCALATION, "Complaint SLA escalation",
                        "Sent to the grievance officer when a complaint breaches its SLA.",
                        "Complaint SLA escalation: {{ticketNumber}}",
                        layout(h1("Complaint SLA escalation")
                                + p("Ticket <strong>{{ticketNumber}}</strong> needs immediate attention.")
                                + box("{{escalationReason}}")
                                + infoTable("Ticket", "{{ticketNumber}}",
                                        "Customer", "{{customerName}}",
                                        "Priority", "{{priority}}")
                                + muted("This escalation was generated automatically by {{storeName}} "
                                + "SLA monitoring.")))
        );
    }

    private static String layout(String content) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>{{storeName}}</title>
                </head>
                <body style="margin:0;padding:0;background:#f3f6f0;font-family:Arial,Helvetica,sans-serif;color:#18201c;">
                  <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="background:#f3f6f0;padding:24px 12px;">
                    <tr>
                      <td align="center">
                        <table role="presentation" width="600" cellpadding="0" cellspacing="0" style="width:100%;max-width:600px;background:#ffffff;border:1px solid #e3e8e1;border-radius:12px;overflow:hidden;">
                          <tr>
                            <td style="background:#18201c;padding:20px 28px;color:#ffffff;font-size:20px;font-weight:bold;letter-spacing:0.4px;">
                              {{storeName}} <span style="color:#c8f135;">&#9679;</span>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:28px;">
                """ + content + """
                            </td>
                          </tr>
                          <tr>
                            <td style="background:#f3f6f0;padding:18px 28px;font-size:12px;line-height:1.6;color:#5f6963;">
                              Need help? Write to <a href="mailto:{{supportEmail}}" style="color:#18201c;">{{supportEmail}}</a> or call {{supportPhone}}.<br>
                              {{storeName}} &middot; Badminton gear for every court.<br>
                              &copy; {{currentYear}} {{storeName}}. All prices in INR.
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """;
    }

    private static String h1(String html) {
        return "<h1 style=\"margin:0 0 16px;font-size:22px;line-height:1.3;color:#18201c;\">" + html + "</h1>";
    }

    private static String p(String html) {
        return "<p style=\"margin:0 0 14px;font-size:15px;line-height:1.6;color:#18201c;\">" + html + "</p>";
    }

    private static String muted(String html) {
        return "<p style=\"margin:0 0 14px;font-size:13px;line-height:1.6;color:#5f6963;\">" + html + "</p>";
    }

    private static String box(String html) {
        return "<div style=\"margin:16px 0;padding:16px 18px;background:#f3f6f0;border-left:4px solid #c8f135;border-radius:6px;font-size:15px;line-height:1.6;color:#18201c;\">"
                + html + "</div>";
    }

    private static String code(String value) {
        return "<div style=\"margin:18px 0;padding:18px;background:#18201c;border-radius:8px;text-align:center;font-size:28px;letter-spacing:5px;font-weight:bold;color:#c8f135;\">"
                + value + "</div>";
    }

    private static String button(String href, String label) {
        return "<p style=\"margin:22px 0 10px;\"><a href=\"" + href
                + "\" style=\"display:inline-block;background:#18201c;color:#c8f135;text-decoration:none;font-size:15px;font-weight:bold;padding:12px 22px;border-radius:6px;\">"
                + label + "</a></p>";
    }

    private static String link(String href, String label) {
        return "<a href=\"" + href + "\" style=\"color:#18201c;\">" + label + "</a>";
    }

    private static String mail(String address) {
        return "<a href=\"mailto:" + address + "\" style=\"color:#18201c;\">" + address + "</a>";
    }

    private static String infoTable(String... labelValuePairs) {
        StringBuilder html = new StringBuilder(
                "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                        + "style=\"margin:16px 0;border-collapse:collapse;border:1px solid #e3e8e1;border-radius:8px;\">");
        for (int i = 0; i + 1 < labelValuePairs.length; i += 2) {
            html.append("<tr>")
                    .append("<td style=\"padding:10px 14px;border-bottom:1px solid #eef2ed;font-size:12px;"
                            + "color:#5f6963;text-transform:uppercase;letter-spacing:0.4px;width:42%;\">")
                    .append(labelValuePairs[i])
                    .append("</td>")
                    .append("<td style=\"padding:10px 14px;border-bottom:1px solid #eef2ed;font-size:14px;"
                            + "color:#18201c;font-weight:bold;\">")
                    .append(labelValuePairs[i + 1])
                    .append("</td></tr>");
        }
        return html.append("</table>").toString();
    }
}
