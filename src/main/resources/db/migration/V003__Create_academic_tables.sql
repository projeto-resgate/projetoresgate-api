-- Gestão acadêmica: séries escolares, programas, educandos (com responsáveis e histórico de situação),
-- colaboradores e turmas (horários, educadores e educandos vinculados).

CREATE TABLE school_grade (
    id           UUID PRIMARY KEY,
    name         VARCHAR(255) NOT NULL,
    abbreviation VARCHAR(50),
    grade_order  INTEGER      NOT NULL,
    date_created TIMESTAMP,
    date_updated TIMESTAMP,
    deleted_at   TIMESTAMP
);

CREATE UNIQUE INDEX idx_school_grade_name ON school_grade (name) WHERE deleted_at IS NULL;
CREATE INDEX idx_school_grade_grade_order ON school_grade (grade_order);
CREATE INDEX idx_school_grade_deleted_at ON school_grade (deleted_at);

CREATE TABLE program (
    id             UUID PRIMARY KEY,
    name           VARCHAR(255) NOT NULL,
    web_site_url   VARCHAR(255),
    status         VARCHAR(20)  NOT NULL,
    institution_id UUID REFERENCES legal_person (id),
    date_created   TIMESTAMP,
    date_updated   TIMESTAMP,
    deleted_at     TIMESTAMP
);

CREATE INDEX idx_program_institution_id ON program (institution_id);
CREATE INDEX idx_program_status ON program (status);
CREATE INDEX idx_program_deleted_at ON program (deleted_at);

-- Funções que um educador pode ter no programa.
CREATE TABLE educator_category_item (
    id           UUID PRIMARY KEY,
    name         VARCHAR(255) NOT NULL,
    program_id   UUID         NOT NULL REFERENCES program (id),
    date_created TIMESTAMP,
    date_updated TIMESTAMP,
    deleted_at   TIMESTAMP
);

CREATE INDEX idx_educator_category_item_program_id ON educator_category_item (program_id);
CREATE INDEX idx_educator_category_item_deleted_at ON educator_category_item (deleted_at);

CREATE TABLE learner (
    id                     UUID PRIMARY KEY,
    natural_person_id      UUID        NOT NULL REFERENCES natural_person (id),
    institution_id         UUID REFERENCES legal_person (id),
    school_grade_id        UUID REFERENCES school_grade (id),
    status                 VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    interest_arts          BOOLEAN     NOT NULL DEFAULT FALSE,
    scholarship_percentage INTEGER,
    academic_year          INTEGER,
    mother_name            VARCHAR(255),
    school_enrollment      VARCHAR(255),
    date_created           TIMESTAMP,
    date_updated           TIMESTAMP,
    deleted_at             TIMESTAMP,
    CONSTRAINT chk_learner_scholarship_percentage
        CHECK (scholarship_percentage IS NULL OR scholarship_percentage BETWEEN 0 AND 100)
);

CREATE UNIQUE INDEX idx_learner_natural_person_id ON learner (natural_person_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_learner_institution_id ON learner (institution_id);
CREATE INDEX idx_learner_school_grade_id ON learner (school_grade_id);
CREATE INDEX idx_learner_status ON learner (status);
CREATE INDEX idx_learner_academic_year ON learner (academic_year);
CREATE INDEX idx_learner_deleted_at ON learner (deleted_at);

CREATE TABLE learner_responsible (
    id                UUID PRIMARY KEY,
    learner_id        UUID        NOT NULL REFERENCES learner (id),
    natural_person_id UUID        NOT NULL REFERENCES natural_person (id),
    kinship           VARCHAR(30) NOT NULL,
    school_grade_id   UUID REFERENCES school_grade (id),
    date_created      TIMESTAMP,
    date_updated      TIMESTAMP,
    deleted_at        TIMESTAMP
);

CREATE UNIQUE INDEX idx_learner_responsible_learner_natural_person
    ON learner_responsible (learner_id, natural_person_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_learner_responsible_learner_id ON learner_responsible (learner_id);
CREATE INDEX idx_learner_responsible_natural_person_id ON learner_responsible (natural_person_id);
CREATE INDEX idx_learner_responsible_school_grade_id ON learner_responsible (school_grade_id);
CREATE INDEX idx_learner_responsible_deleted_at ON learner_responsible (deleted_at);

-- Um responsável pode ter mais de um tipo (comunicação e financeiro).
CREATE TABLE learner_responsible_type (
    learner_responsible_id UUID        NOT NULL REFERENCES learner_responsible (id),
    responsible_type       VARCHAR(30) NOT NULL,
    PRIMARY KEY (learner_responsible_id, responsible_type)
);

-- Desistências e reativações do cadastro do educando.
CREATE TABLE learner_status_history (
    id           UUID PRIMARY KEY,
    learner_id   UUID        NOT NULL REFERENCES learner (id),
    type         VARCHAR(30) NOT NULL,
    reason       TEXT,
    event_date   DATE        NOT NULL,
    date_created TIMESTAMP,
    date_updated TIMESTAMP,
    deleted_at   TIMESTAMP
);

CREATE INDEX idx_learner_status_history_learner_id ON learner_status_history (learner_id);
CREATE INDEX idx_learner_status_history_deleted_at ON learner_status_history (deleted_at);

-- Pessoa física (obrigatória) que atua como educador, com a pessoa jurídica opcional.
CREATE TABLE collaborator (
    id                UUID PRIMARY KEY,
    is_voluntary      BOOLEAN NOT NULL DEFAULT FALSE,
    natural_person_id UUID    NOT NULL REFERENCES natural_person (id),
    legal_person_id   UUID REFERENCES legal_person (id),
    date_created      TIMESTAMP,
    date_updated      TIMESTAMP,
    deleted_at        TIMESTAMP
);

CREATE UNIQUE INDEX idx_collaborator_natural_person ON collaborator (natural_person_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_collaborator_natural_person_id ON collaborator (natural_person_id);
CREATE INDEX idx_collaborator_legal_person_id ON collaborator (legal_person_id);
CREATE INDEX idx_collaborator_deleted_at ON collaborator (deleted_at);

CREATE TABLE class_group (
    id                  UUID PRIMARY KEY,
    title               VARCHAR(255) NOT NULL,
    program_id          UUID         NOT NULL REFERENCES program (id),
    institution_id      UUID         NOT NULL REFERENCES legal_person (id),
    student_projections INTEGER      NOT NULL,
    start_date          TIMESTAMP    NOT NULL,
    end_date            TIMESTAMP    NOT NULL,
    academic_year       INTEGER      NOT NULL,
    note                TEXT,
    active              BOOLEAN      NOT NULL DEFAULT TRUE,
    date_created        TIMESTAMP,
    date_updated        TIMESTAMP,
    deleted_at          TIMESTAMP
);

CREATE INDEX idx_class_group_program_id ON class_group (program_id);
CREATE INDEX idx_class_group_institution_id ON class_group (institution_id);
CREATE INDEX idx_class_group_academic_year ON class_group (academic_year);
CREATE INDEX idx_class_group_active ON class_group (active);
CREATE INDEX idx_class_group_deleted_at ON class_group (deleted_at);
CREATE INDEX idx_class_group_title_trgm ON class_group USING GIN (title gin_trgm_ops);

-- Séries sugeridas para a turma (tabela do @ManyToMany, sem atributos próprios).
CREATE TABLE class_school_grade (
    class_group_id  UUID NOT NULL REFERENCES class_group (id),
    school_grade_id UUID NOT NULL REFERENCES school_grade (id),
    PRIMARY KEY (class_group_id, school_grade_id)
);

CREATE INDEX idx_class_school_grade_school_grade_id ON class_school_grade (school_grade_id);

CREATE TABLE class_schedule (
    id             UUID PRIMARY KEY,
    class_group_id UUID        NOT NULL REFERENCES class_group (id),
    week_day       VARCHAR(20) NOT NULL,
    start_time     TIME        NOT NULL,
    end_time       TIME        NOT NULL,
    active         BOOLEAN     NOT NULL DEFAULT TRUE,
    date_created   TIMESTAMP,
    date_updated   TIMESTAMP,
    deleted_at     TIMESTAMP
);

CREATE INDEX idx_class_schedule_class_group_id ON class_schedule (class_group_id);
CREATE INDEX idx_class_schedule_week_day ON class_schedule (week_day);
CREATE INDEX idx_class_schedule_deleted_at ON class_schedule (deleted_at);

CREATE TABLE class_collaborator (
    id                        UUID PRIMARY KEY,
    class_group_id            UUID    NOT NULL REFERENCES class_group (id),
    collaborator_id           UUID    NOT NULL REFERENCES collaborator (id),
    educator_category_item_id UUID    NOT NULL REFERENCES educator_category_item (id),
    active                    BOOLEAN NOT NULL DEFAULT TRUE,
    date_created              TIMESTAMP,
    date_updated              TIMESTAMP,
    deleted_at                TIMESTAMP
);

CREATE UNIQUE INDEX idx_class_collaborator_class_group_collaborator
    ON class_collaborator (class_group_id, collaborator_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_class_collaborator_class_group_id ON class_collaborator (class_group_id);
CREATE INDEX idx_class_collaborator_collaborator_id ON class_collaborator (collaborator_id);
CREATE INDEX idx_class_collaborator_category_id ON class_collaborator (educator_category_item_id);
CREATE INDEX idx_class_collaborator_deleted_at ON class_collaborator (deleted_at);

-- Vínculo do educando com a turma. A desistência só nesta turma desativa o vínculo e guarda motivo e data;
-- a desistência geral fica no histórico do educando.
CREATE TABLE class_learner (
    id             UUID PRIMARY KEY,
    class_group_id UUID    NOT NULL REFERENCES class_group (id),
    learner_id     UUID    NOT NULL REFERENCES learner (id),
    active         BOOLEAN NOT NULL DEFAULT TRUE,
    dropout_reason TEXT,
    dropout_date   DATE,
    date_created   TIMESTAMP,
    date_updated   TIMESTAMP,
    deleted_at     TIMESTAMP
);

CREATE UNIQUE INDEX idx_class_learner_class_group_learner
    ON class_learner (class_group_id, learner_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_class_learner_class_group_id ON class_learner (class_group_id);
CREATE INDEX idx_class_learner_learner_id ON class_learner (learner_id);
CREATE INDEX idx_class_learner_deleted_at ON class_learner (deleted_at);
