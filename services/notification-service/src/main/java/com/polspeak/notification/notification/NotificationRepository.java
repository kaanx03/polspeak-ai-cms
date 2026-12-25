package com.polspeak.notification.notification;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface NotificationRepository extends JpaRepository<Notification, UUID> {

  Page<Notification> findByUserId(UUID userId, Pageable page);

  Optional<Notification> findByIdAndUserId(UUID id, UUID userId);

  long countByUserIdAndReadAtIsNull(UUID userId);

  @Modifying
  @Query(
      """
      update Notification n set n.readAt = :now, n.version = n.version + 1
      where n.userId = :userId and n.readAt is null
      """)
  void markAllRead(UUID userId, Instant now);

  @Modifying
  @Query("delete from Notification n where n.learnerId = :learnerId or n.userId = :userId")
  void deleteOfStudent(UUID learnerId, @Nullable UUID userId);
}
