CREATE TABLE booking_notes (
    id UUID PRIMARY KEY,
    booking_id UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
    author_id UUID NOT NULL REFERENCES user_accounts(id),
    body VARCHAR(2000) NOT NULL,
    pinned BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_booking_notes_history ON booking_notes(booking_id, pinned DESC, created_at DESC);

CREATE TABLE audit_events (
    id UUID PRIMARY KEY,
    actor_id UUID,
    actor_username VARCHAR(20),
    event_type VARCHAR(32) NOT NULL,
    entity_type VARCHAR(32) NOT NULL,
    entity_id VARCHAR(36),
    occurred_at TIMESTAMPTZ NOT NULL,
    description VARCHAR(255) NOT NULL,
    correlation_id UUID NOT NULL
);

CREATE INDEX idx_audit_events_time ON audit_events(occurred_at DESC, id);
CREATE INDEX idx_audit_events_correlation ON audit_events(correlation_id);
CREATE INDEX idx_bookings_archived_start ON bookings(archived, start_date);
CREATE INDEX idx_bookings_enclosure_dates ON bookings(enclosure_id, start_date, end_date);
CREATE INDEX idx_bookings_status ON bookings(status);
CREATE INDEX idx_booking_tags_name ON booking_tags(tag_name);
