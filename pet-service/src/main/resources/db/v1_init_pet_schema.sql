CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE pet_ads (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    author_id       UUID NOT NULL,
    ad_type         VARCHAR(20)  NOT NULL CHECK (ad_type IN ('LOST','FOUND','SIGHTING')),
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
                    CHECK (status IN ('ACTIVE','RESOLVED','ARCHIVED','EXPIRED')),
    species         VARCHAR(30)  NOT NULL
                    CHECK (species IN ('DOG','CAT', 'OTHER')),
    breed           VARCHAR(100),
    color           VARCHAR(100) NOT NULL,
    pet_name        VARCHAR(100),
    description     TEXT,
    special_marks   TEXT,
    event_date      DATE         NOT NULL,
    location        geometry(Point, 4326) NOT NULL,
    address_text    VARCHAR(500),
    contact_phone    VARCHAR(20),
    contact_email    VARCHAR(255),
    contact_telegram VARCHAR(100),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at     TIMESTAMPTZ,
    expires_at      TIMESTAMPTZ,
    version         BIGINT       NOT NULL DEFAULT 0
);

CREATE INDEX idx_pet_ads_location       ON pet_ads USING GIST(location);
CREATE INDEX idx_pet_ads_status_created ON pet_ads(status, created_at DESC);
CREATE INDEX idx_pet_ads_type_status    ON pet_ads(ad_type, status);
CREATE INDEX idx_pet_ads_species        ON pet_ads(species);
CREATE INDEX idx_pet_ads_author         ON pet_ads(author_id);

CREATE TABLE pet_photos (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pet_ad_id       UUID         NOT NULL REFERENCES pet_ads(id) ON DELETE CASCADE,
    object_key      VARCHAR(500) NOT NULL UNIQUE,
    content_type    VARCHAR(50)  NOT NULL
                    CHECK (content_type IN ('image/jpeg','image/png','image/webp')),
    file_size       BIGINT       NOT NULL CHECK (file_size > 0 AND file_size <= 10485760),
    sort_order      INT          NOT NULL DEFAULT 0 CHECK (sort_order >= 0 AND sort_order < 10),
    status          VARCHAR(20)  NOT NULL DEFAULT 'VALIDATED'
                    CHECK (status IN ('PENDING','VALIDATED','REJECTED')),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_pet_photos_order UNIQUE (pet_ad_id, sort_order)
);

CREATE INDEX idx_pet_photos_ad ON pet_photos(pet_ad_id);
CREATE INDEX idx_pet_photos_status ON pet_photos(pet_ad_id, status);

CREATE TABLE outbox (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    aggregate_type  VARCHAR(100) NOT NULL,
    aggregate_id    UUID         NOT NULL,
    event_type      VARCHAR(100) NOT NULL,
    payload         JSONB        NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    processed_at    TIMESTAMPTZ
);

CREATE INDEX idx_outbox_unprocessed ON outbox(created_at) WHERE processed_at IS NULL;

CREATE TABLE match_pairs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_ad_id    UUID NOT NULL REFERENCES pet_ads(id) ON DELETE CASCADE,
    matched_ad_id   UUID NOT NULL REFERENCES pet_ads(id) ON DELETE CASCADE,
    score           NUMERIC(5,2) NOT NULL CHECK (score BETWEEN 0 AND 100),
    notified_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_match_pair UNIQUE (source_ad_id, matched_ad_id),
    CONSTRAINT chk_no_self_match CHECK (source_ad_id <> matched_ad_id)
);

CREATE INDEX idx_match_pairs_unnotified ON match_pairs(source_ad_id) WHERE notified_at IS NULL;
CREATE INDEX idx_match_pairs_matched ON match_pairs(matched_ad_id);




