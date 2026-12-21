package com.smashpoint.report.service;

import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.common.ApiException;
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

public interface ReportService {

    public Dashboard dashboard(int days);

    public SalesReport sales(Instant from, Instant to);

    public GstReport gst(Instant from, Instant to);

    public InventoryReport inventory();

    public ReturnReport returns(Instant from, Instant to);

    public CustomerReport customers(Instant from, Instant to);
}
