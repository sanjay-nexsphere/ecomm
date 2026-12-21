package com.smashpoint.returns.service;

import com.smashpoint.auth.entities.User;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.repository.ProductVariantRepository;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.PagedResponse;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.inventory.beans.Reservation;
import com.smashpoint.inventory.service.InventoryService;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.beans.ReturnRequest;
import com.smashpoint.order.beans.ReturnResolution;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.AddressSnapshot;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderEvent;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.order.entities.OrderItemStatus;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.entities.PaymentStatus;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.repository.OrderItemRepository;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.order.service.*;
import com.smashpoint.payment.service.PaymentService;
import com.smashpoint.returns.beans.*;
import com.smashpoint.returns.beans.ReturnDecisionRequest;
import com.smashpoint.returns.beans.ReturnRejectRequest;
import com.smashpoint.returns.beans.ReturnView;
import com.smashpoint.returns.controller.*;
import com.smashpoint.returns.entities.*;
import com.smashpoint.returns.entities.ReturnCase;
import com.smashpoint.returns.entities.ReturnStatus;
import com.smashpoint.returns.repository.*;
import com.smashpoint.returns.repository.ReturnCaseRepository;
import com.smashpoint.security.AuthUser;
import java.time.format.DateTimeFormatter;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.util.concurrent.ThreadLocalRandom;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface ReturnService {

    public ReturnView request(AuthUser auth, String orderNumber, ReturnRequest request);

    public List<ReturnView> myReturns(AuthUser auth);

    public ReturnView myReturn(AuthUser auth, String returnNumber);

    public ReturnView cancel(AuthUser auth, String returnNumber);

    public PagedResponse<ReturnView> adminSearch(ReturnStatus status, String q, int page, int size);

    public ReturnView adminReturn(String returnNumber);

    public ReturnView approve(String returnNumber, ReturnDecisionRequest request, String actor);

    public ReturnView reject(String returnNumber, ReturnRejectRequest request, String actor);

    public ReturnView receive(String returnNumber, ReturnDecisionRequest request, String actor);

    public ReturnView complete(String returnNumber, ReturnDecisionRequest request, String actor);

    public ReturnView view(ReturnCase returnCase);
}
