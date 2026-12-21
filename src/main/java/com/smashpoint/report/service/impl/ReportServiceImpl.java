package com.smashpoint.report.service.impl;

import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.StorageService;
import com.smashpoint.complaint.service.ComplaintService;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.inventory.entities.Inventory;
import com.smashpoint.inventory.repository.InventoryRepository;
import com.smashpoint.inventory.service.InventoryService;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.beans.ReturnResolution;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.order.service.*;
import com.smashpoint.payment.entities.PaymentMethod;
import com.smashpoint.report.beans.*;
import com.smashpoint.report.beans.ActionItem;
import com.smashpoint.report.beans.CategorySales;
import com.smashpoint.report.beans.CouponUsage;
import com.smashpoint.report.beans.CustomerReport;
import com.smashpoint.report.beans.CustomerSpend;
import com.smashpoint.report.beans.DailyPoint;
import com.smashpoint.report.beans.Dashboard;
import com.smashpoint.report.beans.GstReport;
import com.smashpoint.report.beans.GstRow;
import com.smashpoint.report.beans.InventoryReport;
import com.smashpoint.report.beans.InventoryRow;
import com.smashpoint.report.beans.Kpi;
import com.smashpoint.report.beans.LowStock;
import com.smashpoint.report.beans.PaymentMix;
import com.smashpoint.report.beans.RecentOrder;
import com.smashpoint.report.beans.ReturnReport;
import com.smashpoint.report.beans.SalesReport;
import com.smashpoint.report.beans.StatusCount;
import com.smashpoint.report.beans.TopProduct;
import com.smashpoint.report.controller.*;
import com.smashpoint.report.service.*;
import com.smashpoint.report.service.ReportService;
import com.smashpoint.returns.entities.ReturnCase;
import com.smashpoint.returns.entities.ReturnStatus;
import com.smashpoint.returns.repository.ReturnCaseRepository;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final Set<OrderStatus> RECOGNIZED = EnumSet.of(OrderStatus.CONFIRMED,
            OrderStatus.PACKED, OrderStatus.SHIPPED, OrderStatus.DELIVERED,
            OrderStatus.RETURN_REQUESTED, OrderStatus.RETURNED);

    private final OrderRepository orderRepository;
    private final ReturnCaseRepository returnRepository;
    private final UserRepository userRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryService inventoryService;
    private final ContentService contentService;
    private final ComplaintService complaintService;
    private final StorageService storageService;

    // ------------------------------------------------------------------ dashboard

    @Transactional(readOnly = true)
    public Dashboard dashboard(int days) {
        Range range = resolveRange(null, null, Math.min(Math.max(days, 1), 365));
        List<Order> orders = orderRepository.findPlacedBetween(range.from(), range.to());
        List<Order> recognized = orders.stream().filter(o -> RECOGNIZED.contains(o.getStatus())).toList();

        long revenue = recognized.stream().mapToLong(Order::getTotal).sum();
        long refunds = recognized.stream().mapToLong(Order::getRefundedAmount).sum();
        long net = Math.max(revenue - refunds, 0);
        long units = units(recognized);
        long newCustomers = userRepository.countCreatedBetween(range.from(), range.to());
        Kpi kpi = new Kpi(revenue, net, recognized.size(),
                recognized.isEmpty() ? 0 : net / recognized.size(), units, refunds, newCustomers,
                count(recognized, OrderStatus.DELIVERED), count(orders, OrderStatus.CANCELLED),
                orderRepository.countByStatus(OrderStatus.PAYMENT_PENDING));

        List<ActionItem> actions = new ArrayList<>();
        actions.add(new ActionItem("PAYMENT_PENDING", "Payments awaiting confirmation",
                orderRepository.countByStatus(OrderStatus.PAYMENT_PENDING),
                "/admin/orders?status=PAYMENT_PENDING"));
        actions.add(new ActionItem("RETURNS", "Return requests to review",
                returnRepository.countByStatusIn(List.of(ReturnStatus.REQUESTED)),
                "/admin/returns?status=REQUESTED"));
        actions.add(new ActionItem("COMPLAINTS", "Complaints past SLA",
                complaintService.stats().overdue(), "/admin/complaints?overdue=true"));
        actions.add(new ActionItem("LOW_STOCK", "Variants low on stock",
                inventoryRepository.countLowStock(), "/admin/inventory?low=true"));

        List<RecentOrder> recent = orderRepository.findTop10ByOrderByCreatedAtDesc().stream()
                .map(o -> new RecentOrder(o.getOrderNumber(), o.displayName(), o.getTotal(),
                        o.getStatus().name(), o.getPaymentStatus().name(), o.getCreatedAt()))
                .toList();

        return new Dashboard(range.from(), range.to(), kpi, series(recognized, range),
                statuses(orders), paymentMix(recognized), topProducts(recognized),
                lowStock(8), actions, recent);
    }

    // ------------------------------------------------------------------ sales

    @Transactional(readOnly = true)
    public SalesReport sales(Instant from, Instant to) {
        Range range = resolveRange(from, to, 30);
        List<Order> orders = orderRepository.findPlacedBetween(range.from(), range.to());
        List<Order> recognized = orders.stream().filter(o -> RECOGNIZED.contains(o.getStatus())).toList();
        long gross = recognized.stream().mapToLong(Order::getSubtotal).sum();
        long discounts = recognized.stream().mapToLong(Order::getDiscount).sum();
        long shipping = recognized.stream().mapToLong(Order::getShippingFee).sum();
        long codFees = recognized.stream().mapToLong(Order::getCodFee).sum();
        long tax = recognized.stream().mapToLong(Order::getTaxIncluded).sum();
        long refunds = recognized.stream().mapToLong(Order::getRefundedAmount).sum();
        long net = Math.max(recognized.stream().mapToLong(Order::getTotal).sum() - refunds, 0);

        Map<String, long[]> couponMap = new LinkedHashMap<>();
        for (Order order : recognized) {
            if (order.getCouponCode() == null || order.getCouponCode().isBlank()) {
                continue;
            }
            long[] values = couponMap.computeIfAbsent(order.getCouponCode().toUpperCase(Locale.ROOT),
                    k -> new long[3]);
            values[0]++;
            values[1] += order.getDiscount();
            values[2] += order.getTotal();
        }
        List<CouponUsage> coupons = couponMap.entrySet().stream()
                .map(e -> new CouponUsage(e.getKey(), e.getValue()[0], e.getValue()[1],
                        e.getValue()[2]))
                .sorted(Comparator.comparingLong(CouponUsage::discount).reversed())
                .toList();

        return new SalesReport(range.from(), range.to(), gross, discounts, shipping, codFees,
                tax, refunds, net, recognized.size(), units(recognized),
                recognized.isEmpty() ? 0 : net / recognized.size(), series(recognized, range),
                statuses(orders), paymentMix(recognized), categorySales(recognized),
                topProducts(recognized), coupons);
    }

    // ------------------------------------------------------------------ GST

    @Transactional(readOnly = true)
    public GstReport gst(Instant from, Instant to) {
        Range range = resolveRange(from, to, 30);
        StoreSettings settings = contentService.settings();
        List<Order> invoiced = orderRepository.findPlacedBetween(range.from(), range.to()).stream()
                .filter(o -> RECOGNIZED.contains(o.getStatus()) && o.getInvoiceNumber() != null).toList();
        Map<Integer, long[]> buckets = new TreeMap<>();
        long totalTaxable = 0;
        long totalCgst = 0;
        long totalSgst = 0;
        long totalIgst = 0;
        long refunded = 0;
        for (Order order : invoiced) {
            refunded += order.getRefundedAmount();
            boolean intraState = order.getShippingAddress() == null
                    || order.getShippingAddress().getState() == null
                    || order.getShippingAddress().getState().equalsIgnoreCase(settings.getState());
            for (OrderItem item : order.getItems()) {
                long[] bucket = buckets.computeIfAbsent(item.getTaxRate(), r -> new long[6]);
                long taxable = item.getTaxableValue();
                long tax = item.getTaxAmount();
                long cgst = intraState ? tax / 2 : 0;
                long sgst = intraState ? tax - cgst : 0;
                long igst = intraState ? 0 : tax;
                bucket[0] += taxable;
                bucket[1] += cgst;
                bucket[2] += sgst;
                bucket[3] += igst;
                bucket[4] += tax;
                totalTaxable += taxable;
                totalCgst += cgst;
                totalSgst += sgst;
                totalIgst += igst;
            }
        }
        List<GstRow> rows = new ArrayList<>();
        for (Map.Entry<Integer, long[]> entry : buckets.entrySet()) {
            long[] v = entry.getValue();
            rows.add(new GstRow(entry.getKey(), v[0], v[1], v[2], v[3], v[4],
                    invoiced.size()));
        }
        return new GstReport(range.from(), range.to(), settings.getGstin(),
                settings.getLegalName(), settings.getState(),
                totalTaxable, totalCgst, totalSgst, totalIgst, totalCgst + totalSgst + totalIgst,
                invoiced.size(), refunded, rows);
    }

    // ------------------------------------------------------------------ inventory

    @Transactional(readOnly = true)
    public InventoryReport inventory() {
        List<Inventory> stock = inventoryRepository.search(null, null, false);
        List<InventoryRow> rows = new ArrayList<>();
        long units = 0;
        long reserved = 0;
        long low = 0;
        long out = 0;
        long retail = 0;
        Set<Long> variants = new HashSet<>();
        for (Inventory item : stock) {
            int available = item.available();
            boolean isLow = available <= item.getLowStockThreshold();
            long value = (long) available * item.getVariant().getPrice();
            units += item.getOnHand();
            reserved += item.getReserved();
            retail += Math.max(value, 0);
            if (isLow) {
                low++;
            }
            if (available <= 0) {
                out++;
            }
            variants.add(item.getVariant().getId());
            rows.add(new InventoryRow(item.getVariant().getId(), item.getVariant().getSku(),
                    item.getVariant().getProduct().getName(), item.getWarehouse().getName(),
                    item.getOnHand(), item.getReserved(), available, item.getLowStockThreshold(),
                    isLow, Math.max(value, 0)));
        }
        rows.sort(Comparator.comparingInt(InventoryRow::available));
        return new InventoryReport(stock.size(), variants.size(), units, reserved, low, out,
                retail, rows);
    }

    // ------------------------------------------------------------------ returns

    @Transactional(readOnly = true)
    public ReturnReport returns(Instant from, Instant to) {
        Range range = resolveRange(from, to, 30);
        List<ReturnCase> cases = returnRepository.findByCreatedAtBetween(range.from(), range.to());
        Map<ReturnStatus, Long> statusCounts = new EnumMap<>(ReturnStatus.class);
        for (ReturnStatus status : ReturnStatus.values()) {
            statusCounts.put(status, 0L);
        }
        long refundedAmount = 0;
        long exchanges = 0;
        Map<Long, long[]> products = new LinkedHashMap<>();
        for (ReturnCase returnCase : cases) {
            statusCounts.merge(returnCase.getStatus(), 1L, Long::sum);
            if (returnCase.getRefundAmount() > 0) {
                refundedAmount += returnCase.getRefundAmount();
            }
            if (returnCase.getResolution() == ReturnResolution.EXCHANGE
                    && returnCase.getStatus() == ReturnStatus.COMPLETED) {
                exchanges++;
            }
            OrderItem item = returnCase.getOrderItem();
            long[] values = products.computeIfAbsent(item.getProduct().getId(), k -> new long[2]);
            values[0] += returnCase.getQuantity();
            values[1] += returnCase.getRefundAmount();
        }
        List<StatusCount> statuses = statusCounts.entrySet().stream()
                .map(e -> new StatusCount(e.getKey().name(), e.getValue())).toList();
        List<TopProduct> topReturned = products.entrySet().stream()
                .map(e -> {
                    OrderItem item = cases.stream()
                            .map(ReturnCase::getOrderItem)
                            .filter(i -> i.getProduct().getId().equals(e.getKey()))
                            .findFirst().orElse(null);
                    return new TopProduct(e.getKey(),
                            item == null ? "Product" : item.getProductName(),
                            item == null ? null : item.getProduct().getSlug(),
                            item == null ? null : storageService.url(item.getImageUrl()),
                            e.getValue()[0], e.getValue()[1]);
                })
                .sorted(Comparator.comparingLong(TopProduct::units).reversed())
                .limit(10).toList();
        return new ReturnReport(range.from(), range.to(),
                statusCounts.get(ReturnStatus.REQUESTED), statusCounts.get(ReturnStatus.APPROVED),
                statusCounts.get(ReturnStatus.RECEIVED), statusCounts.get(ReturnStatus.COMPLETED),
                statusCounts.get(ReturnStatus.REJECTED), statusCounts.get(ReturnStatus.CANCELLED),
                cases.stream().filter(c -> c.getRefundAmount() > 0).count(), exchanges, refundedAmount,
                statuses, topReturned);
    }

    // ------------------------------------------------------------------ customers

    @Transactional(readOnly = true)
    public CustomerReport customers(Instant from, Instant to) {
        Range range = resolveRange(from, to, 30);
        List<Order> recognized = orderRepository.findPlacedBetween(range.from(), range.to()).stream()
                .filter(o -> RECOGNIZED.contains(o.getStatus())).toList();
        Map<Long, long[]> byUser = new LinkedHashMap<>();
        long revenue = 0;
        for (Order order : recognized) {
            revenue += order.getTotal();
            if (order.getUser() == null) {
                continue;
            }
            long[] values = byUser.computeIfAbsent(order.getUser().getId(), k -> new long[2]);
            values[0]++;
            values[1] += order.getTotal();
        }
        long repeat = byUser.values().stream().filter(v -> v[0] > 1).count();
        Map<Long, User> users = userRepository.findAllById(byUser.keySet()).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        List<CustomerSpend> top = byUser.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue()[1], a.getValue()[1]))
                .limit(10)
                .map(e -> {
                    User user = users.get(e.getKey());
                    return new CustomerSpend(e.getKey(), user == null ? "Customer" : user.getName(),
                            user == null ? null : user.getEmail(), e.getValue()[0], e.getValue()[1]);
                }).toList();
        return new CustomerReport(range.from(), range.to(),
                userRepository.countCreatedBetween(range.from(), range.to()), byUser.size(), repeat,
                recognized.size(), revenue, top);
    }

    // ------------------------------------------------------------------ helpers

    private long count(List<Order> orders, OrderStatus status) {
        return orders.stream().filter(o -> o.getStatus() == status).count();
    }

    private long units(List<Order> orders) {
        return orders.stream().flatMap(o -> o.getItems().stream())
                .mapToLong(i -> Math.max(i.getQuantity() - i.getCancelledQuantity(), 0)).sum();
    }

    private List<DailyPoint> series(List<Order> orders, Range range) {
        Map<LocalDate, long[]> byDay = new TreeMap<>();
        for (LocalDate date = range.from().atZone(IST).toLocalDate();
             !date.isAfter(range.to().atZone(IST).toLocalDate()); date = date.plusDays(1)) {
            byDay.put(date, new long[3]);
        }
        for (Order order : orders) {
            Instant at = order.getPlacedAt() != null ? order.getPlacedAt() : order.getCreatedAt();
            if (at == null) {
                continue;
            }
            long[] values = byDay.get(at.atZone(IST).toLocalDate());
            if (values == null) {
                continue;
            }
            values[0] += order.getTotal() - order.getRefundedAmount();
            values[1]++;
            values[2] += order.getItems().stream()
                    .mapToLong(i -> Math.max(i.getQuantity() - i.getCancelledQuantity(), 0)).sum();
        }
        return byDay.entrySet().stream()
                .map(e -> new DailyPoint(e.getKey().toString(),
                        Math.max(e.getValue()[0], 0), e.getValue()[1], e.getValue()[2]))
                .toList();
    }

    private List<StatusCount> statuses(List<Order> orders) {
        Map<OrderStatus, Long> counts = new EnumMap<>(OrderStatus.class);
        for (OrderStatus status : OrderStatus.values()) {
            counts.put(status, 0L);
        }
        orders.forEach(o -> counts.merge(o.getStatus(), 1L, Long::sum));
        return counts.entrySet().stream()
                .map(e -> new StatusCount(e.getKey().name(), e.getValue()))
                .filter(s -> s.count() > 0).toList();
    }

    private List<PaymentMix> paymentMix(List<Order> orders) {
        Map<String, long[]> mix = new LinkedHashMap<>();
        for (Order order : orders) {
            PaymentMethod method = order.getPaymentMethod();
            long[] values = mix.computeIfAbsent(method == null ? "UNKNOWN" : method.name(),
                    k -> new long[2]);
            values[0]++;
            values[1] += order.getTotal();
        }
        return mix.entrySet().stream().map(e -> new PaymentMix(e.getKey(), e.getValue()[0],
                e.getValue()[1])).sorted(Comparator.comparingLong(PaymentMix::amount).reversed())
                .toList();
    }

    private List<TopProduct> topProducts(List<Order> orders) {
        Map<Long, long[]> products = new LinkedHashMap<>();
        Map<Long, OrderItem> items = new HashMap<>();
        for (Order order : orders) {
            for (OrderItem item : order.getItems()) {
                long[] values = products.computeIfAbsent(item.getProduct().getId(), k -> new long[2]);
                values[0] += Math.max(item.getQuantity() - item.getCancelledQuantity(), 0);
                values[1] += item.getLineTotal();
                items.putIfAbsent(item.getProduct().getId(), item);
            }
        }
        return products.entrySet().stream().map(e -> {
                    OrderItem item = items.get(e.getKey());
                    return new TopProduct(e.getKey(), item.getProductName(),
                            item.getProduct().getSlug(), storageService.url(item.getImageUrl()),
                            e.getValue()[0], e.getValue()[1]);
                }).sorted(Comparator.comparingLong(TopProduct::revenue).reversed())
                .limit(10).toList();
    }

    private List<CategorySales> categorySales(List<Order> orders) {
        Map<String, long[]> categories = new LinkedHashMap<>();
        for (Order order : orders) {
            for (OrderItem item : order.getItems()) {
                String name = item.getProduct().getCategory().getName();
                long[] values = categories.computeIfAbsent(name, k -> new long[2]);
                values[0] += Math.max(item.getQuantity() - item.getCancelledQuantity(), 0);
                values[1] += item.getLineTotal();
            }
        }
        return categories.entrySet().stream().map(e -> new CategorySales(e.getKey(),
                        e.getValue()[0], e.getValue()[1]))
                .sorted(Comparator.comparingLong(CategorySales::revenue).reversed()).toList();
    }

    private List<LowStock> lowStock(int limit) {
        return inventoryService.lowStockRows().stream().limit(limit)
                .map(row -> new LowStock(row.variantId(), row.sku(), row.productName(),
                        row.warehouseName(), row.available(), row.onHand(), row.lowStockThreshold()))
                .toList();
    }

    private Range resolveRange(Instant from, Instant to, int defaultDays) {
        Instant end = to == null ? Instant.now() : to;
        Instant start = from == null ? end.minus(defaultDays, ChronoUnit.DAYS) : from;
        if (start.isAfter(end)) {
            throw ApiException.badRequest("The start date must be before the end date.");
        }
        if (ChronoUnit.DAYS.between(start, end) > 366) {
            throw ApiException.badRequest("Choose a date range of up to 366 days.");
        }
        return new Range(start, end);
    }

    private record Range(Instant from, Instant to) {
    }
}
