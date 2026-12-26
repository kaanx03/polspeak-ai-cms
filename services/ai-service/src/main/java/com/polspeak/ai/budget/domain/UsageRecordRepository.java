package com.polspeak.ai.budget.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsageRecordRepository extends JpaRepository<UsageRecord, UUID> {

  List<UsageRecord> findByOwnerId(UUID ownerId);
}
