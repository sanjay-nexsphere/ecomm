package com.smashpoint.complaint.entities;

import com.smashpoint.auth.entities.User;
import com.smashpoint.common.BaseEntity;
import com.smashpoint.complaint.beans.*;
import com.smashpoint.complaint.controller.*;
import com.smashpoint.complaint.repository.*;
import com.smashpoint.complaint.service.*;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "complaints", indexes = {
        @Index(name = "idx_complaint_ticket", columnList = "ticketNumber"),
        @Index(name = "idx_complaint_user", columnList = "user_id"),
        @Index(name = "idx_complaint_status", columnList = "status"),
        @Index(name = "idx_complaint_sla", columnList = "slaDueAt")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_complaint_ticket", columnNames = "ticketNumber")
})
@Getter
@Setter
@NoArgsConstructor
public class Complaint extends BaseEntity {

    @Column(nullable = false, length = 40)
    private String ticketNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 120)
    private String customerName;

    @Column(nullable = false, length = 160)
    private String contactEmail;

    @Column(nullable = false, length = 20)
    private String contactPhone;

    @Column(length = 40)
    private String orderNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ComplaintCategory category;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(columnDefinition = "text", nullable = false, length = 6000)
    private String description;

    @ElementCollection
    @CollectionTable(name = "complaint_images", joinColumns = @JoinColumn(name = "complaint_id"))
    @OrderColumn(name = "position")
    @Column(name = "image_url", length = 1000)
    private List<String> images = new ArrayList<>();

    @Column(length = 1000)
    private String preferredResolution;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ComplaintStatus status = ComplaintStatus.OPEN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ComplaintPriority priority = ComplaintPriority.NORMAL;

    @Column(length = 120)
    private String assignedTo;

    private Instant slaDueAt;
    private Instant resolutionDueAt;
    private Instant acknowledgedAt;
    private Instant firstResponseAt;
    private Instant escalatedAt;
    private int escalationLevel;
    private Instant resolvedAt;
    private Instant closedAt;

    @Column(columnDefinition = "text", length = 3000)
    private String resolutionSummary;

    private Integer satisfactionRating;

    @Column(length = 1000)
    private String satisfactionFeedback;

    @OneToMany(mappedBy = "complaint", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ComplaintMessage> messages = new ArrayList<>();

    public void addMessage(ComplaintMessage message) {
        message.setComplaint(this);
        messages.add(message);
    }

    public boolean isOverdue() {
        return slaDueAt != null && slaDueAt.isBefore(Instant.now())
                && status != ComplaintStatus.RESOLVED && status != ComplaintStatus.CLOSED;
    }

    public boolean matchesContact(String raw) {
        if (raw == null || raw.isBlank()) {
            return false;
        }
        String value = raw.trim().toLowerCase(java.util.Locale.ROOT);
        if (value.contains("@")) {
            return contactEmail != null && contactEmail.equalsIgnoreCase(value);
        }
        String digits = value.replaceAll("\\D", "");
        if (digits.length() == 12 && digits.startsWith("91")) {
            digits = digits.substring(2);
        }
        return contactPhone != null && contactPhone.endsWith(digits) && digits.length() >= 10;
    }
}
