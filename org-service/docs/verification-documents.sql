CREATE TABLE IF NOT EXISTS company_verification_document (
    company_id uuid PRIMARY KEY REFERENCES company_page(company_id),
    file_id uuid NOT NULL,
    file_name text NOT NULL,
    content_type text NOT NULL CHECK (content_type IN ('application/pdf', 'image/png', 'image/jpeg')),
    content bytea NOT NULL CHECK (octet_length(content) BETWEEN 1 AND 5242880)
);
