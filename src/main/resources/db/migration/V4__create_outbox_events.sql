CREATE TABLE iam.outbox_events (
    event_id UUID PRIMARY KEY ,
    account_id VARCHAR(36) NOT NULL ,
    event_type VARCHAR(64)  NOT NULL CHECK(event_type IN('AccountRegistered', 'AccountActived', 'AccountDeactivated', 'AccountDeleted', 'AccountUpdated', 'AccountHibernated', 'AccountUnhibernated')) ,
    payload json NOT NULL CHECK (json_typeof(payload) = 'object',
    created_at timestampz NOT NULL ,
    published_at timestampz ,

    CHECK (publised_at >= created_at) , 
    CHECK (payload->>'eventId'=event_id::text) ,
    CHECK (payload->>'aggregateId'=account_id)
    CHECK (payload->>'eventType'=event_type) ,

    CONSTRAINT fk_outbox_event_user_entity
        FOREIGN KEY (account_id)
        REFERENCES keycloak.user_entity(id)
        ON DELETE CASCASE
        ON UPDATE CASCADE
);