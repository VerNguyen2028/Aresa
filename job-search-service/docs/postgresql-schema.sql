-- Manual contract for the read model populated by the future recruitment service.
-- Run in your existing PostgreSQL database as its owner, never from job-search-service.
CREATE TABLE job_search_documents (
    id varchar(128) PRIMARY KEY,
    title varchar(300) NOT NULL,
    company varchar(200) NOT NULL,
    location varchar(200) NOT NULL,
    salary varchar(200) NOT NULL DEFAULT '',
    mode varchar(32) NOT NULL,
    level varchar(80) NOT NULL DEFAULT '',
    skills text[] NOT NULL DEFAULT '{}',
    description text NOT NULL DEFAULT '',
    demo boolean NOT NULL DEFAULT false,
    keywords text[] NOT NULL DEFAULT '{}',
    published boolean NOT NULL DEFAULT false
);

CREATE INDEX job_search_documents_published_idx ON job_search_documents (id) WHERE published;

-- Give the account in DB_USERNAME SELECT on this read model only.
-- Example (role must already exist; adjust schema/role names to your database):
-- GRANT CONNECT ON DATABASE aresa TO aresa_search;
-- GRANT USAGE ON SCHEMA public TO aresa_search;
-- GRANT SELECT ON TABLE public.job_search_documents TO aresa_search;
