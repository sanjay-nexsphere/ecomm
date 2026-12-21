package com.smashpoint.complaint.service;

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
import com.smashpoint.complaint.entities.Complaint;
import com.smashpoint.complaint.entities.ComplaintCategory;
import com.smashpoint.complaint.entities.ComplaintMessage;
import com.smashpoint.complaint.entities.ComplaintPriority;
import com.smashpoint.complaint.entities.ComplaintStatus;
import com.smashpoint.complaint.repository.*;
import com.smashpoint.complaint.repository.ComplaintRepository;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.invoice.service.InvoiceService;
import com.smashpoint.notification.service.NotificationService;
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

public interface ComplaintService {

    public ComplaintView create(AuthUser authOrNull, CreateComplaintRequest request);

    public List<ComplaintListItem> myComplaints(AuthUser auth);

    public ComplaintView customerView(AuthUser authOrNull, String ticketNumber, String contact);

    public ComplaintView addCustomerMessage(AuthUser authOrNull, String ticketNumber, String contact, AddMessageRequest request);

    public ComplaintView closeByCustomer(AuthUser auth, String ticketNumber);

    public ComplaintView reopen(AuthUser auth, String ticketNumber);

    public ComplaintView rate(AuthUser auth, String ticketNumber, RateRequest request);

    public AcknowledgementDownload acknowledgement(AuthUser authOrNull, String ticketNumber, String contact);

    public PagedResponse<ComplaintListItem> adminSearch(ComplaintStatus status, ComplaintCategory category, ComplaintPriority priority, boolean overdue, String q, int page, int size);

    public ComplaintView adminView(String ticketNumber);

    public ComplaintView acknowledge(String ticketNumber, AddMessageRequest request, String actor);

    public ComplaintView reply(String ticketNumber, AdminReplyRequest request, String actor);

    public ComplaintView assign(String ticketNumber, AssignRequest request, String actor);

    public ComplaintView update(String ticketNumber, AdminUpdateRequest request, String actor);

    public ComplaintView resolve(String ticketNumber, ResolveRequest request, String actor);

    public ComplaintView close(String ticketNumber, String actor);

    public ComplaintStats stats();

    public void scanSla();
}
