package com.smashpoint.report.controller;

import com.smashpoint.complaint.beans.ComplaintStats;
import com.smashpoint.complaint.service.ComplaintService;
import com.smashpoint.report.beans.*;
import com.smashpoint.report.beans.CustomerReport;
import com.smashpoint.report.beans.Dashboard;
import com.smashpoint.report.beans.GstReport;
import com.smashpoint.report.beans.InventoryReport;
import com.smashpoint.report.beans.ReturnReport;
import com.smashpoint.report.beans.SalesReport;
import com.smashpoint.report.service.*;
import com.smashpoint.report.service.ReportService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE','MARKETING_MANAGER','INVENTORY_STAFF','CUSTOMER_SUPPORT','GRIEVANCE_OFFICER')")
public class ReportController {

    private final ReportService reportService;
    private final ComplaintService complaintService;

    @GetMapping("/dashboard")
    public ResponseEntity<Dashboard> dashboard(@RequestParam(defaultValue = "30") int days) {
        return ResponseEntity.ok(reportService.dashboard(days));
    }

    @GetMapping("/sales")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE','MARKETING_MANAGER')")
    public ResponseEntity<SalesReport> sales(@RequestParam(required = false) Instant from,
                                        @RequestParam(required = false) Instant to) {
        return ResponseEntity.ok(reportService.sales(from, to));
    }

    @GetMapping("/gst")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE')")
    public ResponseEntity<GstReport> gst(@RequestParam(required = false) Instant from,
                                    @RequestParam(required = false) Instant to) {
        return ResponseEntity.ok(reportService.gst(from, to));
    }

    @GetMapping("/inventory")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE','INVENTORY_STAFF')")
    public ResponseEntity<InventoryReport> inventory() {
        return ResponseEntity.ok(reportService.inventory());
    }

    @GetMapping("/returns")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE','CUSTOMER_SUPPORT')")
    public ResponseEntity<ReturnReport> returns(@RequestParam(required = false) Instant from,
                                           @RequestParam(required = false) Instant to) {
        return ResponseEntity.ok(reportService.returns(from, to));
    }

    @GetMapping("/customers")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','FINANCE','MARKETING_MANAGER')")
    public ResponseEntity<CustomerReport> customers(@RequestParam(required = false) Instant from,
                                               @RequestParam(required = false) Instant to) {
        return ResponseEntity.ok(reportService.customers(from, to));
    }

    @GetMapping("/complaints")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','CUSTOMER_SUPPORT','GRIEVANCE_OFFICER')")
    public ResponseEntity<ComplaintStats> complaints() {
        return ResponseEntity.ok(complaintService.stats());
    }
}
