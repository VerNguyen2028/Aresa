package com.example.oidcbff.config;

import com.example.oidcbff.domain.AppUser;
import com.example.oidcbff.security.AppRoleExtractor;
import com.example.oidcbff.security.CsrfCookieFilter;
import com.example.oidcbff.security.KeycloakOidcUserService;
import com.example.oidcbff.security.RedisOAuth2AuthorizationRequestRepository;
import com.example.oidcbff.service.AppUserProvisioningService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.SessionManagementConfigurer;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;
import org.springframework.util.StringUtils;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            ClientRegistrationRepository clientRegistrationRepository,
            RedisOAuth2AuthorizationRequestRepository redisAuthRequestRepository,
            KeycloakOidcUserService keycloakOidcUserService,
            AppUserProvisioningService appUserProvisioningService,
            BffProperties bffProperties) throws Exception {

        OAuth2AuthorizationRequestResolver authorizationRequestResolver =
                createAuthorizationRequestResolver(clientRegistrationRepository, bffProperties);

        MediaTypeRequestMatcher jsonMatcher = new MediaTypeRequestMatcher(MediaType.APPLICATION_JSON);
        jsonMatcher.setIgnoredMediaTypes(Set.of(MediaType.ALL));

        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/",
                                "/index.html",
                                "/api/session",
                                "/api/logout",
                                "/api/v1/auth/login",
                                "/internal/ext-authz",
                                "/internal/ext-authz/**",
                                "/error",
                                "/actuator/health",
                                "/actuator/health/**"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                                jsonMatcher)
                )
                .csrf(csrf -> csrf
                        .spa()
                        .csrfTokenRepository(cookieCsrfTokenRepository(bffProperties))
                        .ignoringRequestMatchers("/internal/ext-authz", "/internal/ext-authz/**")
                )
                .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
                .sessionManagement(session -> session
                        .sessionFixation(SessionManagementConfigurer.SessionFixationConfigurer::changeSessionId)
                )
                .oauth2Login(oauth2 -> oauth2
                        .authorizationEndpoint(authorization -> authorization
                                .authorizationRequestResolver(authorizationRequestResolver)
                                .authorizationRequestRepository(redisAuthRequestRepository)
                        )
                        .userInfoEndpoint(userInfo -> userInfo
                                .oidcUserService(keycloakOidcUserService)
                        )
                        .successHandler(oauth2SuccessHandler(appUserProvisioningService))
                        .failureUrl("/login?auth_error=1")
                )
                .logout(logout -> logout
                        .logoutSuccessHandler(oidcLogoutSuccessHandler(clientRegistrationRepository))
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("APP_SESSION", bffProperties.authTx().cookieName(), "XSRF-TOKEN")
                );

        return http.build();
    }

    private static OAuth2AuthorizationRequestResolver createAuthorizationRequestResolver(
            ClientRegistrationRepository clientRegistrationRepository,
            BffProperties bffProperties) {

        DefaultOAuth2AuthorizationRequestResolver withIdpHint = new DefaultOAuth2AuthorizationRequestResolver(
                clientRegistrationRepository,
                OAuth2AuthorizationRequestRedirectFilter.DEFAULT_AUTHORIZATION_REQUEST_BASE_URI);
        String configuredHint = bffProperties.keycloak().idpHint();
        withIdpHint.setAuthorizationRequestCustomizer(builder -> {
            OAuth2AuthorizationRequestCustomizers.withPkce().accept(builder);
            if (StringUtils.hasText(configuredHint)) {
                builder.additionalParameters(params -> params.put("kc_idp_hint", configuredHint));
            }
        });

        DefaultOAuth2AuthorizationRequestResolver plainResolver = new DefaultOAuth2AuthorizationRequestResolver(
                clientRegistrationRepository,
                OAuth2AuthorizationRequestRedirectFilter.DEFAULT_AUTHORIZATION_REQUEST_BASE_URI);
        plainResolver.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());

        return new OAuth2AuthorizationRequestResolver() {
            @Override
            public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
                OAuth2AuthorizationRequestResolver delegate = selectDelegate(request);
                return attachEntryAttributes(delegate.resolve(request), request);
            }

            @Override
            public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String clientRegistrationId) {
                OAuth2AuthorizationRequestResolver delegate = selectDelegate(request);
                return attachEntryAttributes(delegate.resolve(request, clientRegistrationId), request);
            }

            private OAuth2AuthorizationRequestResolver selectDelegate(HttpServletRequest request) {
                String idp = request.getParameter("idp");
                return "none".equalsIgnoreCase(idp) ? plainResolver : withIdpHint;
            }
        };
    }

    private static OAuth2AuthorizationRequest attachEntryAttributes(
            OAuth2AuthorizationRequest resolved,
            HttpServletRequest request) {
        if (resolved == null) {
            return null;
        }
        String entry = sanitizeEntry(request.getParameter("entry"));
        String next = sanitizeNext(request.getParameter("next"));
        if (!StringUtils.hasText(entry) && !StringUtils.hasText(next)) {
            return resolved;
        }
        return OAuth2AuthorizationRequest.from(resolved)
                .attributes(attrs -> {
                    if (StringUtils.hasText(entry)) {
                        attrs.put("aresa_entry", entry);
                    }
                    if (StringUtils.hasText(next)) {
                        attrs.put("aresa_next", next);
                    }
                })
                .build();
    }

    private static AuthenticationSuccessHandler oauth2SuccessHandler(
            AppUserProvisioningService appUserProvisioningService) {
        RedirectStrategy redirectStrategy = new DefaultRedirectStrategy();
        return (request, response, authentication) -> {
            Object entryAttr = request.getAttribute("aresa_entry");
            Object nextAttr = request.getAttribute("aresa_next");
            String entry = entryAttr instanceof String s ? s : "";
            String next = nextAttr instanceof String s ? sanitizeNext(s) : null;

            boolean companyEntry = "company".equals(entry) || "google-company-register".equals(entry);
            Optional<AppUser> appUserOpt = Optional.empty();
            if (authentication.getPrincipal() instanceof OidcUser oidcUser) {
                if (companyEntry) {
                    appUserOpt = appUserProvisioningService.promoteToCompanyBySub(oidcUser.getSubject());
                }
                if (appUserOpt.isEmpty()) {
                    appUserOpt = appUserProvisioningService.findByKeycloakSub(oidcUser.getSubject());
                }
            }

            List<String> appRoles = AppRoleExtractor.extractAppRoles(authentication, appUserOpt.orElse(null));
            String target;
            if (appRoles.contains("ADMIN")) {
                target = (next != null && (next.equals("/admin") || next.startsWith("/admin/")))
                        ? next
                        : "/admin";
            } else if (companyEntry) {
                target = (next != null && next.startsWith("/company"))
                        ? next
                        : "/company/settings";
            } else if (appRoles.contains("COMPANY")) {
                target = (next != null && next.startsWith("/company"))
                        ? next
                        : "/company/jobs";
            } else {
                boolean disallowedForMember = next != null
                        && (next.startsWith("/company") || next.equals("/admin") || next.startsWith("/admin/"));
                target = (next != null && !disallowedForMember) ? next : "/feed";
            }
            redirectStrategy.sendRedirect(request, response, target);
        };
    }

    private static String sanitizeEntry(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String normalized = raw.trim().toLowerCase();
        return switch (normalized) {
            case "company",
                    "company-login",
                    "admin",
                    "register",
                    "login",
                    "google",
                    "google-register",
                    "google-company-register" -> normalized;
            default -> null;
        };
    }

    private static String sanitizeNext(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String trimmed = raw.trim();
        if (!trimmed.startsWith("/") || trimmed.startsWith("//") || trimmed.startsWith("/\\")) {
            return null;
        }
        return trimmed;
    }

    private CookieCsrfTokenRepository cookieCsrfTokenRepository(BffProperties bffProperties) {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookieCustomizer(cookie -> cookie
                .sameSite(bffProperties.cookie().sameSite())
                .secure(bffProperties.cookie().secure())
                .path("/"));
        return repository;
    }

    private LogoutSuccessHandler oidcLogoutSuccessHandler(
            ClientRegistrationRepository clientRegistrationRepository) {
        OidcClientInitiatedLogoutSuccessHandler logoutSuccessHandler =
                new OidcClientInitiatedLogoutSuccessHandler(clientRegistrationRepository);
        logoutSuccessHandler.setPostLogoutRedirectUri("{baseUrl}/");
        return logoutSuccessHandler;
    }
}
