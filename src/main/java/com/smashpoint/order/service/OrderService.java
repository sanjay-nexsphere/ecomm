package com.smashpoint.order.service;

import com.smashpoint.common.ApiException;
import com.smashpoint.common.ContactUtils;
import com.smashpoint.common.PagedResponse;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.inventory.beans.Reservation;
import com.smashpoint.inventory.service.InventoryService;
import com.smashpoint.invoice.service.InvoiceService;
import com.smashpoint.notification.service.NotificationService;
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
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.order.entities.OrderItemStatus;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.entities.PaymentStatus;
import com.smashpoint.order.entities.Shipment;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.repository.OrderItemRepository;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.order.repository.ShipmentRepository;
import com.smashpoint.payment.entities.Payment;
import com.smashpoint.payment.entities.PaymentAttemptStatus;
import com.smashpoint.payment.repository.PaymentRepository;
import com.smashpoint.payment.service.PaymentService;
import com.smashpoint.security.AuthUser;
import java.time.Instant;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface OrderService {

    public PagedResponse<OrderListItem> myOrders(AuthUser auth, int page, int size);

    public OrderView myOrder(AuthUser auth, String orderNumber);

    public OrderView track(String orderNumber, String contact);

    public OrderView cancel(AuthUser auth, String orderNumber, String reason);

    public OrderView cancelLine(AuthUser auth, String orderNumber, Long itemId, LineCancelRequest request);

    public OrderView addCustomerNote(AuthUser auth, String orderNumber, OrderNoteRequest request);

    public InvoiceDownload invoice(AuthUser auth, String orderNumber, String guestContact);

    public PagedResponse<OrderListItem> adminSearch(OrderStatus status, String q, Instant from, Instant to, int page, int size);

    public OrderView adminOrder(String orderNumber);

    public OrderView adminStatus(String orderNumber, AdminStatusRequest request, String actor);

    public OrderView adminNote(String orderNumber, String note, String actor);

    public InvoiceDownload adminInvoice(String orderNumber);

    public InvoiceDownload adminPackingSlip(String orderNumber);

    public InvoiceDownload adminPickList(String orderNumber);
}
