package com.smashpoint.notification.repository;

import com.smashpoint.notification.entities.*;
import com.smashpoint.notification.entities.NotificationLog;
import com.smashpoint.notification.service.*;
import com.smashpoint.notification.service.impl.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {
}
