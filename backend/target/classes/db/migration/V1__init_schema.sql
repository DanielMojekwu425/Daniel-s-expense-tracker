CREATE TABLE users (
  id            BIGSERIAL PRIMARY KEY,
  email         VARCHAR(255) UNIQUE NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  full_name     VARCHAR(120),
  base_currency CHAR(3) NOT NULL DEFAULT 'NGN',
  timezone      VARCHAR(50) NOT NULL DEFAULT 'Africa/Lagos',
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE accounts (
  id              BIGSERIAL PRIMARY KEY,
  user_id         BIGINT NOT NULL REFERENCES users(id),
  name            VARCHAR(100) NOT NULL,
  type            VARCHAR(20) NOT NULL
                  CHECK (type IN ('bank','cash','mobile_money','card','savings')),
  currency        CHAR(3) NOT NULL DEFAULT 'NGN',
  opening_balance NUMERIC(14,2) NOT NULL DEFAULT 0,
  is_active       BOOLEAN NOT NULL DEFAULT TRUE,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (user_id, name)
);

CREATE TABLE categories (
  id        BIGSERIAL PRIMARY KEY,
  user_id   BIGINT NOT NULL REFERENCES users(id),
  name      VARCHAR(80) NOT NULL,
  type      VARCHAR(10) NOT NULL CHECK (type IN ('income','expense')),
  parent_id BIGINT REFERENCES categories(id),
  UNIQUE (user_id, name, type)
);

CREATE TABLE recurring_rules (
  id            BIGSERIAL PRIMARY KEY,
  user_id       BIGINT NOT NULL REFERENCES users(id),
  type          VARCHAR(10) NOT NULL CHECK (type IN ('income','expense')),
  amount        NUMERIC(14,2) NOT NULL CHECK (amount > 0),
  account_id    BIGINT NOT NULL REFERENCES accounts(id),
  category_id   BIGINT REFERENCES categories(id),
  title         VARCHAR(150) NOT NULL,
  frequency     VARCHAR(10) NOT NULL CHECK (frequency IN ('daily','weekly','monthly','yearly')),
  next_run_date DATE NOT NULL,
  end_date      DATE,
  is_active     BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE transactions (
  id                BIGSERIAL PRIMARY KEY,
  user_id           BIGINT NOT NULL REFERENCES users(id),
  type              VARCHAR(10) NOT NULL CHECK (type IN ('income','expense','transfer')),
  amount            NUMERIC(14,2) NOT NULL CHECK (amount > 0),
  currency          CHAR(3) NOT NULL DEFAULT 'NGN',
  account_id        BIGINT NOT NULL REFERENCES accounts(id),
  to_account_id     BIGINT REFERENCES accounts(id),
  category_id       BIGINT REFERENCES categories(id),
  title             VARCHAR(150) NOT NULL,
  description       TEXT,
  counterparty      VARCHAR(120),
  payment_ref       VARCHAR(100),
  occurred_at       TIMESTAMPTZ NOT NULL,
  recurring_rule_id BIGINT REFERENCES recurring_rules(id),
  created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
  deleted_at        TIMESTAMPTZ,
  CHECK (
    (type = 'transfer' AND to_account_id IS NOT NULL AND to_account_id <> account_id)
    OR (type <> 'transfer' AND to_account_id IS NULL)
  )
);

CREATE INDEX idx_tx_user_date ON transactions (user_id, occurred_at DESC) WHERE deleted_at IS NULL;
CREATE INDEX idx_tx_account   ON transactions (account_id);
CREATE INDEX idx_tx_category  ON transactions (category_id);

CREATE TABLE tags (
  id      BIGSERIAL PRIMARY KEY,
  user_id BIGINT NOT NULL REFERENCES users(id),
  name    VARCHAR(50) NOT NULL,
  UNIQUE (user_id, name)
);

CREATE TABLE transaction_tags (
  transaction_id BIGINT REFERENCES transactions(id) ON DELETE CASCADE,
  tag_id         BIGINT REFERENCES tags(id) ON DELETE CASCADE,
  PRIMARY KEY (transaction_id, tag_id)
);

CREATE TABLE attachments (
  id             BIGSERIAL PRIMARY KEY,
  transaction_id BIGINT NOT NULL REFERENCES transactions(id) ON DELETE CASCADE,
  file_url       TEXT NOT NULL,
  file_name      VARCHAR(255),
  uploaded_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE budgets (
  id          BIGSERIAL PRIMARY KEY,
  user_id     BIGINT NOT NULL REFERENCES users(id),
  category_id BIGINT NOT NULL REFERENCES categories(id),
  amount      NUMERIC(14,2) NOT NULL CHECK (amount > 0),
  period      VARCHAR(10) NOT NULL DEFAULT 'monthly' CHECK (period IN ('weekly','monthly','yearly')),
  UNIQUE (user_id, category_id, period)
);

CREATE TABLE audit_log (
  id          BIGSERIAL PRIMARY KEY,
  user_id     BIGINT NOT NULL REFERENCES users(id),
  entity      VARCHAR(30) NOT NULL,
  entity_id   BIGINT NOT NULL,
  action      VARCHAR(10) NOT NULL,
  old_values  JSONB,
  new_values  JSONB,
  created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE VIEW account_balances AS
SELECT a.id,
       a.user_id,
       a.name,
       a.type,
       a.currency,
       a.opening_balance,
       a.is_active,
       a.created_at,
       a.opening_balance
       + COALESCE(SUM(CASE
           WHEN t.type = 'income'   AND t.account_id = a.id    THEN  t.amount
           WHEN t.type = 'expense'  AND t.account_id = a.id    THEN -t.amount
           WHEN t.type = 'transfer' AND t.account_id = a.id    THEN -t.amount
           WHEN t.type = 'transfer' AND t.to_account_id = a.id THEN  t.amount
         END), 0) AS balance
FROM accounts a
LEFT JOIN transactions t
  ON (t.account_id = a.id OR t.to_account_id = a.id) AND t.deleted_at IS NULL
GROUP BY a.id;
