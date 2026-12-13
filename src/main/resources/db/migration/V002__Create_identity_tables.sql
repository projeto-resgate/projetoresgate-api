-- Cadastros de pessoas: endereço, pessoa jurídica, pessoa física (com papéis e confirmação de e-mail)
-- e grupo familiar.

CREATE TABLE address (
    id              UUID PRIMARY KEY,
    zip_code        VARCHAR(20)  NOT NULL,
    street_type     VARCHAR(50),
    street_name     VARCHAR(255),
    number          VARCHAR(20),
    complement      VARCHAR(100),
    neighborhood    VARCHAR(100),
    city            VARCHAR(100) NOT NULL,
    state           VARCHAR(50)  NOT NULL,
    reference_point VARCHAR(255),
    date_created    TIMESTAMP,
    date_updated    TIMESTAMP,
    deleted_at      TIMESTAMP
);

CREATE INDEX idx_address_zip_code ON address (zip_code);
CREATE INDEX idx_address_city_state ON address (city, state);
CREATE INDEX idx_address_deleted_at ON address (deleted_at);

-- O representante é um contato digitado (representative_name/cellphone/phone/email) ou uma pessoa física
-- cadastrada (representative_natural_person_id, com a FK criada depois da tabela natural_person).
CREATE TABLE legal_person (
    id                               UUID PRIMARY KEY,
    cnpj                             VARCHAR(14),
    corporate_name                   VARCHAR(255) NOT NULL,
    trade_name                       VARCHAR(255),
    display_name                     VARCHAR(255),
    main_cnae_code                   VARCHAR(20),
    registration_status              VARCHAR(30)  NOT NULL,
    company_status                   VARCHAR(30)  NOT NULL,
    address_id                       UUID REFERENCES address (id),
    representative_natural_person_id UUID,
    representative_name              VARCHAR(255),
    representative_cellphone         VARCHAR(20),
    representative_phone             VARCHAR(20),
    representative_email             VARCHAR(255),
    date_created                     TIMESTAMP,
    date_updated                     TIMESTAMP,
    deleted_at                       TIMESTAMP
);

CREATE UNIQUE INDEX uq_legal_person_cnpj ON legal_person (cnpj) WHERE deleted_at IS NULL;
CREATE INDEX idx_legal_person_registration_status ON legal_person (registration_status);
CREATE INDEX idx_legal_person_company_status ON legal_person (company_status);
CREATE INDEX idx_legal_person_address_id ON legal_person (address_id);
CREATE INDEX idx_legal_person_representative_natural_person ON legal_person (representative_natural_person_id);
CREATE INDEX idx_legal_person_deleted_at ON legal_person (deleted_at);

CREATE TABLE natural_person (
    id                UUID PRIMARY KEY,
    name              VARCHAR(255) NOT NULL,
    nickname          VARCHAR(255),
    email             VARCHAR(255),
    is_email_verified BOOLEAN      NOT NULL DEFAULT FALSE,
    cpf               VARCHAR(11),
    rg                VARCHAR(20),
    birth_date        DATE,
    gender            VARCHAR(20),
    phone             VARCHAR(20),
    cellphone         VARCHAR(20),
    workplace_id      UUID REFERENCES legal_person (id),
    date_created      TIMESTAMP,
    date_updated      TIMESTAMP,
    deleted_at        TIMESTAMP
);

CREATE UNIQUE INDEX uq_natural_person_cpf ON natural_person (cpf) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX uq_natural_person_rg ON natural_person (rg) WHERE deleted_at IS NULL;
CREATE INDEX idx_natural_person_name ON natural_person (name);
CREATE INDEX idx_natural_person_nickname ON natural_person (nickname);
CREATE INDEX idx_natural_person_email ON natural_person (email);
CREATE INDEX idx_natural_person_cpf ON natural_person (cpf);
CREATE INDEX idx_natural_person_cellphone ON natural_person (cellphone);
CREATE INDEX idx_natural_person_gender ON natural_person (gender);
CREATE INDEX idx_natural_person_workplace_id ON natural_person (workplace_id);
CREATE INDEX idx_natural_person_name_trgm ON natural_person USING GIN (name gin_trgm_ops);
CREATE INDEX idx_natural_person_nickname_trgm ON natural_person USING GIN (nickname gin_trgm_ops);
CREATE INDEX idx_natural_person_cpf_trgm ON natural_person USING GIN (cpf gin_trgm_ops);
CREATE INDEX idx_natural_person_rg_trgm ON natural_person USING GIN (rg gin_trgm_ops);

ALTER TABLE legal_person
    ADD CONSTRAINT legal_person_representative_natural_person_id_fkey
        FOREIGN KEY (representative_natural_person_id) REFERENCES natural_person (id);

CREATE TABLE email_confirmation_tokens (
    id                UUID PRIMARY KEY,
    token_hash        VARCHAR(255) NOT NULL,
    natural_person_id UUID         NOT NULL,
    expiry_date       TIMESTAMP    NOT NULL,
    CONSTRAINT fk_email_confirmation_tokens_natural_person FOREIGN KEY (natural_person_id) REFERENCES natural_person (id)
);

-- Papéis que a pessoa exerce (educando, responsável, colaborador), mantidos pela aplicação.
CREATE TABLE natural_person_role (
    id                UUID PRIMARY KEY,
    natural_person_id UUID        NOT NULL REFERENCES natural_person (id),
    role              VARCHAR(30) NOT NULL,
    date_created      TIMESTAMP,
    date_updated      TIMESTAMP,
    deleted_at        TIMESTAMP
);

CREATE UNIQUE INDEX uq_natural_person_role_natural_person_role
    ON natural_person_role (natural_person_id, role) WHERE deleted_at IS NULL;
CREATE INDEX idx_natural_person_role_natural_person_id ON natural_person_role (natural_person_id);
CREATE INDEX idx_natural_person_role_deleted_at ON natural_person_role (deleted_at);

CREATE TABLE family_group (
    id                  UUID PRIMARY KEY,
    friendly_id         VARCHAR(20)  NOT NULL,
    name                VARCHAR(255) NOT NULL,
    household_income    NUMERIC(15, 2),
    per_capita_income   NUMERIC(15, 2),
    education_expense   NUMERIC(15, 2),
    health_expense      NUMERIC(15, 2),
    housing_expense     NUMERIC(15, 2),
    number_of_residents INTEGER,
    address_id          UUID REFERENCES address (id),
    date_created        TIMESTAMP,
    date_updated        TIMESTAMP,
    deleted_at          TIMESTAMP
);

-- Gera o código legível do grupo (FAM-n).
CREATE SEQUENCE family_group_friendly_id_seq START WITH 1;

CREATE UNIQUE INDEX idx_family_group_friendly_id ON family_group (friendly_id);
CREATE INDEX idx_family_group_name ON family_group (name);
CREATE INDEX idx_family_group_household_income ON family_group (household_income);
CREATE INDEX idx_family_group_per_capita_income ON family_group (per_capita_income);
CREATE INDEX idx_family_group_number_of_residents ON family_group (number_of_residents);
CREATE INDEX idx_family_group_address_id ON family_group (address_id);
CREATE INDEX idx_family_group_deleted_at ON family_group (deleted_at);

CREATE TABLE family_group_natural_person (
    family_group_id   UUID NOT NULL REFERENCES family_group (id),
    natural_person_id UUID NOT NULL REFERENCES natural_person (id),
    PRIMARY KEY (family_group_id, natural_person_id)
);

CREATE INDEX idx_family_group_natural_person_natural_person_id ON family_group_natural_person (natural_person_id);
