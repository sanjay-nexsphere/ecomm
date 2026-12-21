package com.smashpoint.complaint.entities;

import com.smashpoint.common.BaseEntity;
import com.smashpoint.complaint.beans.*;
import com.smashpoint.complaint.controller.*;
import com.smashpoint.complaint.repository.*;
import com.smashpoint.complaint.service.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "complaint_messages", indexes = @Index(name = "idx_complaint_message_case",
        columnList = "complaint_id"))
@Getter
@Setter
@NoArgsConstructor
public class ComplaintMessage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "complaint_id", nullable = false)
    private Complaint complaint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AuthorType authorType;

    @Column(nullable = false, length = 120)
    private String authorName;

    @Column(columnDefinition = "text", nullable = false, length = 4000)
    private String message;

    @Column(nullable = false)
    private boolean internal;

}
