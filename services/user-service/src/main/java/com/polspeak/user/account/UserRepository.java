package com.polspeak.user.account;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, UUID> {

  Optional<User> findByEmail(String email);

  Optional<User> findByLearnerId(UUID learnerId);

  boolean existsByEmail(String email);

  boolean existsByRole(UserRole role);

  @Query(
      """
      select u from User u
      where (:role is null or u.role = :role) and (:status is null or u.status = :status)
      """)
  Page<User> search(@Nullable UserRole role, @Nullable UserStatus status, Pageable page);

  /** Locked, so that two administrators cannot remove each other at the same moment. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select u from User u where u.role = 'ADMIN' and u.status = 'ACTIVE'")
  List<User> lockActiveAdmins();
}
