CREATE TABLE iam.outbox_events (
    event_id UUID PRIMARY KEY ,
    account_id VARCHAR(36) NOT NULL ,
    event_type VARCHAR(64)  NOT NULL CHECK(event_type IN('AccountRegistered', 'AccountActived', 'AccountDeactivated', 'AccountDeleted', 'AccountUpdated', 'AccountHibernated', 'AccountUnhibernated')) ,
    payload json NOT NULL CHECK (json_typeof(payload) = 'object') ,
    created_at timestamptz NOT NULL ,
    published_at timestamptz ,

    CHECK (published_at >= created_at) ,
    CHECK (payload->>'eventId'=event_id::text) ,
    CHECK (payload->>'aggregateId'=account_id) ,
    CHECK (payload->>'eventType'=event_type)
);
