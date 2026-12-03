\connect aresa_org
SET ROLE aresa_org;
INSERT INTO company_page (
    account_id, company_id, slug, name, description, industry, location,
    follow_enabled, messaging_enabled, status, verified_at,
    created_by_user_id, version, created_at, updated_at
)
VALUES (
    'ea941024-63d2-45c9-8aab-0018b4b54901', 'ea941024-63d2-45c9-8aab-0018b4b54902',
    'aresa-studio-compose-demo', 'Aresa Studio Demo', 'Quy trình tuyển dụng mẫu trên Docker Compose.',
    'Công nghệ phần mềm', 'Đà Nẵng', true, true, 'VERIFIED', now(),
    '5d72301b-bb0b-46ff-8bfc-b659c5e25701', 0, now(), now()
);

\connect aresa_rec
SET ROLE aresa_rec;
INSERT INTO job (
    job_id, company_id, created_by_user_id, title, description, requirements, location,
    employment_type, work_mode, skills, application_deadline, status,
    reapply_policy, screening_questions, published_at, created_at, updated_at
)
SELECT sample.id::uuid, 'ea941024-63d2-45c9-8aab-0018b4b54902',
       '5d72301b-bb0b-46ff-8bfc-b659c5e25701', sample.title,
       'Vị trí minh họa cho luồng ứng tuyển trên Aresa.', 'Có kiến thức cơ bản và làm việc theo nhóm.',
       sample.location, 'Full-time', sample.mode, sample.skills,
       now() + interval '180 days', 'PUBLISHED', 'NEVER', '[]', now(), now(), now()
FROM (VALUES
    ('f45464ef-7718-46c0-91fe-33d11b447001', 'Frontend Developer (Demo)', 'Đà Nẵng', 'Hybrid', ARRAY['React','TypeScript']),
    ('f45464ef-7718-46c0-91fe-33d11b447002', 'Java Backend Developer (Demo)', 'Hà Nội', 'Onsite', ARRAY['Java','PostgreSQL']),
    ('f45464ef-7718-46c0-91fe-33d11b447003', 'QA Automation Engineer (Demo)', 'TP. Hồ Chí Minh', 'Remote', ARRAY['Playwright','SQL'])
) AS sample(id, title, location, mode, skills);
