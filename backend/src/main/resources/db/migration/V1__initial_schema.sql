CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL,
    password VARCHAR(255) NOT NULL,
    profile_image_url VARCHAR(500),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB;

CREATE TABLE trips (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    start_date DATE,
    end_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNING',
    invitation_code VARCHAR(10) NOT NULL,
    created_by BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_trips_invitation_code UNIQUE (invitation_code),
    KEY idx_trips_created_by (created_by),
    CONSTRAINT fk_trips_created_by FOREIGN KEY (created_by) REFERENCES users (id)
) ENGINE=InnoDB;

CREATE TABLE trip_members (
    id BIGINT NOT NULL AUTO_INCREMENT,
    trip_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(10) NOT NULL DEFAULT 'MEMBER',
    joined_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_trip_members_trip_user UNIQUE (trip_id, user_id),
    KEY idx_trip_members_user_trip (user_id, trip_id),
    CONSTRAINT fk_trip_members_trip FOREIGN KEY (trip_id) REFERENCES trips (id),
    CONSTRAINT fk_trip_members_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB;

CREATE TABLE trip_preferences (
    id BIGINT NOT NULL AUTO_INCREMENT,
    trip_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    min_budget DECIMAL(12, 2),
    max_budget DECIMAL(12, 2),
    food_preferences VARCHAR(500),
    accommodation_preferences VARCHAR(500),
    transportation_preferences VARCHAR(500),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_trip_preferences_trip_user UNIQUE (trip_id, user_id),
    KEY idx_trip_preferences_user_trip (user_id, trip_id),
    CONSTRAINT fk_trip_preferences_trip FOREIGN KEY (trip_id) REFERENCES trips (id),
    CONSTRAINT fk_trip_preferences_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB;

CREATE TABLE preference_date_ranges (
    id BIGINT NOT NULL AUTO_INCREMENT,
    preference_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    PRIMARY KEY (id),
    KEY idx_preference_date_ranges_preference (preference_id),
    CONSTRAINT fk_preference_date_ranges_preference FOREIGN KEY (preference_id) REFERENCES trip_preferences (id)
) ENGINE=InnoDB;

CREATE TABLE preference_destinations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    preference_id BIGINT NOT NULL,
    destination_name VARCHAR(200) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_preference_destinations_preference (preference_id),
    CONSTRAINT fk_preference_destinations_preference FOREIGN KEY (preference_id) REFERENCES trip_preferences (id)
) ENGINE=InnoDB;

CREATE TABLE preference_interests (
    id BIGINT NOT NULL AUTO_INCREMENT,
    preference_id BIGINT NOT NULL,
    interest VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_preference_interests_preference (preference_id),
    CONSTRAINT fk_preference_interests_preference FOREIGN KEY (preference_id) REFERENCES trip_preferences (id)
) ENGINE=InnoDB;

CREATE TABLE destinations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    trip_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    country VARCHAR(100),
    description TEXT,
    estimated_cost_per_person DECIMAL(12, 2),
    budget_compatibility VARCHAR(50),
    interest_compatibility VARCHAR(50),
    accommodation_suggestions TEXT,
    attraction_suggestions TEXT,
    food_suggestions TEXT,
    transportation_suggestions TEXT,
    recommendation_reason TEXT,
    ai_confidence_score DOUBLE,
    is_selected BIT(1) DEFAULT b'0',
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_destinations_trip_selected (trip_id, is_selected),
    CONSTRAINT fk_destinations_trip FOREIGN KEY (trip_id) REFERENCES trips (id)
) ENGINE=InnoDB;

CREATE TABLE itineraries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    trip_id BIGINT NOT NULL,
    version INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    total_estimated_cost DECIMAL(12, 2),
    total_days INT,
    destination_name VARCHAR(200),
    modification_notes TEXT,
    generated_by VARCHAR(50) DEFAULT 'AI',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6),
    PRIMARY KEY (id),
    KEY idx_itineraries_trip_version (trip_id, version),
    CONSTRAINT fk_itineraries_trip FOREIGN KEY (trip_id) REFERENCES trips (id)
) ENGINE=InnoDB;

CREATE TABLE itinerary_activities (
    id BIGINT NOT NULL AUTO_INCREMENT,
    itinerary_id BIGINT NOT NULL,
    day_number INT NOT NULL,
    activity_date DATE,
    time_slot VARCHAR(20) NOT NULL,
    title VARCHAR(300) NOT NULL,
    description TEXT,
    location VARCHAR(300),
    estimated_cost DECIMAL(10, 2),
    start_time TIME(6),
    end_time TIME(6),
    food_suggestion VARCHAR(500),
    transport_suggestion VARCHAR(500),
    notes VARCHAR(500),
    PRIMARY KEY (id),
    KEY idx_itinerary_activities_day_slot (itinerary_id, day_number, time_slot),
    CONSTRAINT fk_itinerary_activities_itinerary FOREIGN KEY (itinerary_id) REFERENCES itineraries (id)
) ENGINE=InnoDB;

CREATE TABLE expenses (
    id BIGINT NOT NULL AUTO_INCREMENT,
    trip_id BIGINT NOT NULL,
    paid_by BIGINT NOT NULL,
    description VARCHAR(300) NOT NULL,
    amount DECIMAL(12, 2) NOT NULL,
    category VARCHAR(100),
    expense_date DATE,
    split_type VARCHAR(10) NOT NULL DEFAULT 'EQUAL',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6),
    PRIMARY KEY (id),
    KEY idx_expenses_trip_paid_by (trip_id, paid_by),
    KEY idx_expenses_paid_by (paid_by),
    CONSTRAINT fk_expenses_trip FOREIGN KEY (trip_id) REFERENCES trips (id),
    CONSTRAINT fk_expenses_paid_by FOREIGN KEY (paid_by) REFERENCES users (id)
) ENGINE=InnoDB;

CREATE TABLE expense_splits (
    id BIGINT NOT NULL AUTO_INCREMENT,
    expense_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    share_amount DECIMAL(12, 2) NOT NULL,
    is_settled BIT(1) DEFAULT b'0',
    PRIMARY KEY (id),
    KEY idx_expense_splits_expense (expense_id),
    KEY idx_expense_splits_user_settled (user_id, is_settled),
    CONSTRAINT fk_expense_splits_expense FOREIGN KEY (expense_id) REFERENCES expenses (id),
    CONSTRAINT fk_expense_splits_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB;

CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    trip_id BIGINT,
    message VARCHAR(500) NOT NULL,
    notification_type VARCHAR(30) NOT NULL,
    is_read BIT(1) DEFAULT b'0',
    action_url VARCHAR(500),
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_notifications_user_created (user_id, created_at),
    KEY idx_notifications_user_read_created (user_id, is_read, created_at),
    KEY idx_notifications_trip (trip_id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_notifications_trip FOREIGN KEY (trip_id) REFERENCES trips (id)
) ENGINE=InnoDB;

CREATE TABLE polls (
    id BIGINT NOT NULL AUTO_INCREMENT,
    trip_id BIGINT NOT NULL,
    created_by BIGINT NOT NULL,
    question VARCHAR(300) NOT NULL,
    poll_type VARCHAR(20) NOT NULL,
    status VARCHAR(10) NOT NULL DEFAULT 'OPEN',
    deadline DATETIME(6),
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_polls_trip_status (trip_id, status),
    KEY idx_polls_created_by (created_by),
    CONSTRAINT fk_polls_trip FOREIGN KEY (trip_id) REFERENCES trips (id),
    CONSTRAINT fk_polls_created_by FOREIGN KEY (created_by) REFERENCES users (id)
) ENGINE=InnoDB;

CREATE TABLE poll_options (
    id BIGINT NOT NULL AUTO_INCREMENT,
    poll_id BIGINT NOT NULL,
    option_text VARCHAR(500) NOT NULL,
    vote_count INT DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_poll_options_poll (poll_id),
    CONSTRAINT fk_poll_options_poll FOREIGN KEY (poll_id) REFERENCES polls (id)
) ENGINE=InnoDB;

CREATE TABLE trip_invitations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    trip_id BIGINT NOT NULL,
    invited_by BIGINT NOT NULL,
    email VARCHAR(150),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    token VARCHAR(255) NOT NULL,
    expires_at DATETIME(6),
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_trip_invitations_token UNIQUE (token),
    KEY idx_trip_invitations_trip (trip_id),
    KEY idx_trip_invitations_invited_by (invited_by),
    CONSTRAINT fk_trip_invitations_trip FOREIGN KEY (trip_id) REFERENCES trips (id),
    CONSTRAINT fk_trip_invitations_invited_by FOREIGN KEY (invited_by) REFERENCES users (id)
) ENGINE=InnoDB;

CREATE TABLE votes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    poll_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    poll_option_id BIGINT NOT NULL,
    voted_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_votes_poll_user UNIQUE (poll_id, user_id),
    KEY idx_votes_user (user_id),
    KEY idx_votes_poll_option (poll_option_id),
    CONSTRAINT fk_votes_poll FOREIGN KEY (poll_id) REFERENCES polls (id),
    CONSTRAINT fk_votes_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_votes_poll_option FOREIGN KEY (poll_option_id) REFERENCES poll_options (id)
) ENGINE=InnoDB;
