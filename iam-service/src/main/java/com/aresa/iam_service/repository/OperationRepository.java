//package com.aresa.iam_service.repository;
//
//
//import com.aresa.iam_service.entity.IdentityOperation;
//import com.aresa.iam_service.exception.IamException;
//import com.aresa.iam_service.service.CryptoSupport;
//import org.springframework.stereotype.Repository;
//import org.springframework.jdbc.core.RowMapper;
//import org.springframework.jdbc.core.JdbcTemplate;
//
//
//@Repository
//public class OperationRepository {
//    private final JdbcTemplate jdbc;
//
//    public OperationRepository(JdbcTemplate jdbc) {
//        this.jdbc = jdbc;
//    }
//
//    private static final RowMapper<IdentityOperation> ROW = (r, n) ->
//            new IdentityOperation(r.getLong("id"),
//                    r.getString("account_id"),
//                    r.getString("caller_scope"),
//                    r.getString("type"),
//                    r.getString("status"),
//                    r.getString("fingerprint"),
//                    r.getString("metadata"),
//                    r.getTimestamp("created_at").toInstant(),
//                    r.getTimestamp("completed_at") == null ? null : r.getTimestamp("completed_at").toInstant(),
//                    r.getString("error_code"));
//
//    public IdentityOperation reserve(String caller_scope, String key, String type, String target, String fingerprint, String accountId, String metadata) {
//
//        if(key == null || key.isBlank() || key.length() > 200) throw IamException.badRequest("IAM_IDEMPOTENCY_KEY_REQUIRED. ", "A nonempty Idempotency-Key of at most 200 characters is required.");
//
//        String scoped = CryptoSupport.sha256(caller_scope + "\u0000" + type + "\u0000" + target + "\u0000" + key);
//
//        jdbc.update("INSERT INTO iam.identity_operations(account_id, caller_scope, idempotency_key, type, status, fingerprint, metadata) VALUES (?, ?, ?, ?, 'PENDING', ?, ?) ON CONFLICT(idempotency_key) DO NOTHING", accountId, caller_scope, scoped, type, fingerprint, metadata);
//
//        var op = jdbc.query("SELECT * FROM iam.identity_operations WHERE idempotency_key=?", ROW, scoped).stream().findFirst().orElseThrow();
//
//        if(!CryptoSupport.constantEquals(op.fingerprint(), fingerprint)) {
//            throw IamException.conflict("IAM_IDEMPOTENCY_CONFLICT. ", "This idempotency key was used with a different intent.");
//        }
//
//        return op;
//    }
//
//}
