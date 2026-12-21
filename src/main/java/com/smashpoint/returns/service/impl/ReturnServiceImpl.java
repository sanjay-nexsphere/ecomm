package com.smashpoint.returns.service.impl;

import com.smashpoint.auth.entities.User;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.repository.ProductVariantRepository;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.PagedResponse;
import com.smashpoint.common.StorageService;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.inventory.beans.Reservation;
import com.smashpoint.inventory.service.InventoryService;
import com.smashpoint.notification.entities.NotificationTypes;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.notification.service.NotificationVariables;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.beans.ReturnRequest;
import com.smashpoint.order.beans.ReturnResolution;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.AddressSnapshot;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderEvent;
import com.smashpoint.order.entities.OrderEventType;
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
import com.smashpoint.returns.service.*;
import com.smashpoint.returns.service.ReturnService;
import com.smashpoint.security.AuthUser;
import java.time.format.DateTimeFormatter;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.util.concurrent.ThreadLocalRandom;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReturnServiceImpl implements ReturnService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyMMdd");
    private static final List<ReturnStatus> OPEN = List.of(ReturnStatus.REQUESTED,
            ReturnStatus.APPROVED, ReturnStatus.RECEIVED);

    private final ReturnCaseRepository returnRepository;
    private final StorageService storageService;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductVariantRepository variantRepository;
    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final ContentService contentService;
    private final NotificationService notificationService;

    // ------------------------------------------------------------------ customer

    @Transactional
    public ReturnView request(AuthUser auth, String orderNumber,
                                         ReturnRequest request) {
        Long userId = requireCustomer(auth);
        Order order = orderRepository.findByOrderNumberAndUserId(orderNumber, userId)
                .orElseThrow(() -> ApiException.notFound("Order not found."));
        if (order.getStatus() != OrderStatus.DELIVERED && order.getStatus() != OrderStatus.RETURN_REQUESTED) {
            throw ApiException.conflict("RETURN_NOT_OPEN", "Returns are available after delivery.");
        }
        if (order.getReturnDeadline() != null && !order.getReturnDeadline().isAfter(Instant.now())) {
            throw ApiException.conflict("RETURN_WINDOW_CLOSED",
                    "The return window for this order has closed. Contact support if the item is faulty.");
        }
        OrderItem item = order.getItems().stream().filter(i -> i.getId().equals(request.orderItemId()))
                .findFirst().orElseThrow(() -> ApiException.notFound("Order item not found."));
        long openQuantity = returnRepository.openQuantityForItem(item.getId());
        long available = item.getQuantity() - item.getCancelledQuantity() - item.getReturnedQuantity()
                - openQuantity;
        if (available <= 0) {
            throw ApiException.conflict("RETURN_ALREADY_REQUESTED",
                    "A return or exchange is already open for this item.");
        }
        if (request.quantity() > available) {
            throw ApiException.badRequest("You can request up to " + available + " unit(s).");
        }
        ProductVariant replacement = null;
        if (request.resolution() == ReturnResolution.EXCHANGE) {
            if (request.replacementVariantId() == null) {
                throw ApiException.badRequest("Choose the replacement size or variant.");
            }
            replacement = variantRepository.findById(request.replacementVariantId())
                    .orElseThrow(() -> ApiException.notFound("Replacement variant not found."));
            if (!replacement.isActive() || !replacement.getProduct().isActive()
                    || !replacement.getProduct().getId().equals(item.getProduct().getId())) {
                throw ApiException.badRequest("Choose an available variant of the same product.");
            }
            if (replacement.getAvailableStock() < request.quantity()) {
                throw ApiException.conflict("REPLACEMENT_OUT_OF_STOCK",
                        "The replacement variant does not have enough stock.");
            }
        }
        ReturnCase returnCase = new ReturnCase();
        returnCase.setReturnNumber(nextReturnNumber());
        returnCase.setOrder(order);
        returnCase.setOrderItem(item);
        returnCase.setUser(item.getOrder().getUser());
        returnCase.setQuantity(request.quantity());
        returnCase.setResolution(request.resolution());
        returnCase.setStatus(ReturnStatus.REQUESTED);
        returnCase.setReason(request.reason());
        returnCase.setDescription(request.description());
        returnCase.setImages(request.images() == null ? List.of()
                : request.images().stream().filter(s -> s != null && !s.isBlank()).limit(8).toList());
        returnCase.setReplacementVariant(replacement);
        returnCase.setRequestedAt(Instant.now());
        returnCase.setRefundAmount(estimatedRefund(returnCase));
        returnRepository.save(returnCase);

        item.setStatus(OrderItemStatus.RETURN_REQUESTED);
        order.setStatus(OrderStatus.RETURN_REQUESTED);
        order.getEvents().add(OrderEvent.of(order, OrderEventType.RETURN_REQUESTED,
                "Return " + returnCase.getReturnNumber() + " requested for "
                        + request.quantity() + " × " + item.getProductName() + " ("
                        + request.resolution().name().toLowerCase() + ").", auth.name()));
        orderRepository.save(order);
        notify(order, NotificationTypes.RETURN_REQUESTED,
                NotificationVariables.of("customerName", order.displayName(),
                        "orderNumber", order.getOrderNumber(),
                        "returnNumber", returnCase.getReturnNumber(),
                        "resolution", request.resolution().name().toLowerCase(),
                        "productName", item.getProductName()),
                "Return request " + returnCase.getReturnNumber() + " received.");
        return view(returnCase);
    }

    @Transactional(readOnly = true)
    public List<ReturnView> myReturns(AuthUser auth) {
        return returnRepository.findByUserIdOrderByCreatedAtDesc(requireCustomer(auth)).stream()
                .map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public ReturnView myReturn(AuthUser auth, String returnNumber) {
        return returnRepository.findByReturnNumberAndUserId(returnNumber, requireCustomer(auth))
                .map(this::view)
                .orElseThrow(() -> ApiException.notFound("Return request not found."));
    }

    @Transactional
    public ReturnView cancel(AuthUser auth, String returnNumber) {
        Long userId = requireCustomer(auth);
        ReturnCase returnCase = returnRepository.findByReturnNumberAndUserId(returnNumber, userId)
                .orElseThrow(() -> ApiException.notFound("Return request not found."));
        if (returnCase.getStatus() != ReturnStatus.REQUESTED) {
            throw ApiException.conflict("RETURN_CANNOT_CANCEL",
                    "This return has already been processed. Contact support for help.");
        }
        returnCase.setStatus(ReturnStatus.CANCELLED);
        returnCase.setCancelledAt(Instant.now());
        returnRepository.save(returnCase);
        resetItem(returnCase.getOrderItem());
        refreshOrderStatus(returnCase.getOrder());
        returnCase.getOrder().getEvents().add(OrderEvent.of(returnCase.getOrder(),
                OrderEventType.NOTE, "Return " + returnNumber + " cancelled by customer.",
                auth.name()));
        orderRepository.save(returnCase.getOrder());
        return view(returnCase);
    }

    // ------------------------------------------------------------------ admin

    @Transactional(readOnly = true)
    public PagedResponse<ReturnView> adminSearch(ReturnStatus status, String q,
                                                            int page, int size) {
        return PagedResponse.of(returnRepository.adminSearch(status,
                q == null || q.isBlank() ? null : q.trim(),
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100))), this::view);
    }

    @Transactional(readOnly = true)
    public ReturnView adminReturn(String returnNumber) {
        return view(requireReturn(returnNumber));
    }

    @Transactional
    public ReturnView approve(String returnNumber, ReturnDecisionRequest request,
                                         String actor) {
        ReturnCase returnCase = requireReturn(returnNumber);
        if (returnCase.getStatus() != ReturnStatus.REQUESTED) {
            throw ApiException.conflict("INVALID_RETURN_STATE", "Only new requests can be approved.");
        }
        returnCase.setStatus(ReturnStatus.APPROVED);
        returnCase.setApprovedAt(Instant.now());
        returnCase.setAdminNote(request == null ? null : request.note());
        returnCase.setRefundAmount(estimatedRefund(returnCase));
        returnRepository.save(returnCase);
        Order order = returnCase.getOrder();
        order.getEvents().add(OrderEvent.of(order, OrderEventType.RETURN_APPROVED,
                "Return " + returnNumber + " approved. " + (request == null || request.note() == null
                        ? "Pickup will be scheduled." : request.note()), actor));
        orderRepository.save(order);
        notify(order, NotificationTypes.RETURN_APPROVED,
                NotificationVariables.of("customerName", order.displayName(),
                        "orderNumber", order.getOrderNumber(),
                        "returnNumber", returnNumber,
                        "resolution", returnCase.getResolution().name().toLowerCase()),
                "Return " + returnNumber + " approved.");
        return view(returnCase);
    }

    @Transactional
    public ReturnView reject(String returnNumber, ReturnRejectRequest request,
                                        String actor) {
        ReturnCase returnCase = requireReturn(returnNumber);
        if (returnCase.getStatus() != ReturnStatus.REQUESTED
                && returnCase.getStatus() != ReturnStatus.APPROVED) {
            throw ApiException.conflict("INVALID_RETURN_STATE", "This request can no longer be rejected.");
        }
        returnCase.setStatus(ReturnStatus.REJECTED);
        returnCase.setRejectionReason(request.reason());
        returnRepository.save(returnCase);
        resetItem(returnCase.getOrderItem());
        Order order = returnCase.getOrder();
        order.getEvents().add(OrderEvent.of(order, OrderEventType.RETURN_REJECTED,
                "Return " + returnNumber + " rejected: " + request.reason(), actor));
        orderRepository.save(order);
        refreshOrderStatus(order);
        notify(order, NotificationTypes.RETURN_REJECTED,
                NotificationVariables.of("customerName", order.displayName(),
                        "orderNumber", order.getOrderNumber(),
                        "returnNumber", returnNumber,
                        "reason", request.reason()),
                "Return " + returnNumber + " could not be approved.");
        return view(returnCase);
    }

    @Transactional
    public ReturnView receive(String returnNumber, ReturnDecisionRequest request,
                                         String actor) {
        ReturnCase returnCase = requireReturn(returnNumber);
        if (returnCase.getStatus() != ReturnStatus.APPROVED) {
            throw ApiException.conflict("INVALID_RETURN_STATE",
                    "Approve the return before marking it received.");
        }
        OrderItem item = returnCase.getOrderItem();
        inventoryService.restock(item.getVariant(), item.getWarehouseId(), returnCase.getQuantity(),
                "RETURN", returnNumber, "Returned item received and quality checked", actor);
        item.setReturnedQuantity(item.getReturnedQuantity() + returnCase.getQuantity());
        item.setStatus(returnedItemStatus(item));
        returnCase.setStatus(ReturnStatus.RECEIVED);
        returnCase.setReceivedAt(Instant.now());
        if (request != null && request.note() != null) {
            returnCase.setAdminNote(request.note());
        }
        returnRepository.save(returnCase);
        Order order = returnCase.getOrder();
        order.getEvents().add(OrderEvent.of(order, OrderEventType.RETURN_RECEIVED,
                "Return " + returnNumber + " received and quality checked.", actor));
        orderRepository.save(order);
        refreshOrderStatus(order);
        String nextStep = returnCase.getResolution() == ReturnResolution.REFUND
                ? "Your refund will be completed next."
                : "Your replacement will be dispatched next.";
        notify(order, NotificationTypes.RETURN_RECEIVED,
                NotificationVariables.of("customerName", order.displayName(),
                        "orderNumber", order.getOrderNumber(),
                        "returnNumber", returnNumber,
                        "nextStep", nextStep),
                "We received your return " + returnNumber + ".");
        return view(returnCase);
    }

    @Transactional
    public ReturnView complete(String returnNumber, ReturnDecisionRequest request,
                                          String actor) {
        ReturnCase returnCase = requireReturn(returnNumber);
        if (returnCase.getStatus() != ReturnStatus.RECEIVED) {
            throw ApiException.conflict("INVALID_RETURN_STATE",
                    "Mark the returned item as received before completing the case.");
        }
        OrderItem item = returnCase.getOrderItem();
        Order order = returnCase.getOrder();
        if (returnCase.getResolution() == ReturnResolution.REFUND) {
            long amount = Math.min(estimatedRefund(returnCase),
                    Math.max(order.getTotal() - order.getRefundedAmount(), 0));
            if (amount > 0) {
                if (!order.isPaid()) {
                    throw ApiException.conflict("PAYMENT_NOT_CAPTURED",
                            "No captured payment is available to refund yet.");
                }
                paymentService.refundOrder(order, amount, "Return " + returnNumber + " completed",
                        actor, "RETURN-" + returnNumber);
                item.setRefundedAmount(item.getRefundedAmount() + amount);
                returnCase.setRefundAmount(amount);
            }
            item.setStatus(returnedItemStatus(item));
            order.getEvents().add(OrderEvent.of(order, OrderEventType.RETURN_COMPLETED,
                    "Return " + returnNumber + " completed. Refund of Rs. " + amount / 100
                            + " initiated.", actor));
        } else {
            Order replacement = createReplacementOrder(returnCase, item, actor);
            returnCase.setReplacementOrder(replacement);
            item.setStatus(returnedItemStatus(item) == OrderItemStatus.RETURNED
                    ? OrderItemStatus.EXCHANGED : OrderItemStatus.PARTIALLY_RETURNED);
            order.getEvents().add(OrderEvent.of(order, OrderEventType.RETURN_COMPLETED,
                    "Exchange " + returnNumber + " completed. Replacement order "
                            + replacement.getOrderNumber() + " created.", actor));
        }
        returnCase.setStatus(ReturnStatus.COMPLETED);
        returnCase.setCompletedAt(Instant.now());
        if (request != null && request.note() != null) {
            returnCase.setAdminNote(request.note());
        }
        returnRepository.save(returnCase);
        orderRepository.save(order);
        refreshOrderStatus(order);
        String resolutionMessage = returnCase.getResolution() == ReturnResolution.REFUND
                ? "Your refund has been initiated to the original payment method. Banks usually take "
                + "5–7 business days to credit it."
                : "Your replacement is being prepared and will ship shortly.";
        notify(order, NotificationTypes.RETURN_COMPLETED,
                NotificationVariables.of("customerName", order.displayName(),
                        "orderNumber", order.getOrderNumber(),
                        "returnNumber", returnNumber,
                        "resolutionMessage", resolutionMessage),
                "Return " + returnNumber + " completed.");
        return view(returnCase);
    }

    // ------------------------------------------------------------------ replacement order

    private Order createReplacementOrder(ReturnCase returnCase, OrderItem returnedItem, String actor) {
        ProductVariant variant = returnCase.getReplacementVariant();
        if (variant == null) {
            throw ApiException.badRequest("The replacement variant is missing.");
        }
        if (variant.getAvailableStock() < returnCase.getQuantity()) {
            throw ApiException.conflict("REPLACEMENT_OUT_OF_STOCK",
                    "The replacement variant is out of stock. You can reject the exchange and offer a refund.");
        }
        Order original = returnCase.getOrder();
        Order replacement = new Order();
        replacement.setOrderNumber(nextExchangeNumber());
        replacement.setUser(original.getUser());
        replacement.setCustomerName(original.getCustomerName());
        replacement.setCustomerEmail(original.getCustomerEmail());
        replacement.setCustomerPhone(original.getCustomerPhone());
        replacement.setStatus(OrderStatus.CONFIRMED);
        replacement.setPaymentStatus(PaymentStatus.PAID);
        replacement.setPaymentMethod(original.getPaymentMethod());
        replacement.setSubtotal(0);
        replacement.setDiscount(0);
        replacement.setShippingFee(0);
        replacement.setCodFee(0);
        replacement.setTaxIncluded(0);
        replacement.setTotal(0);
        replacement.setShippingAddress(copy(original.getShippingAddress()));
        replacement.setBillingAddress(copy(original.getBillingAddress()));
        replacement.setPlacedAt(Instant.now());
        replacement.setConfirmedAt(Instant.now());
        replacement.setExchangeOrder(true);
        replacement.setParentOrderNumber(original.getOrderNumber());
        replacement.setCustomerNote("Exchange for return " + returnCase.getReturnNumber());
        replacement.setSource("EXCHANGE");

        Reservation reservation = inventoryService.reserve(variant.getId(),
                returnCase.getQuantity(), returnedItem.getWarehouseId(), "EXCHANGE",
                replacement.getOrderNumber());
        OrderItem item = new OrderItem();
        item.setOrder(replacement);
        item.setProduct(variant.getProduct());
        item.setVariant(variant);
        item.setProductName(variant.getProduct().getName());
        item.setSku(variant.getSku());
        item.setBrand(variant.getProduct().getBrand());
        item.setOptionSummary(optionSummary(variant));
        item.setImageUrl(variant.getImageUrl() != null ? variant.getImageUrl()
                : variant.getProduct().getPrimaryImageUrl());
        item.setHsnCode(variant.getProduct().getHsnCode() != null ? variant.getProduct().getHsnCode()
                : variant.getProduct().getCategory().getHsnCode());
        item.setQuantity(returnCase.getQuantity());
        item.setMrp(variant.getMrp());
        item.setUnitPrice(0);
        item.setDiscountShare(0);
        item.setLineTotal(0);
        item.setTaxableValue(0);
        item.setTaxAmount(0);
        item.setTaxRate(variant.getProduct().effectiveTaxRate());
        item.setWarehouseId(reservation.warehouseId());
        item.setInventoryId(reservation.inventoryId());
        replacement.getItems().add(item);
        replacement.getEvents().add(OrderEvent.of(replacement, OrderEventType.EXCHANGE_ORDER,
                "Zero-value replacement order for return " + returnCase.getReturnNumber()
                        + ". Original order " + original.getOrderNumber() + ".", actor));
        orderRepository.save(replacement);
        inventoryService.commitReservation(reservation, "EXCHANGE", replacement.getOrderNumber());
        return replacement;
    }

    // ------------------------------------------------------------------ helpers

    private void refreshOrderStatus(Order order) {
        long open = returnRepository.openForOrder(order.getId());
        boolean anyActive = order.getItems().stream().anyMatch(i -> i.activeQuantity() > 0);
        if (!anyActive) {
            order.setStatus(OrderStatus.RETURNED);
        } else if (open > 0) {
            order.setStatus(OrderStatus.RETURN_REQUESTED);
        } else if (order.getDeliveredAt() != null) {
            order.setStatus(OrderStatus.DELIVERED);
        }
        orderRepository.save(order);
    }

    private void resetItem(OrderItem item) {
        item.setStatus(item.getReturnedQuantity() > 0
                ? OrderItemStatus.PARTIALLY_RETURNED : OrderItemStatus.ACTIVE);
        orderItemRepository.save(item);
    }

    private OrderItemStatus returnedItemStatus(OrderItem item) {
        return item.getReturnedQuantity() + item.getCancelledQuantity() >= item.getQuantity()
                ? OrderItemStatus.RETURNED : OrderItemStatus.PARTIALLY_RETURNED;
    }

    private long estimatedRefund(ReturnCase returnCase) {
        OrderItem item = returnCase.getOrderItem();
        long value = Math.round(item.getLineTotal()
                * (returnCase.getQuantity() / (double) item.getQuantity()));
        return Math.max(Math.min(value, item.getLineTotal() - item.getRefundedAmount()), 0);
    }

    private ReturnCase requireReturn(String returnNumber) {
        return returnRepository.findByReturnNumber(returnNumber)
                .orElseThrow(() -> ApiException.notFound("Return request not found."));
    }

    private Long requireCustomer(AuthUser auth) {
        if (auth == null || auth.id() == null || auth.isGuest()) {
            throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "ACCOUNT_REQUIRED",
                    "Please sign in to continue.");
        }
        return auth.id();
    }

    private com.smashpoint.order.entities.AddressSnapshot copy(com.smashpoint.order.entities.AddressSnapshot source) {
        if (source == null) {
            return null;
        }
        return com.smashpoint.order.entities.AddressSnapshot.of(source.getFullName(), source.getPhone(),
                source.getLine1(), source.getLine2(), source.getCity(), source.getState(),
                source.getPincode(), source.getCountry());
    }

    private String optionSummary(ProductVariant variant) {
        if (variant.getOptionValues().isEmpty()) {
            return null;
        }
        return variant.getOptionValues().stream()
                .map(v -> v.getAttribute().getLabel() + ": " + v.getValue())
                .reduce((a, b) -> a + " · " + b).orElse(null);
    }

    private String nextReturnNumber() {
        String date = ZonedDateTime.now(ZoneId.of("Asia/Kolkata")).format(DATE);
        for (int i = 0; i < 10; i++) {
            String number = "RET-" + date + "-"
                    + String.format("%05d", ThreadLocalRandom.current().nextInt(100_000));
            if (returnRepository.findByReturnNumber(number).isEmpty()) {
                return number;
            }
        }
        return "RET-" + date + "-" + System.nanoTime() % 100_000;
    }

    private String nextExchangeNumber() {
        String date = ZonedDateTime.now(ZoneId.of("Asia/Kolkata")).format(DATE);
        for (int i = 0; i < 10; i++) {
            String number = "SP-EX-" + date + "-"
                    + String.format("%05d", ThreadLocalRandom.current().nextInt(100_000));
            if (orderRepository.findByOrderNumber(number).isEmpty()) {
                return number;
            }
        }
        return "SP-EX-" + date + "-" + System.nanoTime() % 100_000;
    }

    private void notify(Order order, String type, Map<String, Object> variables, String smsMessage) {
        try {
            if (order.getContactEmail() != null) {
                notificationService.sendEmail(type, order.getContactEmail(), variables,
                        "RETURN", order.getOrderNumber());
            }
            if (order.getContactPhone() != null) {
                notificationService.sms(order.getContactPhone(), "SmashPoint: " + smsMessage,
                        "RETURN", order.getOrderNumber());
            }
        } catch (Exception ex) {
            log.warn("Could not send return notification: {}", ex.getMessage());
        }
    }

    public ReturnView view(ReturnCase returnCase) {
        OrderItem item = returnCase.getOrderItem();
        Order order = returnCase.getOrder();
        return new ReturnView(returnCase.getId(), returnCase.getReturnNumber(),
                order.getOrderNumber(), item.getId(), item.getProductName(), item.getSku(),
                storageService.url(item.getImageUrl()), returnCase.getQuantity(), returnCase.getResolution().name(),
                returnCase.getStatus().name(), returnCase.getReason(), returnCase.getDescription(),
                List.copyOf(returnCase.getImages()), returnCase.getRefundAmount(),
                returnCase.getReplacementVariant() == null ? null
                        : returnCase.getReplacementVariant().getId(),
                returnCase.getReplacementVariant() == null ? null
                        : returnCase.getReplacementVariant().getSku(),
                returnCase.getReplacementOrder() == null ? null
                        : returnCase.getReplacementOrder().getOrderNumber(),
                returnCase.getAdminNote(), returnCase.getRejectionReason(), order.displayName(),
                order.getContactEmail(), order.getContactPhone(), returnCase.getRequestedAt(),
                returnCase.getApprovedAt(), returnCase.getReceivedAt(), returnCase.getCompletedAt());
    }
}
