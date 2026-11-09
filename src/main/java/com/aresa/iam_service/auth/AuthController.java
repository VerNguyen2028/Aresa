package com.aresa.iam_service.auth;

import org.springframework.context.annotation.Profile;

import com.aresa.iam_service.exception.IamException;
import com.aresa.iam_service.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import java.util.Map;


@RestController
//@Profile("!no-db")
@RequestMapping("/api/v1")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
//        this.reauth = reauth;
//        this.access = access;
    }

//    public record AuthorizationRequest(@NotBlank @Pattern(regexp = "LOGIN|REGISTER") String intent,
//                                       @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String codeChallenge,
//                                       @NotBlank @Size(max = 2048) String redirectUri,
//                                       @Size(max = 128) String providerAlias) {
//    }

    public record AuthorizationRequest(@NotBlank @Pattern(regexp = "LOGIN|REGISTER") String intent,
                                       @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]") String codeVerifier,
                                       @NotBlank @Size(max=2048) String redirectUri,
                                       @Size(max = 128) String providerAlias) {}

    public record LoginRequest(@NotBlank @Size(max = 8192) String authorizationCode,
                               @NotBlank @Pattern(regexp = "[A-Za-z0-9._~-]{43,128}") String codeVerifier,
                               @NotBlank @Size(max = 256) String state,
                               @NotBlank @Size(max = 2048) String redirectUri) {
        @Override
        public String toString() {
            return "Login Request[reacted]";
        }
    }

    public record OAuthRegistrationRequest(@NotBlank @Size(max = 128) String policyVersion,
                                           @NotNull @AssertTrue Boolean accepted) {
    }

    public record ReauthRequest(
            @NotBlank @Pattern(regexp = "PASSWORD_CHANGE|EMAIL_CHANGE|DEACTIVATE|ERASE") String purpose,
            @NotBlank @Pattern(regexp = "[1-9][0-9]{0,18}") String targetVersion,
            @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String codeChallenge,
            @NotBlank @Size(max = 2048) String redirectUri,
            @Email @Size(max = 320) String newEmail) {
    }

    public record ReauthCompleteRequest(@NotBlank String flowId,
                                        @NotBlank @Size(max = 8192) String authorizationCode,
                                        @NotBlank @Pattern(regexp = "[A-Za-z0-9._~-]{43,128}") String codeverifier,
                                        @NotBlank @Size(max = 256) String state) {

        @Override
        public String toString() {
            return "ReauthCompleteRequest[reacted]";
        }
    }

//    @PostMapping("/auth/authorization")
//    public Map<String, Object> authorization(@Valid @RequestBody AuthorizationRequest body, HttpServletRequest request, HttpServletResponse response) {
//        return auth.authorize(body.intent(), body.codeChallenge(), body.redirectUri(), body.providerAlias(), request, response);
//    }

    @PostMapping("/auth/authorization")
    public Map<String, Object> authorization(@Valid @RequestBody AuthorizationRequest body, HttpServletRequest request, HttpServletResponse response) {
        return auth.authorize(body.intent(), body.codeVerifier(), body.redirectUri(), body.providerAlias(), request, response);
    }
}

//    @PostMapping("/auth/login")
//    public Map<String, Object> login(@Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
//        return auth.login(body.authorizationCode(), body.codeVerifier(), body.state(), body.redirectURI(), request, response);
//    }
//
//    @PostMapping("/auth/refresh")
//    public Map<String, Object> refresh(HttpServletRequest request, HttpServletResponse response) {
//        return auth.refresh(request, response);
//    }
//
//    @PostMapping("/auth/oauth-registration")
//    @ResponseStatus(HttpStatus.CREATED)
//    public Map<String, Object> register(@AuthenticationPrincipal Jwt jwt, @RequestHeader("Idempotency-Key") String key,
//                                        @Valid @RequestBody OAuthRegistrationRequest body,
//                                        HttpServletRequest request,
//                                        HttpServletResponse response) {
//        return auth.oauthRegistration(jwt, body.policyVersion(), body.accepted(), key, request, response);
//    }
//
//    @PostMapping("me/reauth")
//    @ResponseStatus(HttpStatus.CREATED)
//    public Map<String, Object> reauth(@AuthenticationPrincipal Jwt jwt,
//                                      @Valid @RequestBody ReauthRequest body,
//                                      HttpServletRequest request,
//                                      HttpServletResponse response) {
//        return reauth.start(access.require(jwt, "REAUTH"),
//                            body.purpose(),
//                            version(body.targetVersion()),
//                            body.codeChallenge(),
//                            body.redirectUri(),
//                            body.newEmail(), request, response);
//    }
//
//    @PostMapping("/me/reauth/complete")
//    public Map<String, Object> complete(@AuthenticationPrincipal Jwt jwt,
//                                        @Valid @RequestBody ReauthCompleteRequest body,
//                                        HttpServletRequest request,
//                                        HttpServletResponse response) {
//        return reauth.complete(access.require(jwt, "REAUTH"),
//                               body.flowId(),
//                               body.authorizationCode(),
//                               body.codeVerifier(),
//                               body.state(), request, response);
//    }
//
//    private static final long version(String value) {
//        try {
//            return Long.parseLong(value);
//        } catch (NumberFormatException e) {
//            throw IamException.badRequest("IAM_VERSION_INVALID", "Version is outside supported range");
//        }
//    }
//}
