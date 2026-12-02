package ru.mirea.pethotel.backend.dto;

import ru.mirea.pethotel.backend.domain.entity.AuditEvent;

import java.time.Instant;
import java.util.UUID;

public record AuditEventResponse(UUID id, UUID actorId, String actorUsername, String eventType, String entityType,
                                 String entityId, Instant occurredAt, String description, UUID correlationId) {

    public static AuditEventResponse from(AuditEvent event) {
        return new AuditEventResponse(event.getId(), event.getActorId(), event.getActorUsername(),
                event.getEventType(), event.getEntityType(), event.getEntityId(), event.getOccurredAt(),
                event.getDescription(), event.getCorrelationId());
    }
}
