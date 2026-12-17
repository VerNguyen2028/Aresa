const preference = document.cookie.match(/(?:^|; )aresa_auth_view=([a-z-]+)(?:;|$)/)?.[1];
const adminEntry = preference === "admin";
document.documentElement.classList.toggle("aresa-admin-entry", adminEntry);

function markCurrent(link) {
  link.setAttribute("aria-current", "page");
  link.addEventListener("click", (event) => event.preventDefault());
}

const emailShape = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const whitespace = /[\s\u0085]/u;
const newPasswordError = "Tối thiểu 8 ký tự, có cả chữ và số, không chứa khoảng trắng.";

function showFieldError(event, field, message) {
  event.preventDefault();
  event.stopImmediatePropagation();
  field.setCustomValidity(message);
  field.reportValidity();
}

function clearFieldError(field) {
  field.addEventListener("input", () => field.setCustomValidity(""));
}

function setupLoginValidation(form) {
  const identifier = form.querySelector("#username");
  const password = form.querySelector("#password");
  for (const field of [identifier, password].filter(Boolean)) {
    field.required = true;
    clearFieldError(field);
  }

  form.addEventListener("submit", (event) => {
    if (identifier && !identifier.disabled) {
      const value = identifier.value.trim();
      if (!value || whitespace.test(value) || (value.includes("@") && !emailShape.test(value))) {
        showFieldError(event, identifier, "Nhập tên tài khoản hoặc email hợp lệ, không chứa khoảng trắng.");
        return;
      }
      identifier.value = value;
    }
    if (password && !password.value.trim()) {
      showFieldError(event, password, "Vui lòng nhập mật khẩu.");
    }
  }, { capture: true });
}

function setupNewPassword(password, confirmation) {
  if (!password || !confirmation) return;
  password.required = true;
  password.minLength = 8;
  confirmation.required = true;
  clearFieldError(password);
  clearFieldError(confirmation);
  password.addEventListener("input", () => confirmation.setCustomValidity(""));
}

function validateNewPassword(event, password, confirmation) {
  const value = password.value;
  if (value.length < 8 || whitespace.test(value) || !/\p{L}/u.test(value) || !/\p{Nd}/u.test(value)) {
    showFieldError(event, password, newPasswordError);
    return false;
  }
  if (value !== confirmation.value) {
    showFieldError(event, confirmation, "Mật khẩu xác nhận không khớp.");
    return false;
  }
  return true;
}

function simplifySignup(form) {
  const username = form.querySelector("#username");
  const firstName = form.querySelector("#firstName");
  const lastName = form.querySelector("#lastName");
  const email = form.querySelector("#email");
  const password = form.querySelector("#password");
  const confirmation = form.querySelector("#password-confirm");
  if (!firstName || !lastName || !email || !password || !confirmation) return;

  const nameGroup = firstName.closest(".form-group");
  const fullName = document.createElement("input");
  fullName.id = "aresa-full-name";
  fullName.type = "text";
  fullName.className = firstName.className;
  fullName.autocomplete = "name";
  fullName.placeholder = "Nhập họ và tên";
  fullName.value = [firstName.value, lastName.value].filter(Boolean).join(" ");
  fullName.required = true;
  fullName.maxLength = 200;
  firstName.before(fullName);
  const nameLabel = firstName.labels[0];
  nameLabel.htmlFor = fullName.id;
  nameLabel.textContent = "Họ và tên";

  firstName.type = "hidden";
  lastName.type = "hidden";
  lastName.closest(".form-group").hidden = true;
  if (username) {
    username.type = "hidden";
    username.closest(".form-group").hidden = true;
  }

  for (const [source, target] of [[firstName, fullName], [lastName, fullName], [username, email]]) {
    const error = source && document.getElementById("input-error-" + source.id);
    if (error && !(source === username && document.getElementById("input-error-email"))) {
      target.closest(".form-group").append(error);
      target.setAttribute("aria-invalid", "true");
      target.setAttribute("aria-describedby", [target.getAttribute("aria-describedby"), error.id].filter(Boolean).join(" "));
    }
  }

  email.type = "text";
  email.inputMode = "email";
  email.placeholder = "Nhập email";
  password.placeholder = "Nhập mật khẩu";
  confirmation.placeholder = "Nhập lại mật khẩu";
  email.required = true;
  email.maxLength = 255;
  clearFieldError(email);
  setupNewPassword(password, confirmation);

  form.prepend(nameGroup, email.closest(".form-group"),
    password.closest(".form-group"), confirmation.closest(".form-group"));

  fullName.addEventListener("input", () => fullName.setCustomValidity(""));
  form.addEventListener("submit", (event) => {
    const [given, ...family] = fullName.value.trim().split(/\s+/);
    if (!family.length) {
      event.preventDefault();
      event.stopImmediatePropagation();
      fullName.setCustomValidity("Vui lòng nhập đầy đủ họ và tên.");
      fullName.reportValidity();
      return;
    }

    const address = email.value;
    if (whitespace.test(address)) {
      showFieldError(event, email, "Email không được chứa khoảng trắng.");
      return;
    }
    if (!/^[^\s@]+@gmail\.com$/i.test(address)) {
      showFieldError(event, email, "Vui lòng nhập đúng địa chỉ @gmail.com, ví dụ ten@gmail.com.");
      return;
    }
    if (!validateNewPassword(event, password, confirmation)) return;

    // Keycloak keeps its existing account fields and validates the submitted values.
    if (username) username.value = address.toLowerCase();
    firstName.value = given;
    lastName.value = family.join(" ");
  }, { capture: true });
}

function prepareCompanySignup(form) {
  const fields = document.querySelector(".aresa-company-signup");
  if (!fields) return;

  form.prepend(fields);
  fields.hidden = false;

  const name = fields.querySelector("#signup-company-name");
  const industry = fields.querySelector("#signup-company-industry");
  const location = fields.querySelector("#signup-company-address");
  const phone = fields.querySelector("#signup-company-phone");
  const emailField = form.querySelector("#email");
  const draftKey = "aresa_company_registration_draft";
  try {
    const draft = form.querySelector("[id^='input-error-']")
      ? JSON.parse(sessionStorage.getItem(draftKey) ?? "null")
      : null;
    if (draft && draft.email.toLowerCase() === emailField?.value.trim().toLowerCase()) {
      name.value = draft.name;
      industry.value = draft.industry;
      location.value = draft.location;
      phone.value = draft.contactPhone;
    } else {
      sessionStorage.removeItem(draftKey);
    }
  } catch {
    // Browser storage may be unavailable. The form can still be submitted.
  }

  name.addEventListener("input", () => name.setCustomValidity(""));
  form.addEventListener("submit", (event) => {
    if (!name.value.trim()) {
      event.preventDefault();
      event.stopImmediatePropagation();
      name.setCustomValidity("Vui lòng nhập tên doanh nghiệp.");
      name.reportValidity();
      return;
    }

    // Transfer only profile fields to the Aresa settings page on the same local host.
    // IAM credentials stay with the existing Keycloak form.
    const draft = {
      email: emailField?.value.trim() ?? "",
      name: name.value.trim(),
      industry: industry.value.trim(),
      location: location.value.trim(),
      contactPhone: phone.value.trim(),
    };
    try {
      sessionStorage.setItem(draftKey, JSON.stringify(draft));
    } catch {
      // Required registration fields are submitted directly to Keycloak.
    }
    const bytes = new TextEncoder().encode(JSON.stringify(draft));
    const encoded = btoa(String.fromCharCode(...bytes));
    const secure = location.protocol === "https:" ? "; Secure" : "";
    document.cookie = "aresa_company_signup=" + encoded
      + "; Path=/company/settings; SameSite=Lax; Max-Age=900" + secure;
  }, { capture: true });
}

function decorateAuthForm() {
  const loginForm = document.querySelector("#kc-form-login");
  if (loginForm) setupLoginValidation(loginForm);

  const updateForm = document.querySelector("#kc-passwd-update-form");
  if (updateForm) {
    const password = updateForm.querySelector("#password-new");
    const confirmation = updateForm.querySelector("#password-confirm");
    if (password && confirmation) {
      setupNewPassword(password, confirmation);
      updateForm.addEventListener("submit", (event) => validateNewPassword(event, password, confirmation),
        { capture: true });
    }
  }
  const brokerActions = document.querySelector(".aresa-broker-actions");
  if (brokerActions && preference === "google") {
    brokerActions.querySelector(".aresa-broker-verify").hidden = true;
    brokerActions.querySelector(".aresa-broker-register").hidden = false;
  }
  const brokerReauthentication = location.pathname.endsWith("/first-broker-login") &&
    document.querySelector("#kc-form-login");
  if (brokerReauthentication) {
    document.documentElement.classList.add("aresa-broker-reauth");
    const heading = document.querySelector("#kc-page-title");
    if (heading) heading.textContent = "Xác minh tài khoản Aresa";
    const submit = brokerReauthentication.querySelector("#kc-login");
    if (submit) submit.value = "Xác minh và liên kết";
    return;
  }

  const controls = document.querySelector(".aresa-auth-controls");
  const formContainer = document.querySelector("#kc-content-wrapper");
  if (!controls || !formContainer) return;

  const nativeGoogle = document.querySelector("#social-google");
  if (nativeGoogle) {
    nativeGoogle.hidden = true;
    const providers = nativeGoogle.closest("#kc-social-providers");
    if (providers?.querySelectorAll("a[id^='social-']").length === 1) providers.hidden = true;
  }

  if (adminEntry) {
    const heading = document.querySelector("#kc-page-title");
    if (heading) heading.textContent = "Đăng nhập quản trị";
    const usernameLabel = document.querySelector("#kc-form-login label[for='username']");
    if (usernameLabel) usernameLabel.textContent = "Tên tài khoản";
    const title = document.querySelector(".aresa-story-title");
    if (title) title.textContent = "Không gian quản trị Aresa.";
    const description = document.querySelector(".aresa-story-description");
    if (description) description.textContent = "Quản lý hệ thống và xét duyệt doanh nghiệp trong một không gian dành cho quản trị viên.";
    return;
  }

  const registrationForm = document.querySelector("#kc-register-form");
  const registering = Boolean(registrationForm);
  if (registrationForm) simplifySignup(registrationForm);
  const company = preference === "company" || preference === "company-login";
  if (company) {
    if (registrationForm) prepareCompanySignup(registrationForm);

    const title = document.querySelector(".aresa-story-title");
    if (title) title.textContent = "Nền tảng kết nối cho doanh nghiệp hiện đại.";
    const description = document.querySelector(".aresa-story-description");
    if (description) description.textContent = "Xây dựng hồ sơ doanh nghiệp, đăng tuyển và kết nối với ứng viên phù hợp trên Aresa.";
  }
  const entryUrl = (registration, business) => {
    const entry = registration ? (business ? "company" : "register")
      : (business ? "company-login" : "login");
    return controls.dataset.home + "/api/auth/iam/google?entry=" + entry;
  };

  for (const link of controls.querySelectorAll("[data-account]")) {
    const companyLink = link.dataset.account === "company";
    link.href = entryUrl(registering, companyLink);
    if (companyLink === company) markCurrent(link);
  }
  for (const link of controls.querySelectorAll("[data-mode]")) {
    const targetRegistration = link.dataset.mode === "register";
    // Company registration needs a fresh IAM transaction to assign the chosen account type.
    link.href = (!targetRegistration && !company && link.dataset.nativeUrl) ||
      entryUrl(targetRegistration, company);
    if (targetRegistration === registering) markCurrent(link);
  }

  const switchLink = registering && company
    ? document.querySelector('#kc-form-options a[href*="login-actions"]')
    : !registering && document.querySelector("#kc-registration a");
  if (switchLink) switchLink.href = entryUrl(!registering, company);

  if (registering && company) {
    const google = controls.querySelector(".aresa-google-link");
    google.href = controls.dataset.home + "/api/auth/iam/google?entry=google-company-register";
  }
  formContainer.prepend(controls);
}

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", decorateAuthForm, { once: true });
} else {
  decorateAuthForm();
}
