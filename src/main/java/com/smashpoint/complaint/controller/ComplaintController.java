package com.smashpoint.complaint.controller;

import com.smashpoint.complaint.beans.*;
import com.smashpoint.complaint.beans.AcknowledgementDownload;
import com.smashpoint.complaint.beans.AddMessageRequest;
import com.smashpoint.complaint.beans.ComplaintListItem;
import com.smashpoint.complaint.beans.ComplaintView;
import com.smashpoint.complaint.beans.CreateComplaintRequest;
import com.smashpoint.complaint.beans.RateRequest;
import com.smashpoint.complaint.entities.*;
import com.smashpoint.complaint.repository.*;
import com.smashpoint.complaint.service.*;
import com.smashpoint.complaint.service.ComplaintService;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/complaints")
@RequiredArgsConstructor
public class ComplaintController {

    private final ComplaintService complaintService;
    private final CurrentUserService currentUserService;

    @PostMapping
    public ResponseEntity<ComplaintView> create(
            @Valid @RequestBody CreateComplaintRequest request) {
        return ResponseEntity.ok(complaintService.create(currentUserService.currentOrNull(), request));
    }

    @GetMapping
    public ResponseEntity<List<ComplaintListItem>> mine() {
        return ResponseEntity.ok(complaintService.myComplaints(currentUserService.requireCustomer()));
    }

    @GetMapping("/{ticketNumber}")
    public ResponseEntity<ComplaintView> detail(@PathVariable String ticketNumber,
                                              @RequestParam(required = false) String contact) {
        return ResponseEntity.ok(complaintService.customerView(currentUserService.currentOrNull(), ticketNumber, contact));
    }

    @PostMapping("/{ticketNumber}/messages")
    public ResponseEntity<ComplaintView> message(@PathVariable String ticketNumber,
                                               @RequestParam(required = false) String contact,
                                               @Valid @RequestBody
                                               AddMessageRequest request) {
        return ResponseEntity.ok(complaintService.addCustomerMessage(currentUserService.currentOrNull(), ticketNumber,
                contact, request));
    }

    @PostMapping("/{ticketNumber}/close")
    public ResponseEntity<ComplaintView> close(@PathVariable String ticketNumber) {
        return ResponseEntity.ok(complaintService.closeByCustomer(currentUserService.requireCustomer(), ticketNumber));
    }

    @PostMapping("/{ticketNumber}/reopen")
    public ResponseEntity<ComplaintView> reopen(@PathVariable String ticketNumber) {
        return ResponseEntity.ok(complaintService.reopen(currentUserService.requireCustomer(), ticketNumber));
    }

    @PostMapping("/{ticketNumber}/rate")
    public ResponseEntity<ComplaintView> rate(@PathVariable String ticketNumber,
                                            @Valid @RequestBody RateRequest request) {
        return ResponseEntity.ok(complaintService.rate(currentUserService.requireCustomer(), ticketNumber, request));
    }

    @GetMapping("/{ticketNumber}/acknowledgement")
    public ResponseEntity<byte[]> acknowledgement(@PathVariable String ticketNumber,
                                                  @RequestParam(required = false) String contact) {
        AcknowledgementDownload file = complaintService.acknowledgement(
                currentUserService.currentOrNull(), ticketNumber, contact);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + file.filename() + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(file.bytes());
    }
}
