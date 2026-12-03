INSERT INTO iam.account (id, issuer, subject, email, email_verified, display_name)
VALUES
    ('5d72301b-bb0b-46ff-8bfc-b659c5e25701', 'http://aresa.localhost:3080/realms/aresa-iam',
     'e810fb34-e468-46ba-9682-6ffcfcb04001', 'demo-admin@aresa.example', true, 'Quản trị Aresa Demo'),
    ('5d72301b-bb0b-46ff-8bfc-b659c5e25702', 'http://aresa.localhost:3080/realms/aresa-iam',
     'e810fb34-e468-46ba-9682-6ffcfcb04002', 'demo-candidate@aresa.example', true, 'Ứng viên Aresa Demo');

INSERT INTO iam.account_role (account_id, role)
VALUES
    ('5d72301b-bb0b-46ff-8bfc-b659c5e25701', 'ADMIN'),
    ('5d72301b-bb0b-46ff-8bfc-b659c5e25702', 'USER');
