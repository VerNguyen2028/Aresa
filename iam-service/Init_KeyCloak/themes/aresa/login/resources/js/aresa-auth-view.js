const preference = document.cookie.match(/(?:^|; )aresa_auth_view=([a-z-]+)(?:;|$)/)?.[1];
const adminEntry = preference === "admin";
document.documentElement.classList.toggle("aresa-admin-entry", adminEntry);

function markCurrent(link) {
  link.setAttribute("aria-current", "page");
  link.addEventListener("click", (event) => event.preventDefault());
}

function prepareCompanySignup(form) {
  const fields = document.querySelector(".aresa-company-signup");
  if (!fields) return;

  form.prepend(fields);
  fields.hidden = false;

  const name = fields.querySelector("#signup-company-name");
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
    const email = form.querySelector("#email")?.value.trim() ?? "";
    const draft = {
      email,
      name: name.value.trim(),
      industry: fields.querySelector("#signup-company-industry").value.trim(),
      location: fields.querySelector("#signup-company-address").value.trim(),
      contactPhone: fields.querySelector("#signup-company-phone").value.trim(),
    };
    const bytes = new TextEncoder().encode(JSON.stringify(draft));
    const encoded = btoa(String.fromCharCode(...bytes));
    const secure = location.protocol === "https:" ? "; Secure" : "";
    document.cookie = "aresa_company_signup=" + encoded
      + "; Path=/company/settings; SameSite=Lax; Max-Age=900" + secure;
  }, { capture: true });
}

function decorateAuthForm() {
  const controls = document.querySelector(".aresa-auth-controls");
  const formContainer = document.querySelector("#kc-content-wrapper");
  if (!controls || !formContainer) return;

  const nativeGoogle = document.querySelector("#social-google");
  if (nativeGoogle) nativeGoogle.hidden = true;

  if (adminEntry) {
    const heading = document.querySelector("#kc-page-title");
    if (heading) heading.textContent = "Đăng nhập quản trị";
    const title = document.querySelector(".aresa-story-title");
    if (title) title.textContent = "Không gian quản trị Aresa.";
    const description = document.querySelector(".aresa-story-description");
    if (description) description.textContent = "Quản lý hệ thống và xét duyệt doanh nghiệp trong một không gian dành cho quản trị viên.";
    return;
  }

  const registrationForm = document.querySelector("#kc-register-form");
  const registering = Boolean(registrationForm);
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

  const google = document.createElement("a");
  google.className = "aresa-google-link";
  google.href = controls.dataset.home + "/api/auth/iam/google?entry=" +
    (registering ? (company ? "google-company-register" : "google-register") : "google");
  google.textContent = registering ? "Đăng ký bằng Google" : "Đăng nhập bằng Google";
  controls.append(google);
  formContainer.prepend(controls);
}

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", decorateAuthForm, { once: true });
} else {
  decorateAuthForm();
}
