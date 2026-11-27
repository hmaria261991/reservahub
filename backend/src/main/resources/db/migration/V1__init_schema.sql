CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE spaces (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    name         VARCHAR(100)  NOT NULL,
    description  VARCHAR(500),
    type         VARCHAR(30)   NOT NULL,
    capacity     INT           NOT NULL,
    hourly_price DECIMAL(10,2) NOT NULL,
    active       BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at   DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_spaces_capacity CHECK (capacity > 0),
    CONSTRAINT chk_spaces_price CHECK (hourly_price >= 0)
);

CREATE TABLE bookings (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL,
    space_id   BIGINT       NOT NULL,
    start_time DATETIME(6)  NOT NULL,
    end_time   DATETIME(6)  NOT NULL,
    status     VARCHAR(20)  NOT NULL,
    notes      VARCHAR(255),
    created_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_bookings_user  FOREIGN KEY (user_id)  REFERENCES users (id),
    CONSTRAINT fk_bookings_space FOREIGN KEY (space_id) REFERENCES spaces (id),
    CONSTRAINT chk_bookings_range CHECK (end_time > start_time)
);

-- Acelera la consulta de solapamientos: WHERE space_id = ? AND start_time < ? AND end_time > ?
CREATE INDEX idx_bookings_space_time ON bookings (space_id, start_time, end_time);
CREATE INDEX idx_bookings_user ON bookings (user_id, start_time);
