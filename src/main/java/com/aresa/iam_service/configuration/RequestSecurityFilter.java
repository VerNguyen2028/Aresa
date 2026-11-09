//package com.aresa.iam_service.configuration;
//
//import com.aresa.iam_service.exception.ApiErrorHandler;
//import com.aresa.iam_service.exception.IamException;
//import org.springframework.web.filter.OncePerRequestFilter;
//import org.springframework.stereotype.Component;
//import org.springframework.core.annotation.Order;
//import org.springframework.core.Ordered;
//
//import org.springframework.web.servlet.support.RequestContext;
//import tools.jackson.databind.ObjectMapper;
//import java.io.IOException;
//import java.util.UUID;
//import java.util.Set;
//import java.util.concurrent.ConcurrentHashMap;
//
//import jakarta.servlet.http.HttpServletRequest;
//import jakarta.servlet.http.HttpServletResponse;
//import jakarta.servlet.FilterChain;
//import jakarta.servlet.ServletException;
//
//@Component
//@Order(Ordered.HIGHEST_PRECEDENCE)
//public class RequestSecurityFilter extends OncePerRequestFilter {
//    private final IamProperties props;
//    private final ObjectMapper json;
//
//    private record Bucket(long window, int count) {
//    }
//
//    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
//
//    public RequestSecurityFilter(IamProperties props, ObjectMapper json) {
//        this.props = props;
//        this.json = json;
//    }
//
////    @Override
////    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
////        String supplied = request.getHeader("X-Request-Id");
////        String id = (supplied != null && supplied.matches("[A-Za-z0-9_.:-]{1,128}")) ? supplied : UUID.randomUUID().toString();
////        String trace = RequestContext.newTrace();
////
////        request.setAttribute("iam.correlationId", id);
////        request.setAttribute("iam.traceparent", trace);
////
////        response.setHeader("X-Request-Id", id);
////        response.setHeader("Cache-Control", "no-store");
////        response.setHeader("Pragma", "no-cache");
////
////        try {
////            if (request.getRequestURI().startsWith("api/v1")) {
////                if (request.getContentLengthLong() > 65_536) {
////                    throw new IamException(413, "iam request too lagre. ", "request body exceeds the limit.", false);
////                }
////                String origin = request.getHeader("Origin");
////                boolean mutation = !Set.of("GET", "HEAD", "OPTIONS").contains(request.getMethod());
////                boolean bearer = (request.getHeader("Authorization") != null) && request.getHeader("Authorization").startsWith("Bearer ");
////                if (origin != null && !props.list("trusted_origins").contains(origin)) {
////                    throw IamException.forbidden("iam origin denied. ", "origin is not allowed.");
////                }
////                if (mutation && !bearer && origin == null) {
////                    throw IamException.forbidden("iam origin required. ", "a trusted origin is required.");
////                }
////                if (mutation) {
////                    limit(request.getRemoteAddr());
////                }
////            }
////            chain.doFilter(request, response);
////        } catch (IamException e) {
////            response.setStatus(e.status());
////            response.setContentType("application/json");
////            if (e.status() == 429) {
////                response.setHeader("Retry After", "60");
////            }
////            json.writeValue(response.getOutputStream(), ApiErrorHandler.body(e, id, trace.split("-")[1]));
////        }
////    }
//
////    private void limit(String address) {
////        long minute = System.currentTimeMillis() / 60_000;
////        if (buckets.size() > 10_000) {
////            buckets.entrySet().removeIf(e -> e.getValue.window() < minute);
////        }
////        if (buckets.size() > 10_000 && !buckets.containsKey(address)) {
////            throw new IamException(429, "iam request limited. ", "try again later", true);
////        }
//
//        Bucket b = buckets.compute(
//                address,
//                (k, old) -> old == null || old.window() != minute ?
//                        new Bucket(minute, 1) : new Bucket(minute, old.count() + 1)
//        );
//
//        if(b.count() > props.number("requests-per-minute", 60)) {
//            throw new IamException(429, "iam request limited. ", "try again later.", true);
//        }
//    }
//}
//
//
