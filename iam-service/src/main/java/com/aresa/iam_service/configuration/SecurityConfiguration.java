package com.aresa.iam_service.configuration;

import com.aresa.iam_service.service.AppTokenService;
import com.aresa.iam_service.service.AuthCookies;
import com.aresa.iam_service.service.SessionJwtAuthenticationConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;
import java.util.Set;

/**
 * Cookie-based authentication for the ARESA BFF:
 * <ul>
 *   <li>the ARESA_AUTH HttpOnly cookie carries the application JWT (never an Authorization header from the SPA);</li>
 *   <li>each request re-validates the server-side session ({@link SessionJwtAuthenticationConverter});</li>
 *   <li>state-changing requests require a CSRF token (double-submit cookie + X-XSRF-TOKEN header);</li>
 *   <li>CORS with credentials only for {@code iam.trusted-origins}.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfiguration {
    static final String GOOGLE_LOGIN = "/api/v1/auth/google";
    static final String GOOGLE_CALLBACK = "/api/v1/auth/google/callback";
    static final String LOGOUT = "/api/v1/auth/logout";
    static final String CSRF = "/api/v1/auth/csrf";

    /** Endpoints that must work even with a stale/invalid auth cookie, so the cookie is ignored there. */
    private static final Set<String> COOKIE_IGNORED = Set.of(GOOGLE_LOGIN, GOOGLE_CALLBACK, LOGOUT, CSRF);

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, AppTokenService tokens, SessionJwtAuthenticationConverter converter,
                                    AuthCookies cookies, CorsConfigurationSource corsConfigurationSource) throws Exception {
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null); // load eagerly so the XSRF-TOKEN cookie is always (re)issued

        http
                .cors(c -> c.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(cookies.csrfTokenRepository())
                        .csrfTokenRequestHandler(csrfHandler))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(r -> r.disable())
                .formLogin(f -> f.disable())
                .httpBasic(b -> b.disable())
                .logout(l -> l.disable())
                .headers(h -> h.referrerPolicy(Customizer.withDefaults()))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.GET, GOOGLE_LOGIN, GOOGLE_CALLBACK, CSRF).permitAll()
                        .requestMatchers(HttpMethod.POST, LOGOUT).permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/error").permitAll()
                        .requestMatchers("/api/v1/admin/accounts", "/api/v1/admin/accounts/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .bearerTokenResolver(cookieResolver(cookies))
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        .jwt(j -> j.decoder(tokens.decoder()).jwtAuthenticationConverter(converter)))
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
        return http.build();
    }

    static BearerTokenResolver cookieResolver(AuthCookies cookies) {
        return request -> {
            String path = request.getRequestURI().substring(request.getContextPath().length());
            if (COOKIE_IGNORED.contains(path)) {
                return null;
            }
            return cookies.read(request, cookies.authCookieName()).orElse(null);
        };
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(IamProperties props) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(props.list("trusted-origins"));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN", "X-Request-Id", "Idempotency-Key"));
        cors.setAllowCredentials(true);
        cors.setMaxAge(600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }
}
