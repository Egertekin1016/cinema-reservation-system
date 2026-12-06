CREATE TABLE IF NOT EXISTS customer_favorites (
    user_id BIGINT NOT NULL
        REFERENCES app_users(user_id) ON DELETE CASCADE,
    film_id BIGINT NOT NULL
        REFERENCES films(film_id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, film_id)
);

CREATE INDEX IF NOT EXISTS ix_customer_favorites_film
    ON customer_favorites(film_id);
