CREATE SEQUENCE account_number_seq MINVALUE 1 MAXVALUE 9999999 NO CYCLE;

CREATE TABLE account (
    id            UUID         NOT NULL,
    account_type  VARCHAR(20)  NOT NULL,
    customer_id   UUID         NULL,
    owner_subject VARCHAR(255) NULL,
    branch_code   CHAR(4)      NULL,
    account_number VARCHAR(10) NULL,
    system_code   VARCHAR(40)  NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    currency      CHAR(3)      NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT account_pkey PRIMARY KEY (id),
    CONSTRAINT account_account_type_check CHECK (account_type IN ('CHECKING', 'SYSTEM')),
    CONSTRAINT account_status_check CHECK (status IN ('ACTIVE', 'BLOCKED', 'CLOSED')),
    CONSTRAINT account_currency_check CHECK (currency = 'BRL'),
    CONSTRAINT account_type_shape CHECK (
        (account_type = 'CHECKING'
            AND customer_id IS NOT NULL AND owner_subject IS NOT NULL
            AND branch_code IS NOT NULL AND account_number IS NOT NULL
            AND system_code IS NULL)
     OR (account_type = 'SYSTEM'
            AND customer_id IS NULL AND owner_subject IS NULL
            AND branch_code IS NULL AND account_number IS NULL
            AND system_code IS NOT NULL)
    ),
    CONSTRAINT account_system_code_key UNIQUE (system_code),
    CONSTRAINT account_branch_account_number_key UNIQUE (branch_code, account_number)
);

CREATE UNIQUE INDEX account_checking_customer_uq ON account (customer_id) WHERE account_type = 'CHECKING';
CREATE UNIQUE INDEX account_checking_owner_subject_uq ON account (owner_subject) WHERE account_type = 'CHECKING';
