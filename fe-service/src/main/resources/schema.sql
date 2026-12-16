CREATE TABLE IF NOT EXISTS feed_post (
    id uuid PRIMARY KEY,
    author_id uuid NOT NULL,
    company_id uuid,
    author_name text NOT NULL CHECK (length(author_name) > 0),
    body text NOT NULL CHECK (length(btrim(body)) BETWEEN 1 AND 5000),
    published_at timestamptz NOT NULL DEFAULT now()
);

ALTER TABLE feed_post
    ADD COLUMN IF NOT EXISTS author_logo_url text,
    ADD COLUMN IF NOT EXISTS image_url text,
    ADD COLUMN IF NOT EXISTS image_alt text,
    ADD COLUMN IF NOT EXISTS image_content_type text,
    ADD COLUMN IF NOT EXISTS image_bytes bytea,
    ADD COLUMN IF NOT EXISTS removed_at timestamptz;

CREATE INDEX IF NOT EXISTS feed_post_latest ON feed_post (published_at DESC, id DESC);
CREATE INDEX IF NOT EXISTS feed_post_company_latest ON feed_post (company_id, published_at DESC, id DESC);
CREATE INDEX IF NOT EXISTS feed_post_author_latest ON feed_post (author_id, published_at DESC, id DESC)
    WHERE company_id IS NULL AND removed_at IS NULL;

CREATE TABLE IF NOT EXISTS feed_reaction (
    post_id uuid NOT NULL REFERENCES feed_post(id) ON DELETE CASCADE,
    actor_id uuid NOT NULL,
    PRIMARY KEY (post_id, actor_id)
);

CREATE TABLE IF NOT EXISTS feed_comment (
    id uuid PRIMARY KEY,
    post_id uuid NOT NULL REFERENCES feed_post(id) ON DELETE CASCADE,
    author_id uuid NOT NULL,
    author_name text NOT NULL CHECK (length(author_name) > 0),
    body text NOT NULL CHECK (length(btrim(body)) BETWEEN 1 AND 1000),
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS feed_comment_latest ON feed_comment (post_id, created_at DESC, id DESC);
