ALTER TABLE trip_preferences
    ADD COLUMN travel_pace VARCHAR(16) NULL AFTER max_budget;

CREATE TABLE trip_conflict_analyses (
    id BIGINT NOT NULL AUTO_INCREMENT,
    trip_id BIGINT NOT NULL,
    request_payload LONGTEXT NOT NULL,
    response_payload LONGTEXT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_trip_conflict_analyses_trip_created (trip_id, created_at),
    CONSTRAINT fk_trip_conflict_analyses_trip
        FOREIGN KEY (trip_id) REFERENCES trips (id)
) ENGINE=InnoDB;
