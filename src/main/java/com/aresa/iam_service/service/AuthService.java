package com.aresa.iam_service.service;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final IamProperties props;
    private final IdentityProvider provider;
    private final BrowserBindingService browser;
    private final AuthRepository auth;
    private final Accountepository accounts;
    private final SessionRepository sessions;

    private final OperationRepositoy operations;
    private final UnitOfWork tx;
    private final AuditService audit;
    private final OutboxService outbox;
    private final AccessService access;
    private final RequestContext context;



}
