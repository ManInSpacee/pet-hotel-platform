package ru.mirea.pethotel.backend.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.mirea.pethotel.backend.domain.entity.AuditEvent;

import java.util.UUID;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {
    @Query("""
            select event from AuditEvent event
            where (:filterByCorrelation = false or event.correlationId = :correlationId)
              and (lower(event.actorUsername) like :pattern escape '!'
                   or lower(event.eventType) like :pattern escape '!'
                   or lower(event.entityType) like :pattern escape '!'
                   or lower(event.entityId) like :pattern escape '!'
                   or lower(event.description) like :pattern escape '!')
            """)
    Page<AuditEvent> search(String pattern, boolean filterByCorrelation, UUID correlationId, Pageable pageable);
}
