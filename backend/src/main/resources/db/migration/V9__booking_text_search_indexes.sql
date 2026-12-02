CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX idx_bookings_code_trigram ON bookings USING gin (lower(code) gin_trgm_ops);
CREATE INDEX idx_bookings_comment_trigram ON bookings USING gin (lower(comment) gin_trgm_ops);
CREATE INDEX idx_pets_name_trigram ON pets USING gin (lower(name) gin_trgm_ops);
