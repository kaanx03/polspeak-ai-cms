package com.polspeak.notification.message;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface MessageRepository extends JpaRepository<Message, UUID> {

  Page<Message> findByLearnerId(UUID learnerId, Pageable page);

  List<Message> findByLearnerIdAndFilesIsNotNull(UUID learnerId);

  long countByLearnerIdAndSenderAndReadAtIsNull(UUID learnerId, Sender sender);

  @Query(
      """
      select m from Message m, Person p
      where p.learnerId = m.learnerId and p.ownerId = :ownerId
        and m.createdAt =
          (select max(o.createdAt) from Message o where o.learnerId = m.learnerId)
      order by m.createdAt desc
      """)
  List<Message> latestOfTeacher(UUID ownerId);

  @Query(
      """
      select new com.polspeak.notification.message.UnreadOfStudent(m.learnerId, count(m))
      from Message m, Person p
      where p.learnerId = m.learnerId and p.ownerId = :ownerId
        and m.sender = :sender and m.readAt is null
      group by m.learnerId
      """)
  List<UnreadOfStudent> unreadOfTeacher(UUID ownerId, Sender sender);

  @Modifying
  @Query(
      """
      update Message m set m.readAt = :now, m.version = m.version + 1
      where m.learnerId = :learnerId and m.sender = :sender and m.readAt is null
      """)
  void markRead(UUID learnerId, Sender sender, Instant now);

  @Modifying
  @Query("delete from Message m where m.learnerId = :learnerId")
  void deleteConversation(UUID learnerId);
}
