package com.smashpoint.payment.service;

import com.smashpoint.common.ApiException;
import com.smashpoint.config.AppProperties;
import com.smashpoint.content.entities.DeliveryPincode;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderEvent;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.entities.PaymentStatus;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.order.service.OrderFinalizer;
import com.smashpoint.payment.beans.*;
import com.smashpoint.payment.beans.PaymentAttemptView;
import com.smashpoint.payment.beans.PaymentInitView;
import com.smashpoint.payment.beans.PaymentStatusView;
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
import com.smashpoint.payment.service.impl.*;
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

public interface PaymentService {

    public PaymentInitView initiate(Order order, PaymentMethod method);

    public Payment createCodAttempt(Order order);

    public PaymentInitView retry(String orderNumber, PaymentMethod method);

    public PaymentStatusView status(String orderNumber);

    public PaymentStatusView completeMockPayment(String orderNumber, boolean success, String note);

    public WebhookResponse handleWebhook(String rawBody, String signature, Map<String, String> headers);

    public Refund refundOrder(Order order, long amount, String reason, String actor, String idempotencyKey);

    public Refund refundCapturedPayment(Order order, Payment payment, long amount, String reason, String actor, String idempotencyKey);

    public Refund retryRefund(Long refundId);

    public Refund markRefundProcessed(Long refundId, String note);

    public void reconcileAttempt(Long paymentId);

    public List<Long> pendingRazorpayPaymentIds();
}
