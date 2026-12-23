ALTER TABLE game_rooms
    ADD COLUMN IF NOT EXISTS room_code VARCHAR(12);

UPDATE game_rooms
SET room_code = id::text
WHERE room_code IS NULL;

ALTER TABLE game_rooms
    ALTER COLUMN room_code SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_game_rooms_room_code
    ON game_rooms(room_code);

CREATE TABLE IF NOT EXISTS game_words (
    id BIGSERIAL PRIMARY KEY,
    word VARCHAR(80) NOT NULL UNIQUE,
    category VARCHAR(40),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS game_history (
    id BIGSERIAL PRIMARY KEY,
    room_code VARCHAR(12) NOT NULL,
    players VARCHAR(1000),
    ranking_json VARCHAR(2000),
    round_count INTEGER,
    finished_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO game_words (word, category, active) VALUES
('Kalp', 'Saglik', TRUE),
('Dis', 'Saglik', TRUE),
('Goz', 'Saglik', TRUE),
('Kulak', 'Saglik', TRUE),
('Burun', 'Saglik', TRUE),
('El', 'Saglik', TRUE),
('Ayak', 'Saglik', TRUE),
('Kol', 'Saglik', TRUE),
('Bacak', 'Saglik', TRUE),
('Parmak', 'Saglik', TRUE),
('Beyin', 'Saglik', TRUE),
('Kemik', 'Saglik', TRUE),
('Kan', 'Saglik', TRUE),
('Akciger', 'Saglik', TRUE),
('Mide', 'Saglik', TRUE),
('Ambulans', 'Saglik', TRUE),
('Igne', 'Saglik', TRUE),
('Bandaj', 'Saglik', TRUE),
('Termometre', 'Saglik', TRUE),
('Maske', 'Saglik', TRUE),
('Eldiven', 'Saglik', TRUE),
('Hap', 'Saglik', TRUE),
('Siringa', 'Saglik', TRUE),
('Kosu', 'Aktivite', TRUE),
('Bisiklet', 'Aktivite', TRUE),
('Yuzme', 'Aktivite', TRUE),
('Yoga', 'Aktivite', TRUE),
('Elma', 'Beslenme', TRUE),
('Muz', 'Beslenme', TRUE),
('Havuc', 'Beslenme', TRUE),
('Brokoli', 'Beslenme', TRUE),
('Salata', 'Beslenme', TRUE),
('Su', 'Beslenme', TRUE),
('Sut', 'Beslenme', TRUE),
('Yumurta', 'Beslenme', TRUE),
('Dis Fircasi', 'Bakim', TRUE),
('Sabun', 'Bakim', TRUE),
('Uyku', 'Bakim', TRUE),
('Gunes', 'Bakim', TRUE),
('Yuruyus', 'Bakim', TRUE)
ON CONFLICT (word) DO NOTHING;
