-- Catalog schema: tables + constraints + list/dict/bulk indexes (ARCHITECTURE §5).

CREATE TABLE dictionary (
    id   UUID PRIMARY KEY,
    name TEXT NOT NULL
);

CREATE TABLE category (
    id         UUID PRIMARY KEY,
    parent_id  UUID REFERENCES category (id),
    name       TEXT NOT NULL,
    path       TEXT NOT NULL,
    path_label TEXT NOT NULL,
    CONSTRAINT uq_category_path UNIQUE (path)
);

CREATE TABLE dictionary_value (
    id            UUID PRIMARY KEY,
    dictionary_id UUID NOT NULL REFERENCES dictionary (id),
    value         TEXT NOT NULL
);

-- Case-insensitive uniqueness within a dictionary (typeahead + 409 races).
CREATE UNIQUE INDEX uq_dictionary_value_dictionary_id_lower_value
    ON dictionary_value (dictionary_id, lower(value));

CREATE TABLE attribute_definition (
    id                UUID PRIMARY KEY,
    owner_category_id UUID NOT NULL REFERENCES category (id),
    code              TEXT NOT NULL,
    name              TEXT NOT NULL,
    type              TEXT NOT NULL CHECK (type IN ('TEXT', 'NUMBER', 'BOOLEAN', 'DICTIONARY')),
    required          BOOLEAN NOT NULL,
    multi_value       BOOLEAN NOT NULL,
    dictionary_id     UUID REFERENCES dictionary (id),
    CONSTRAINT uq_attribute_definition_owner_code UNIQUE (owner_category_id, code),
    CONSTRAINT chk_attribute_definition_dictionary
        CHECK ((type = 'DICTIONARY') = (dictionary_id IS NOT NULL))
);

CREATE TABLE product (
    id                   UUID PRIMARY KEY,
    ean                  TEXT NOT NULL,
    name                 TEXT NOT NULL,
    category_id          UUID NOT NULL REFERENCES category (id),
    status               TEXT NOT NULL CHECK (status IN ('DRAFT', 'ACTIVE')),
    updated_at           TIMESTAMPTZ NOT NULL,
    version              INT NOT NULL DEFAULT 0,
    category_path_label  TEXT NOT NULL,
    completeness_filled  INT NOT NULL,
    completeness_total   INT NOT NULL,
    CONSTRAINT uq_product_ean UNIQUE (ean)
);

-- EAV typed columns (D4) — not JSONB-only.
CREATE TABLE product_attribute_value (
    id                      UUID PRIMARY KEY,
    product_id              UUID NOT NULL REFERENCES product (id) ON DELETE CASCADE,
    attribute_definition_id UUID NOT NULL REFERENCES attribute_definition (id),
    value_text              TEXT,
    value_number            NUMERIC,
    value_boolean           BOOLEAN,
    dictionary_value_id     UUID REFERENCES dictionary_value (id)
);

CREATE TABLE bulk_job (
    id             UUID PRIMARY KEY,
    state          TEXT NOT NULL CHECK (state IN ('PENDING', 'RUNNING', 'COMPLETED', 'FAILED')),
    created_at     TIMESTAMPTZ NOT NULL,
    started_at     TIMESTAMPTZ,
    finished_at    TIMESTAMPTZ,
    request_json   JSONB NOT NULL,
    total_estimate INT,
    processed      INT NOT NULL DEFAULT 0,
    succeeded      INT NOT NULL DEFAULT 0,
    failed         INT NOT NULL DEFAULT 0,
    error_sample   JSONB NOT NULL DEFAULT '[]'::jsonb
);

-- Frozen membership for async bulk (D16).
CREATE TABLE bulk_job_item (
    job_id      UUID NOT NULL REFERENCES bulk_job (id) ON DELETE CASCADE,
    product_id  UUID NOT NULL REFERENCES product (id),
    state       TEXT NOT NULL DEFAULT 'PENDING'
        CHECK (state IN ('PENDING', 'SUCCEEDED', 'FAILED')),
    error_code  TEXT,
    PRIMARY KEY (job_id, product_id)
);

-- List: name fragment search (trgm optional later).
CREATE INDEX idx_product_name ON product (name);

-- List: filter status + sort updated_at.
CREATE INDEX idx_product_status_updated_at ON product (status, updated_at DESC);

-- List: sort without status filter.
CREATE INDEX idx_product_updated_at ON product (updated_at DESC);

-- List: category filter.
CREATE INDEX idx_product_category_id ON product (category_id);

-- Subtree: path LIKE prefix% (materialized path string, D3).
CREATE INDEX idx_category_path_prefix ON category (path text_pattern_ops);

-- Dict filter on product list: EXISTS pav WHERE attr + dict value.
CREATE INDEX idx_pav_attribute_definition_dictionary_value
    ON product_attribute_value (attribute_definition_id, dictionary_value_id);

-- Bulk worker chunks by job + item state.
CREATE INDEX idx_bulk_job_item_job_id_state ON bulk_job_item (job_id, state);
