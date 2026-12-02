package ru.mirea.pethotel.backend.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_events")
public class AuditEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "actor_id")
    private UUID actorId;

    @Column(name = "actor_username", length = 20)
    private String actorUsername;

    @Column(name = "event_type", length = 32, nullable = false)
    private String eventType;

    @Column(name = "entity_type", length = 32, nullable = false)
    private String entityType;

    @Column(name = "entity_id", length = 36)
    private String entityId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(nullable = false)
    private String description;

    @Column(name = "correlation_id", nullable = false)
    private UUID correlationId;

    protected AuditEvent() {
    }

    public AuditEvent(UUID actorId, String actorUsername, String eventType, String entityType, String entityId,
                      String description, UUID correlationId) {
        this.actorId = actorId;
        this.actorUsername = actorUsername;
        this.eventType = eventType;
        this.entityType = entityType;
        this.entityId = entityId;
        this.description = description;
        this.correlationId = correlationId;
        this.occurredAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getActorId() { return actorId; }
    public String getActorUsername() { return actorUsername; }
    public String getEventType() { return eventType; }
    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getDescription() { return description; }
    public UUID getCorrelationId() { return correlationId; }
}
