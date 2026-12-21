package com.smashpoint.notification.repository;

import com.smashpoint.notification.entities.NotificationTemplate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, Long> {

    Optional<NotificationTemplate> findByType(String type);

    Optional<NotificationTemplate> findByTypeAndActiveTrue(String type);

    boolean existsByType(String type);

    List<NotificationTemplate> findAllByOrderByTypeAsc();
}
