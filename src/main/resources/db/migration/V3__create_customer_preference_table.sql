CREATE TABLE customer_preference (
                                     id BIGSERIAL PRIMARY KEY,
                                     customer_id BIGINT NOT NULL UNIQUE,
                                     email_notifications BOOLEAN NOT NULL DEFAULT TRUE,
                                     sms_notifications BOOLEAN NOT NULL DEFAULT FALSE,
                                     preferred_language VARCHAR(20) NOT NULL DEFAULT 'ENGLISH',
                                     created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                     updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                     CONSTRAINT fk_customer_preference_customer
                                         FOREIGN KEY (customer_id)
                                             REFERENCES customer(id)
                                             ON DELETE CASCADE
);