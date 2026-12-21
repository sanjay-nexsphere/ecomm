package com.smashpoint.notification.entities;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

public enum NotificationStatus { QUEUED, SENT, FAILED }
