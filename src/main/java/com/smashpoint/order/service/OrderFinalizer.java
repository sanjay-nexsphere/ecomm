package com.smashpoint.order.service;

import com.smashpoint.common.ApiException;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.inventory.beans.Reservation;
import com.smashpoint.inventory.service.InventoryService;
import com.smashpoint.marketing.service.CouponService;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.beans.Result;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderEvent;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.entities.PaymentStatus;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.payment.entities.Payment;
import com.smashpoint.payment.entities.PaymentAttemptStatus;
import com.smashpoint.payment.entities.PaymentMethod;
import com.smashpoint.payment.repository.PaymentRepository;
import java.time.Instant;
import java.time.Month;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface OrderFinalizer {

    public Result confirmPrepaid(Order order, Payment payment, String actor);

    public Result confirmCod(Order order, Payment payment, String actor);

    public void markCodCollected(Order order);

    public void expirePendingOrder(Long orderId);

    public void releaseAll(Order order, String referenceType);
}
