package com.smashpoint.complaint.service.impl;

import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.ContactUtils;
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
import com.smashpoint.complaint.beans.CreateComplaintRequest;
import com.smashpoint.complaint.beans.MessageView;
import com.smashpoint.complaint.beans.RateRequest;
import com.smashpoint.complaint.beans.ResolveRequest;
import com.smashpoint.complaint.controller.*;
import com.smashpoint.complaint.entities.*;
import com.smashpoint.complaint.entities.AuthorType;
import com.smashpoint.complaint.entities.Complaint;
import com.smashpoint.complaint.entities.ComplaintCategory;
import com.smashpoint.complaint.entities.ComplaintMessage;
import com.smashpoint.complaint.entities.ComplaintPriority;
import com.smashpoint.complaint.entities.ComplaintStatus;
import com.smashpoint.complaint.repository.*;
import com.smashpoint.complaint.repository.ComplaintRepository;
import com.smashpoint.complaint.service.*;
import com.smashpoint.complaint.service.ComplaintService;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.invoice.service.InvoiceService;
import com.smashpoint.notification.entities.NotificationTypes;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.notification.service.NotificationVariables;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.security.AuthUser;
import java.time.format.DateTimeFormatter;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ComplaintServiceImpl implements ComplaintService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyMMdd");
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter
            .ofPattern("d MMM yyyy, h:mm a").withZone(ZoneId.of("Asia/Kolkata"));
    private static final List<ComplaintStatus> OPEN_STATUSES = List.of(ComplaintStatus.OPEN,
            ComplaintStatus.ACKNOWLEDGED, ComplaintStatus.IN_PROGRESS, ComplaintStatus.ESCALATED);

    private final ComplaintRepository complaintRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final ContentService contentService;
    private final InvoiceService invoiceService;
    private final NotificationService notificationService;

    // ------------------------------------------------------------------ customer

    @Transactional
    public ComplaintView create(AuthUser authOrNull, CreateComplaintRequest request) {
        User user = activeUser(authOrNull);
        String email = requiredEmail(request.email(), user == null ? null : user.getEmail());
        String phone = requiredPhone(request.phone(), user == null ? null : user.getPhone());
        String name = request.name() == null || request.name().isBlank()
                ? (user == null ? "SmashPoint customer" : user.getName()) : request.name().trim();
        Order order = resolveOrder(request.orderNumber(), user, email, phone);

        Complaint complaint = new Complaint();
        complaint.setTicketNumber(nextTicketNumber());
        complaint.setUser(user);
        complaint.setCustomerName(name);
        complaint.setContactEmail(email);
        complaint.setContactPhone(phone);
        complaint.setOrderNumber(order == null ? null : order.getOrderNumber());
        complaint.setCategory(request.category());
        complaint.setSubject(request.subject().trim());
        complaint.setDescription(request.description().trim());
        complaint.setImages(request.images() == null ? new ArrayList<>() : request.images().stream()
                .filter(s -> s != null && !s.isBlank()).limit(8)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new)));
        complaint.setPreferredResolution(blankToNull(request.preferredResolution()));
        complaint.setStatus(ComplaintStatus.OPEN);
        complaint.setPriority(ComplaintPriority.NORMAL);
        Instant now = Instant.now();
        complaint.setSlaDueAt(now.plus(48, ChronoUnit.HOURS));
        complaint.setResolutionDueAt(now.plus(30, ChronoUnit.DAYS));
        complaint.addMessage(message(AuthorType.SYSTEM, "SmashPoint",
                "Complaint " + complaint.getTicketNumber() + " received. Our grievance team will "
                        + "acknowledge it by " + DISPLAY.format(complaint.getSlaDueAt())
                        + " and work to resolve it within 30 days.", false));
        complaintRepository.save(complaint);
        notifyCustomer(complaint, NotificationTypes.COMPLAINT_RECEIVED,
                NotificationVariables.of("customerName", name,
                        "ticketNumber", complaint.getTicketNumber(),
                        "complaintSubject", complaint.getSubject(),
                        "slaDue", DISPLAY.format(complaint.getSlaDueAt())));
        notifyTeam(complaint, NotificationTypes.COMPLAINT_TEAM_NEW,
                NotificationVariables.of("ticketNumber", complaint.getTicketNumber(),
                        "complaintCategory", complaint.getCategory().name(),
                        "priority", complaint.getPriority().name(),
                        "complaintSubject", complaint.getSubject(),
                        "customerName", name,
                        "customerEmail", email,
                        "customerPhone", phone,
                        "orderNumber", complaint.getOrderNumber(),
                        "slaDue", DISPLAY.format(complaint.getSlaDueAt())));
        return view(complaint, false);
    }

    @Transactional(readOnly = true)
    public List<ComplaintListItem> myComplaints(AuthUser auth) {
        Long userId = requireCustomer(auth);
        return complaintRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::listItem).toList();
    }

    @Transactional(readOnly = true)
    public ComplaintView customerView(AuthUser authOrNull, String ticketNumber,
                                                    String contact) {
        Complaint complaint = requireAccessible(authOrNull, ticketNumber, contact);
        return view(complaint, false);
    }

    @Transactional
    public ComplaintView addCustomerMessage(AuthUser authOrNull, String ticketNumber,
                                                          String contact,
                                                          AddMessageRequest request) {
        Complaint complaint = requireAccessible(authOrNull, ticketNumber, contact);
        if (complaint.getStatus() == ComplaintStatus.CLOSED) {
            throw ApiException.conflict("COMPLAINT_CLOSED",
                    "This complaint is closed. Reopen it or contact support for more help.");
        }
        complaint.addMessage(message(AuthorType.CUSTOMER, complaint.getCustomerName(),
                request.message().trim(), false));
        if (complaint.getStatus() == ComplaintStatus.RESOLVED) {
            complaint.setStatus(ComplaintStatus.IN_PROGRESS);
            complaint.setResolvedAt(null);
        }
        complaintRepository.save(complaint);
        notifyTeam(complaint, NotificationTypes.COMPLAINT_TEAM_CUSTOMER_REPLY,
                NotificationVariables.of("ticketNumber", ticketNumber,
                        "customerName", complaint.getCustomerName(),
                        "customerMessage", request.message().trim()));
        return view(complaint, false);
    }

    @Transactional
    public ComplaintView closeByCustomer(AuthUser auth, String ticketNumber) {
        Complaint complaint = requireOwned(auth, ticketNumber);
        if (complaint.getStatus() != ComplaintStatus.RESOLVED) {
            throw ApiException.conflict("COMPLAINT_NOT_RESOLVED",
                    "You can close the complaint after our team resolves it.");
        }
        complaint.setStatus(ComplaintStatus.CLOSED);
        complaint.setClosedAt(Instant.now());
        complaint.addMessage(message(AuthorType.SYSTEM, complaint.getCustomerName(),
                "Complaint closed by the customer.", false));
        complaintRepository.save(complaint);
        return view(complaint, false);
    }

    @Transactional
    public ComplaintView reopen(AuthUser auth, String ticketNumber) {
        Complaint complaint = requireOwned(auth, ticketNumber);
        if (complaint.getStatus() != ComplaintStatus.RESOLVED
                && complaint.getStatus() != ComplaintStatus.CLOSED) {
            throw ApiException.conflict("COMPLAINT_STILL_OPEN", "This complaint is already open.");
        }
        complaint.setStatus(ComplaintStatus.IN_PROGRESS);
        complaint.setResolvedAt(null);
        complaint.setClosedAt(null);
        complaint.addMessage(message(AuthorType.SYSTEM, complaint.getCustomerName(),
                "Complaint reopened by the customer.", false));
        complaintRepository.save(complaint);
        notifyTeam(complaint, NotificationTypes.COMPLAINT_TEAM_REOPENED,
                NotificationVariables.of("ticketNumber", ticketNumber,
                        "customerName", complaint.getCustomerName()));
        return view(complaint, false);
    }

    @Transactional
    public ComplaintView rate(AuthUser auth, String ticketNumber,
                                            RateRequest request) {
        Complaint complaint = requireOwned(auth, ticketNumber);
        if (complaint.getStatus() != ComplaintStatus.RESOLVED
                && complaint.getStatus() != ComplaintStatus.CLOSED) {
            throw ApiException.conflict("COMPLAINT_NOT_RESOLVED",
                    "You can rate the resolution after the complaint is resolved.");
        }
        complaint.setSatisfactionRating(request.rating());
        complaint.setSatisfactionFeedback(blankToNull(request.feedback()));
        complaintRepository.save(complaint);
        return view(complaint, false);
    }

    @Transactional(readOnly = true)
    public AcknowledgementDownload acknowledgement(AuthUser authOrNull, String ticketNumber,
                                                                 String contact) {
        Complaint complaint = requireAccessible(authOrNull, ticketNumber, contact);
        byte[] bytes = invoiceService.complaintAcknowledgement(complaint.getTicketNumber(),
                complaint.getCustomerName(), complaint.getContactEmail() + " · "
                        + complaint.getContactPhone(), complaint.getOrderNumber(),
                complaint.getCategory().name(), complaint.getSubject(), complaint.getDescription(),
                DISPLAY.format(complaint.getSlaDueAt()));
        return new AcknowledgementDownload(
                "SmashPoint-Complaint-" + complaint.getTicketNumber() + ".pdf", bytes);
    }

    // ------------------------------------------------------------------ admin

    @Transactional(readOnly = true)
    public PagedResponse<ComplaintListItem> adminSearch(ComplaintStatus status,
                                                                      ComplaintCategory category,
                                                                      ComplaintPriority priority,
                                                                      boolean overdue, String q,
                                                                      int page, int size) {
        return PagedResponse.of(complaintRepository.adminSearch(status, category, priority, overdue,
                        Instant.now(), blankToNull(q),
                        PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100))),
                this::listItem);
    }

    @Transactional(readOnly = true)
    public ComplaintView adminView(String ticketNumber) {
        return view(requireComplaint(ticketNumber), true);
    }

    @Transactional
    public ComplaintView acknowledge(String ticketNumber,
                                                   AddMessageRequest request,
                                                   String actor) {
        Complaint complaint = requireComplaint(ticketNumber);
        if (complaint.getStatus() != ComplaintStatus.OPEN) {
            throw ApiException.conflict("INVALID_COMPLAINT_STATE", "This complaint is already acknowledged.");
        }
        Instant now = Instant.now();
        complaint.setStatus(ComplaintStatus.ACKNOWLEDGED);
        complaint.setAcknowledgedAt(now);
        complaint.setFirstResponseAt(now);
        String note = request == null || request.message() == null || request.message().isBlank()
                ? "Complaint acknowledged. Our team is reviewing the details and will update you shortly."
                : request.message().trim();
        complaint.addMessage(message(AuthorType.STAFF, actor, note, false));
        complaintRepository.save(complaint);
        notifyCustomer(complaint, NotificationTypes.COMPLAINT_ACKNOWLEDGED,
                NotificationVariables.of("customerName", complaint.getCustomerName(),
                        "ticketNumber", ticketNumber,
                        "note", note));
        return view(complaint, true);
    }

    @Transactional
    public ComplaintView reply(String ticketNumber,
                                             AdminReplyRequest request, String actor) {
        Complaint complaint = requireComplaint(ticketNumber);
        if (complaint.getStatus() == ComplaintStatus.CLOSED) {
            throw ApiException.conflict("COMPLAINT_CLOSED", "Reopen the complaint before replying.");
        }
        Instant now = Instant.now();
        if (complaint.getFirstResponseAt() == null) {
            complaint.setFirstResponseAt(now);
        }
        if (complaint.getAcknowledgedAt() == null) {
            complaint.setAcknowledgedAt(now);
        }
        if (complaint.getStatus() == ComplaintStatus.OPEN
                || complaint.getStatus() == ComplaintStatus.ACKNOWLEDGED) {
            complaint.setStatus(ComplaintStatus.IN_PROGRESS);
        }
        complaint.addMessage(message(AuthorType.STAFF, actor,
                request.message().trim(), request.internal()));
        complaintRepository.save(complaint);
        if (!request.internal()) {
            notifyCustomer(complaint, NotificationTypes.COMPLAINT_UPDATE,
                    NotificationVariables.of("customerName", complaint.getCustomerName(),
                            "ticketNumber", ticketNumber,
                            "updateMessage", request.message().trim()));
        }
        return view(complaint, true);
    }

    @Transactional
    public ComplaintView assign(String ticketNumber,
                                              AssignRequest request, String actor) {
        Complaint complaint = requireComplaint(ticketNumber);
        complaint.setAssignedTo(request.assignedTo().trim());
        if (complaint.getStatus() == ComplaintStatus.OPEN) {
            complaint.setStatus(ComplaintStatus.ACKNOWLEDGED);
            complaint.setAcknowledgedAt(Instant.now());
        } else if (complaint.getStatus() == ComplaintStatus.ACKNOWLEDGED) {
            complaint.setStatus(ComplaintStatus.IN_PROGRESS);
        }
        complaint.addMessage(message(AuthorType.SYSTEM, actor,
                "Assigned to " + complaint.getAssignedTo() + "."
                        + (request.note() == null || request.note().isBlank() ? "" : " " + request.note()),
                true));
        complaintRepository.save(complaint);
        return view(complaint, true);
    }

    @Transactional
    public ComplaintView update(String ticketNumber,
                                              AdminUpdateRequest request, String actor) {
        Complaint complaint = requireComplaint(ticketNumber);
        Instant now = Instant.now();
        if (request.priority() != null) {
            complaint.setPriority(request.priority());
        }
        if (request.assignedTo() != null && !request.assignedTo().isBlank()) {
            complaint.setAssignedTo(request.assignedTo().trim());
        }
        if (request.status() != null && request.status() != complaint.getStatus()) {
            ComplaintStatus target = request.status();
            if (target == ComplaintStatus.RESOLVED) {
                if (request.note() == null || request.note().isBlank()) {
                    throw ApiException.badRequest("Add a resolution summary before resolving.");
                }
                complaint.setResolutionSummary(request.note().trim());
                complaint.setResolvedAt(now);
                complaint.setFirstResponseAt(complaint.getFirstResponseAt() == null ? now
                        : complaint.getFirstResponseAt());
            } else if (target == ComplaintStatus.CLOSED) {
                complaint.setClosedAt(now);
            } else if (target == ComplaintStatus.ESCALATED) {
                complaint.setEscalatedAt(now);
                complaint.setEscalationLevel(Math.max(1, complaint.getEscalationLevel() + 1));
            } else if (target == ComplaintStatus.OPEN || target == ComplaintStatus.ACKNOWLEDGED
                    || target == ComplaintStatus.IN_PROGRESS) {
                complaint.setResolvedAt(null);
                complaint.setClosedAt(null);
                if (target == ComplaintStatus.ACKNOWLEDGED && complaint.getAcknowledgedAt() == null) {
                    complaint.setAcknowledgedAt(now);
                }
            }
            complaint.setStatus(target);
            complaint.addMessage(message(AuthorType.SYSTEM, actor,
                    "Status changed to " + target.name() + "."
                            + (request.note() == null || request.note().isBlank() ? ""
                            : " " + request.note()), true));
        } else if (request.note() != null && !request.note().isBlank()) {
            complaint.addMessage(message(AuthorType.STAFF, actor,
                    request.note().trim(), true));
        }
        complaintRepository.save(complaint);
        if (request.status() == ComplaintStatus.CLOSED) {
            notifyCustomer(complaint, NotificationTypes.COMPLAINT_CLOSED,
                    NotificationVariables.of("customerName", complaint.getCustomerName(),
                            "ticketNumber", ticketNumber));
        }
        return view(complaint, true);
    }

    @Transactional
    public ComplaintView resolve(String ticketNumber,
                                               ResolveRequest request, String actor) {
        Complaint complaint = requireComplaint(ticketNumber);
        if (complaint.getStatus() == ComplaintStatus.CLOSED) {
            throw ApiException.conflict("COMPLAINT_CLOSED", "Reopen the complaint before resolving it.");
        }
        Instant now = Instant.now();
        complaint.setStatus(ComplaintStatus.RESOLVED);
        complaint.setResolvedAt(now);
        complaint.setResolutionSummary(request.resolution().trim());
        complaint.setFirstResponseAt(complaint.getFirstResponseAt() == null ? now
                : complaint.getFirstResponseAt());
        complaint.addMessage(message(AuthorType.STAFF, actor,
                request.resolution().trim(), false));
        if (request.note() != null && !request.note().isBlank()) {
            complaint.addMessage(message(AuthorType.STAFF, actor,
                    request.note().trim(), true));
        }
        complaintRepository.save(complaint);
        notifyCustomer(complaint, NotificationTypes.COMPLAINT_RESOLVED,
                NotificationVariables.of("customerName", complaint.getCustomerName(),
                        "ticketNumber", ticketNumber,
                        "resolution", request.resolution().trim()));
        return view(complaint, true);
    }

    @Transactional
    public ComplaintView close(String ticketNumber, String actor) {
        Complaint complaint = requireComplaint(ticketNumber);
        complaint.setStatus(ComplaintStatus.CLOSED);
        complaint.setClosedAt(Instant.now());
        complaint.addMessage(message(AuthorType.SYSTEM, actor,
                "Complaint closed by " + actor + ".", false));
        complaintRepository.save(complaint);
        return view(complaint, true);
    }

    @Transactional(readOnly = true)
    public ComplaintStats stats() {
        long open = complaintRepository.countByStatusIn(OPEN_STATUSES);
        long overdue = complaintRepository.countByStatusInAndSlaDueAtBefore(OPEN_STATUSES, Instant.now());
        long escalated = complaintRepository.countByStatusIn(List.of(ComplaintStatus.ESCALATED));
        Instant monthStart = ZonedDateTime.now(ZoneId.of("Asia/Kolkata")).withDayOfMonth(1)
                .truncatedTo(ChronoUnit.DAYS).toInstant();
        long resolvedThisMonth = complaintRepository.countByResolvedAtAfter(monthStart);
        Double avgSeconds = complaintRepository.averageResolutionSeconds();
        double averageHours = avgSeconds == null ? 0
                : Math.round(avgSeconds / 36.0) / 100.0;
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (Object[] row : complaintRepository.countByStatus()) {
            byStatus.put(((ComplaintStatus) row[0]).name(), ((Number) row[1]).longValue());
        }
        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (Object[] row : complaintRepository.countByCategory()) {
            byCategory.put(((ComplaintCategory) row[0]).name(), ((Number) row[1]).longValue());
        }
        return new ComplaintStats(open, overdue, escalated, resolvedThisMonth,
                complaintRepository.count(), averageHours, byStatus, byCategory);
    }

    // ------------------------------------------------------------------ SLA scheduler

    @Scheduled(fixedDelayString = "${app.complaints.sla-scan-ms:3600000}",
            initialDelayString = "${app.complaints.sla-initial-delay-ms:90000}")
    @Transactional
    public void scanSla() {
        Instant now = Instant.now();
        for (Complaint complaint : complaintRepository.findAcknowledgementBreaches(now)) {
            complaint.setStatus(ComplaintStatus.ESCALATED);
            complaint.setEscalatedAt(now);
            complaint.setEscalationLevel(Math.max(1, complaint.getEscalationLevel()));
            complaint.addMessage(message(AuthorType.SYSTEM, "SmashPoint",
                    "SLA breach: this complaint was not acknowledged within 48 hours and has been "
                            + "escalated to the Grievance Officer.", true));
            complaintRepository.save(complaint);
            notifyEscalation(complaint, "Complaint " + complaint.getTicketNumber()
                    + " breached its acknowledgement SLA.");
        }
        for (Complaint complaint : complaintRepository.findResolutionBreaches(now)) {
            complaint.setStatus(ComplaintStatus.ESCALATED);
            complaint.setEscalatedAt(complaint.getEscalatedAt() == null ? now : complaint.getEscalatedAt());
            complaint.setEscalationLevel(2);
            complaint.addMessage(message(AuthorType.SYSTEM, "SmashPoint",
                    "Resolution is past the 30-day promise and has been escalated to level 2.",
                    true));
            complaintRepository.save(complaint);
            notifyEscalation(complaint, "Complaint " + complaint.getTicketNumber()
                    + " is past its 30-day resolution target.");
        }
    }

    // ------------------------------------------------------------------ helpers

    private Complaint requireComplaint(String ticketNumber) {
        return complaintRepository.findByTicketNumber(ticketNumber)
                .orElseThrow(() -> ApiException.notFound("Complaint not found."));
    }

    private Complaint requireOwned(AuthUser auth, String ticketNumber) {
        Long userId = requireCustomer(auth);
        Complaint complaint = requireComplaint(ticketNumber);
        if (complaint.getUser() == null || !complaint.getUser().getId().equals(userId)) {
            throw ApiException.notFound("Complaint not found.");
        }
        return complaint;
    }

    private Complaint requireAccessible(AuthUser authOrNull, String ticketNumber, String contact) {
        Complaint complaint = requireComplaint(ticketNumber);
        if (authOrNull != null && !authOrNull.isGuest()) {
            if (authOrNull.isStaff()) {
                return complaint;
            }
            if (authOrNull.id() != null && complaint.getUser() != null
                    && complaint.getUser().getId().equals(authOrNull.id())) {
                return complaint;
            }
        }
        if (complaint.matchesContact(contact)) {
            return complaint;
        }
        throw ApiException.notFound("Complaint not found.");
    }

    private User activeUser(AuthUser authOrNull) {
        if (authOrNull == null || authOrNull.isGuest() || authOrNull.id() == null) {
            return null;
        }
        return userRepository.findActiveById(authOrNull.id()).orElse(null);
    }

    private Long requireCustomer(AuthUser auth) {
        if (auth == null || auth.id() == null || auth.isGuest()) {
            throw ApiException.unauthorized("Please sign in to manage your complaints.");
        }
        return auth.id();
    }

    private Order resolveOrder(String orderNumber, User user, String email, String phone) {
        if (orderNumber == null || orderNumber.isBlank()) {
            return null;
        }
        Order order = orderRepository.findByOrderNumber(orderNumber.trim())
                .orElseThrow(() -> ApiException.badRequest(
                        "We could not find that order number. Check it and try again."));
        boolean owned = user != null && order.getUser() != null
                && order.getUser().getId().equals(user.getId());
        boolean contactMatches = (order.getContactEmail() != null
                && order.getContactEmail().equalsIgnoreCase(email))
                || (order.getContactPhone() != null && phoneMatches(order.getContactPhone(), phone));
        if (!owned && !contactMatches) {
            throw ApiException.badRequest(
                    "That order is not linked to this email or mobile number.");
        }
        return order;
    }

    private String requiredEmail(String provided, String fallback) {
        String value = provided == null || provided.isBlank() ? fallback : provided;
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("Enter the email address we should reply to.");
        }
        String normalized = ContactUtils.normalize(value);
        if (!ContactUtils.isEmail(normalized)) {
            throw ApiException.badRequest("Enter a valid email address.");
        }
        return normalized;
    }

    private String requiredPhone(String provided, String fallback) {
        String value = provided == null || provided.isBlank() ? fallback : provided;
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("Enter the mobile number we should contact.");
        }
        String normalized = ContactUtils.normalize(value);
        if (ContactUtils.isEmail(normalized)) {
            throw ApiException.badRequest("Enter a valid 10-digit Indian mobile number.");
        }
        return normalized;
    }

    private boolean phoneMatches(String orderPhone, String complaintPhone) {
        String digits = orderPhone.replaceAll("\\D", "");
        if (digits.length() == 12 && digits.startsWith("91")) {
            digits = digits.substring(2);
        }
        return digits.endsWith(complaintPhone) || complaintPhone.endsWith(digits);
    }

    private ComplaintMessage message(AuthorType type, String author, String text,
                                     boolean internal) {
        ComplaintMessage message = new ComplaintMessage();
        message.setAuthorType(type);
        message.setAuthorName(author);
        message.setMessage(text);
        message.setInternal(internal);
        return message;
    }

    private String nextTicketNumber() {
        String date = ZonedDateTime.now(ZoneId.of("Asia/Kolkata")).format(DATE);
        for (int i = 0; i < 10; i++) {
            String number = "CMP-" + date + "-"
                    + String.format("%05d", ThreadLocalRandom.current().nextInt(100_000));
            if (complaintRepository.findByTicketNumber(number).isEmpty()) {
                return number;
            }
        }
        return "CMP-" + date + "-" + System.nanoTime() % 100_000;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ComplaintListItem listItem(Complaint complaint) {
        return new ComplaintListItem(complaint.getId(), complaint.getTicketNumber(),
                complaint.getCustomerName(), complaint.getContactEmail(), complaint.getContactPhone(),
                complaint.getOrderNumber(), complaint.getCategory().name(), complaint.getSubject(),
                complaint.getStatus().name(), complaint.getPriority().name(), complaint.getAssignedTo(),
                complaint.getSlaDueAt(), complaint.isOverdue(), complaint.getCreatedAt(),
                complaint.getResolvedAt());
    }

    private ComplaintView view(Complaint complaint, boolean includeInternal) {
        List<MessageView> messages = complaint.getMessages().stream()
                .filter(m -> includeInternal || !m.isInternal())
                .map(m -> new MessageView(m.getId(), m.getAuthorType().name(),
                        m.getAuthorName(), m.getMessage(), m.isInternal(), m.getCreatedAt()))
                .toList();
        return new ComplaintView(complaint.getId(), complaint.getTicketNumber(),
                complaint.getUser() == null ? null : complaint.getUser().getId(),
                complaint.getCustomerName(), complaint.getContactEmail(), complaint.getContactPhone(),
                complaint.getOrderNumber(), complaint.getCategory().name(), complaint.getSubject(),
                complaint.getDescription(), List.copyOf(complaint.getImages()),
                complaint.getPreferredResolution(), complaint.getStatus().name(),
                complaint.getPriority().name(), complaint.getAssignedTo(), complaint.getSlaDueAt(),
                complaint.getResolutionDueAt(), complaint.isOverdue(), complaint.getAcknowledgedAt(),
                complaint.getFirstResponseAt(), complaint.getEscalatedAt(),
                complaint.getEscalationLevel(), complaint.getResolvedAt(), complaint.getClosedAt(),
                complaint.getResolutionSummary(), complaint.getSatisfactionRating(),
                complaint.getSatisfactionFeedback(), messages, complaint.getCreatedAt(),
                complaint.getUpdatedAt());
    }

    private void notifyCustomer(Complaint complaint, String type, Map<String, Object> variables) {
        try {
            notificationService.sendEmail(type, complaint.getContactEmail(), variables,
                    "COMPLAINT", complaint.getTicketNumber());
            String sms = switch (type) {
                case NotificationTypes.COMPLAINT_ACKNOWLEDGED -> "Complaint "
                        + complaint.getTicketNumber() + " has been acknowledged.";
                case NotificationTypes.COMPLAINT_RESOLVED -> "Complaint "
                        + complaint.getTicketNumber() + " has been resolved. View details in your account.";
                case NotificationTypes.COMPLAINT_CLOSED -> "Complaint "
                        + complaint.getTicketNumber() + " has been closed.";
                case NotificationTypes.COMPLAINT_UPDATE -> "There is a new update on complaint "
                        + complaint.getTicketNumber() + ". View it in your account.";
                default -> "We received complaint " + complaint.getTicketNumber()
                        + ". Our team will respond within 48 hours.";
            };
            notificationService.sms(complaint.getContactPhone(), "SmashPoint: " + sms,
                    "COMPLAINT", complaint.getTicketNumber());
        } catch (Exception ex) {
            log.warn("Could not notify complainant: {}", ex.getMessage());
        }
    }

    private void notifyTeam(Complaint complaint, String type, Map<String, Object> variables) {
        try {
            StoreSettings settings = contentService.settings();
            notificationService.sendEmail(type, settings.getSupportEmail(), variables,
                    "COMPLAINT", complaint.getTicketNumber());
            String officer = settings.getGrievanceOfficerEmail();
            if (officer != null && !officer.isBlank()
                    && !officer.equalsIgnoreCase(settings.getSupportEmail())) {
                notificationService.sendEmail(type, officer, variables,
                        "COMPLAINT", complaint.getTicketNumber());
            }
        } catch (Exception ex) {
            log.warn("Could not notify complaint team: {}", ex.getMessage());
        }
    }

    private void notifyEscalation(Complaint complaint, String escalationReason) {
        try {
            StoreSettings settings = contentService.settings();
            String officer = settings.getGrievanceOfficerEmail();
            String recipient = officer == null || officer.isBlank()
                    ? settings.getSupportEmail() : officer;
            notificationService.sendEmail(NotificationTypes.COMPLAINT_ESCALATION, recipient,
                    NotificationVariables.of("ticketNumber", complaint.getTicketNumber(),
                            "customerName", complaint.getCustomerName(),
                            "priority", complaint.getPriority().name(),
                            "escalationReason", escalationReason),
                    "COMPLAINT", complaint.getTicketNumber());
        } catch (Exception ex) {
            log.warn("Could not notify grievance officer: {}", ex.getMessage());
        }
    }
}
