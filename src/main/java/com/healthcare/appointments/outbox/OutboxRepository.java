package com.healthcare.appointments.outbox;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxEntry, Long> {

    @Query("SELECT o FROM OutboxEntry o WHERE o.publishedAt IS NULL ORDER BY o.createdAt ASC")
    List<OutboxEntry> findUnpublished(Pageable pageable);
}
