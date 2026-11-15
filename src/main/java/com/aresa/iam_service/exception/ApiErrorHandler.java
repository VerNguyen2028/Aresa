package com.aresa.iam_service.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Maps exceptions to a uniform, non-sensitive JSON body. Internal details, tokens and secrets are never included.
 */
@RestControllerAdvice
public class ApiErrorHandler {

    public static Map<String, Object> body(IamException error, String correlation) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", error.code());
        body.put("message", error.getMessage());
        body.put("correlationId", correlation);
        body.put("retryable", error.retryable());
        return body;
    }

    @ExceptionHandler(IamException.class)
    public ResponseEntity<Map<String, Object>> iam(IamException e, HttpServletRequest request) {
        return ResponseEntity.status(e.status()).body(body(e, correlationId(request)));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<Map<String, Object>> invalid(Exception e, HttpServletRequest request) {
        return iam(IamException.badRequest("IAM_VALIDATION_FAILED", "Request validation failed."), request);
    }

    private static String correlationId(HttpServletRequest request) {
        String supplied = request.getHeader("X-Request-Id");
        return supplied != null && supplied.matches("[A-Za-z0-9_.:-]{1,128}") ? supplied : UUID.randomUUID().toString();
    }
}

// Original draft (depends on RequestContext/AuditService which do not exist yet):
//package com.aresa.iam_service.exception;
//
//import org.springframework.web.bind.MethodArgumentNotValidException;
//import org.springframework.web.bind.annotation.RestControllerAdvice;
//import org.springframework.web.bind.annotation.ExceptionHandler;
//import org.springframework.web.bind.MethodArgumentNotValidException;
//import org.springframework.http.ResponseEntity;
//import java.util.LinkedHashMap;
//
//import java.lang.reflect.Method;
//import java.util.Map;
//
//
//@RestControllerAdvice
//public class ApiErrorHandler {
//    private final RequestContext context;
//    private final AuditService audit;
//
//    public ApiErrorHandler(RequestContext context, AuditService audit) {
//        this.context = context;
//        this.audit = audit;
//    }
//
//    public static Map<String, Object> body(IamException error, String correlation, String trace) {
//        return Map.of(
//                "code", error.code(),
//                "message", error.getMessage(),
//                "correlationId", correlation,
//                "traceId", trace,
//                "retryable", error.retryable());
//    }
//
//    @ExceptionHandler(IamException.class)
//    public ResponseEntity<?> iam(IamException e) {
//        rejectedAudit();
//        return ResponseEntity.status(e.status())
//                .body(body(e,context.correlationId(), context.traceparent().split("-")[1]));
//    }
//
//    @ExceptionHandler(MethodArgumentNotValidException.class)
//    public ResponseEntity<?> invalid(MethodArgumentNotValidException e) {
//        Map<String, Object> result = new LinkedHashMap<>(
//                body(
//                        IamException.badRequest("iam validation failed. ", "request validation failed."),
//                        context.correlationId(),
//                        context.traceparent().split("-")[1]
//                )
//        );
//        result.put(
//                "fieldErrors",e.getBindingResult().getFieldError()
//                        .stream()
//                        .map(f -> Map.of("field", f.getField(),
//                                        "code", Objects.requireNonNullElse(f.getCode(), "Invalid"))).toList()
//        );
//
//        rejectedAudit();
//        return ResponseEntity.badRequest().body(result);
//    }
//
//    @ExceptionHandler({HttpMessageNotReadableException.class, ConstraintViolationException.class,
//            MethodArgumentTypeMismatchException.class, MissingRequestHeaderException.class})
//    public ResponseEntity<?> malformed(Exception e) {
//        return iam(IamException.badRequest("iam invalid reuqest. ", "request format or required header is valid."));
//    }
//
//    @ExceptionHandler(DataIntegrityViolationException.class)
//    public ResponseEntity<?>conflict(Exception e) {
//        return iam(IamException.conflict("iam state conflict. ", "the requested state conflicts with an existing operation."));
//    }
//
//    @ExceptionHandler(Exception.class)
//    public ResponseEntity<?> unexpected(Exception e) {
//        return ResponseEntity.internalServerError().body(body(new IamException(500, "IAM_INTERNAL_ERROR. ", "The request could not be completed.", false),
//                context.correlationId(),
//                context.traceparent().split("-")[1]
//        ));
//    }
//
//    private void rejectedAudit() {
//        try {
//            audit.rejected(null, "REQUEST_REJECTED");
//        } catch (RuntimeException ignored) {
//
//        }
//    }
//
//
//
//
//}
