CREATE TABLE customer_policy (
                                 id BIGSERIAL PRIMARY KEY,
                                 customer_id BIGINT NOT NULL,
                                 policy_id BIGINT NOT NULL,
                                 relationship_type VARCHAR(30) NOT NULL,
                                 created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                 CONSTRAINT fk_customer_policy_customer
                                     FOREIGN KEY (customer_id)
                                         REFERENCES customer(id)
                                         ON DELETE CASCADE,

                                 CONSTRAINT uk_customer_policy
                                     UNIQUE (customer_id, policy_id)
);

CREATE INDEX idx_customer_policy_customer_id
    ON customer_policy(customer_id);

CREATE INDEX idx_customer_policy_policy_id
    ON customer_policy(policy_id);