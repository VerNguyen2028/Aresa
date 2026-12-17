package com.aresa.keycloak;

import java.util.List;
import java.util.regex.Pattern;
import org.keycloak.Config;
import org.keycloak.authentication.FormAction;
import org.keycloak.authentication.FormActionFactory;
import org.keycloak.authentication.FormContext;
import org.keycloak.authentication.ValidationContext;
import org.keycloak.events.Errors;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.AuthenticationExecutionModel.Requirement;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.utils.FormMessage;
import org.keycloak.provider.ProviderConfigProperty;

public final class GmailRegistrationAction implements FormAction, FormActionFactory {
    public static final String ID = "aresa-gmail-registration";
    private static final Pattern GMAIL = Pattern.compile("[^\\s@]+@gmail\\.com",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CHARACTER_CLASS);

    private static final Pattern WHITESPACE = Pattern.compile("[\\s\\uFEFF]", Pattern.UNICODE_CHARACTER_CLASS);

    @Override
    public void validate(ValidationContext context) {
        var fields = context.getHttpRequest().getDecodedFormParameters();
        String email = fields.getFirst("email");
        boolean containsWhitespace = email != null && WHITESPACE.matcher(email).find();
        if (containsWhitespace || email == null || !GMAIL.matcher(email).matches()) {
            String message = containsWhitespace ? "invalidRegistrationEmailWhitespace" : "invalidRegistrationGmail";
            context.error(Errors.INVALID_EMAIL);
            context.validationError(fields, List.of(new FormMessage("email", message)));
            return;
        }
        context.success();
    }

    @Override public String getId() { return ID; }
    @Override public String getDisplayType() { return "Aresa Gmail registration"; }
    @Override public String getHelpText() { return "Requires a gmail.com address on the registration form."; }
    @Override public String getReferenceCategory() { return null; }
    @Override public Requirement[] getRequirementChoices() { return REQUIREMENT_CHOICES; }
    @Override public List<ProviderConfigProperty> getConfigProperties() { return List.of(); }
    @Override public boolean isConfigurable() { return false; }
    @Override public boolean isUserSetupAllowed() { return false; }
    @Override public boolean requiresUser() { return false; }
    @Override public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) { return true; }
    @Override public FormAction create(KeycloakSession session) { return this; }
    @Override public void buildPage(FormContext context, LoginFormsProvider form) {}
    @Override public void success(FormContext context) {}
    @Override public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) {}
    @Override public void init(Config.Scope config) {}
    @Override public void postInit(KeycloakSessionFactory factory) {}
    @Override public void close() {}
}
