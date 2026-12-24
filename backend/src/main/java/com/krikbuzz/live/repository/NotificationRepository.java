package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop30ByUserIdOrUserIsNullOrderByCreatedAtDesc(Long userId);
    List<Notification> findTop30ByUserIsNullOrderByCreatedAtDesc();
}
