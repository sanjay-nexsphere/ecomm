package com.smashpoint.complaint.controller;

import com.smashpoint.common.PagedResponse;
import com.smashpoint.complaint.beans.*;
import com.smashpoint.complaint.beans.AcknowledgementDownload;
import com.smashpoint.complaint.beans.AddMessageRequest;
import com.smashpoint.complaint.beans.AdminReplyRequest;
import com.smashpoint.complaint.beans.AdminUpdateRequest;
import com.smashpoint.complaint.beans.AssignRequest;
import com.smashpoint.complaint.beans.ComplaintListItem;
import com.smashpoint.complaint.beans.ComplaintStats;
import com.smashpoint.complaint.beans.ComplaintView;
import com.smashpoint.complaint.beans.ResolveRequest;
import com.smashpoint.complaint.entities.*;
import com.smashpoint.complaint.entities.ComplaintCategory;
import com.smashpoint.complaint.entities.ComplaintPriority;
import com.smashpoint.complaint.entities.ComplaintStatus;
import com.smashpoint.complaint.repository.*;
import com.smashpoint.complaint.service.*;
import com.smashpoint.complaint.service.ComplaintService;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/complaints")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN','CUSTOMER_SUPPORT','GRIEVANCE_OFFICER')")
public class AdminComplaintController {

    private final ComplaintService complaintService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public ResponseEntity<PagedResponse<ComplaintListItem>> search(
            @RequestParam(required = false) ComplaintStatus status,
            @RequestParam(required = false) ComplaintCategory category,
            @RequestParam(required = false) ComplaintPriority priority,
            @RequestParam(defaultValue = "false") boolean overdue,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(complaintService.adminSearch(status, category, priority, overdue, q, page, size));
    }

    @GetMapping("/stats")
    public ResponseEntity<ComplaintStats> stats() {
        return ResponseEntity.ok(complaintService.stats());
    }

    @GetMapping("/{ticketNumber}")
    public ResponseEntity<ComplaintView> detail(@PathVariable String ticketNumber) {
        return ResponseEntity.ok(complaintService.adminView(ticketNumber));
    }

    @PostMapping("/{ticketNumber}/acknowledge")
    public ResponseEntity<ComplaintView> acknowledge(@PathVariable String ticketNumber,
                                                   @RequestBody(required = false)
                                                   AddMessageRequest request) {
        return ResponseEntity.ok(complaintService.acknowledge(ticketNumber, request, actor()));
    }

    @PostMapping("/{ticketNumber}/reply")
    public ResponseEntity<ComplaintView> reply(@PathVariable String ticketNumber,
                                             @Valid @RequestBody
                                             AdminReplyRequest request) {
        return ResponseEntity.ok(complaintService.reply(ticketNumber, request, actor()));
    }

    @PostMapping("/{ticketNumber}/assign")
    public ResponseEntity<ComplaintView> assign(@PathVariable String ticketNumber,
                                              @Valid @RequestBody AssignRequest request) {
        return ResponseEntity.ok(complaintService.assign(ticketNumber, request, actor()));
    }

    @PatchMapping("/{ticketNumber}")
    public ResponseEntity<ComplaintView> update(@PathVariable String ticketNumber,
                                              @Valid @RequestBody
                                              AdminUpdateRequest request) {
        return ResponseEntity.ok(complaintService.update(ticketNumber, request, actor()));
    }

    @PostMapping("/{ticketNumber}/resolve")
    public ResponseEntity<ComplaintView> resolve(@PathVariable String ticketNumber,
                                               @Valid @RequestBody
                                               ResolveRequest request) {
        return ResponseEntity.ok(complaintService.resolve(ticketNumber, request, actor()));
    }

    @PostMapping("/{ticketNumber}/close")
    public ResponseEntity<ComplaintView> close(@PathVariable String ticketNumber) {
        return ResponseEntity.ok(complaintService.close(ticketNumber, actor()));
    }

    @GetMapping("/{ticketNumber}/acknowledgement")
    public ResponseEntity<byte[]> acknowledgement(@PathVariable String ticketNumber) {
        AcknowledgementDownload file =
                complaintService.acknowledgement(currentUserService.current(), ticketNumber, null);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + file.filename() + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(file.bytes());
    }

    private String actor() {
        return currentUserService.current().name();
    }
}
