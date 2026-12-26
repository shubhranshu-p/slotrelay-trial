CREATE TABLE IF NOT EXISTS users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          ENUM('ADMIN', 'USER') NOT NULL
);

CREATE TABLE IF NOT EXISTS courts (
    id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

-- One row per court per hour. This is the row that gets locked while booking.
CREATE TABLE IF NOT EXISTS slots (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    court_id   BIGINT NOT NULL,
    start_time DATETIME NOT NULL,
    end_time   DATETIME NOT NULL,
    status     ENUM('AVAILABLE', 'BOOKED') NOT NULL,
    UNIQUE (court_id, start_time),
    FOREIGN KEY (court_id) REFERENCES courts (id)
);

-- Cancelled bookings are kept as history, so one slot can have many rows here,
-- but at most one of them is CONFIRMED.
CREATE TABLE IF NOT EXISTS bookings (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    slot_id    BIGINT NOT NULL,
    user_id    BIGINT NOT NULL,
    status     ENUM('CANCELLED', 'CONFIRMED') NOT NULL,
    created_at DATETIME(6) NOT NULL,
    FOREIGN KEY (slot_id) REFERENCES slots (id),
    FOREIGN KEY (user_id) REFERENCES users (id)
);

-- The id doubles as the queue order: a lower id joined earlier.
CREATE TABLE IF NOT EXISTS waitlist_entries (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    slot_id    BIGINT NOT NULL,
    user_id    BIGINT NOT NULL,
    status     ENUM('LEFT', 'PROMOTED', 'WAITING') NOT NULL,
    created_at DATETIME(6) NOT NULL,
    INDEX (slot_id, status, id),
    FOREIGN KEY (slot_id) REFERENCES slots (id),
    FOREIGN KEY (user_id) REFERENCES users (id)
);
