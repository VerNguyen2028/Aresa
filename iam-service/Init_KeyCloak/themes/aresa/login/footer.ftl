<#macro content>
    <#local entryPage = ["login", "register"]?seq_contains(pageId!"")>
    <#if entryPage || ["login-idp-link-confirm", "login-idp-link-email", "login-update-profile", "idp-review-user-profile"]?seq_contains(pageId!"")>
        <span class="aresa-mobile-brand" aria-hidden="true">
            <img src="${url.resourcesPath}/img/aresa.svg" alt="" width="36" height="36">
            aresa.
        </span>
        <aside class="aresa-visual" aria-label="Aresa">
            <div class="aresa-visual-brand">
                <img src="${url.resourcesPath}/img/aresa.svg" alt="" width="44" height="44">
                aresa.
            </div>
            <div class="aresa-story">
                <p class="aresa-story-title">Làm việc thông minh hơn, mỗi ngày.</p>
                <p class="aresa-story-description">Tìm công việc bạn yêu thích, kết nối với những người cùng chí hướng và phát triển sự nghiệp cùng Aresa.</p>
                <div class="aresa-story-card">
                    <strong>Một hồ sơ. Nhiều cơ hội.</strong>
                    <span>Kết nối để đi xa hơn</span>
                </div>
            </div>
        </aside>
        <#if (pageId!"") == "register">
            <fieldset class="aresa-company-signup" hidden>
                <legend>Thông tin doanh nghiệp</legend>
                <label for="signup-company-name">Tên doanh nghiệp <span aria-hidden="true">*</span></label>
                <input id="signup-company-name" type="text" autocomplete="organization" maxlength="200" required>
                <label for="signup-company-industry">Lĩnh vực hoạt động</label>
                <input id="signup-company-industry" type="text" maxlength="200">
                <label for="signup-company-address">Địa chỉ doanh nghiệp</label>
                <input id="signup-company-address" type="text" autocomplete="street-address" maxlength="200">
                <label for="signup-company-phone">Số điện thoại liên hệ</label>
                <input id="signup-company-phone" type="tel" autocomplete="tel" maxlength="40">
                <p>Email đăng ký sẽ được điền sẵn làm email liên hệ khi tạo trang doanh nghiệp.</p>
            </fieldset>
        </#if>
        <#if entryPage && !usernameHidden??>
        <nav class="aresa-auth-controls" aria-label="Cổng tài khoản" data-home="${properties.aresaHome}">
            <div class="aresa-account-types" aria-label="Loại tài khoản">
                <a data-account="personal" href="${properties.aresaHome}/login">
                    <span class="aresa-account-icon">
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                            <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>
                        </svg>
                    </span>
                    Cá nhân
                </a>
                <a data-account="company" href="${properties.aresaHome}/login?role=company">
                    <span class="aresa-account-icon">
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                            <path d="M6 22V4a2 2 0 0 1 2-2h8a2 2 0 0 1 2 2v18M6 8H4a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V10a2 2 0 0 0-2-2h-2M10 6h4m-4 4h4m-4 4h4m-4 8v-4h4v4"/>
                        </svg>
                    </span>
                    Doanh nghiệp
                </a>
            </div>
            <#if (realm.registrationAllowed!false)>
                <div class="aresa-mode-tabs" aria-label="Đăng nhập hoặc đăng ký">
                    <a data-mode="login" <#if (pageId!"") == "register">data-native-url="${url.loginUrl}"</#if> href="${properties.aresaHome}/login">Đăng nhập</a>
                    <a data-mode="register" <#if (pageId!"") == "login">data-native-url="${url.registrationUrl}"</#if> href="${properties.aresaHome}/register">Đăng ký</a>
                </div>
            </#if>
            <a class="aresa-google-link" href="${properties.aresaHome}/api/auth/iam/google?entry=<#if (pageId!"") == "register">google-register<#else>google</#if>">
                <svg width="20" height="20" viewBox="0 0 48 48" aria-hidden="true" focusable="false">
                    <path fill="#4285f4" d="M43.61 24.46c0-1.36-.12-2.66-.34-3.92H24v7.42h11.01a9.41 9.41 0 0 1-4.08 6.18v5.14h6.61c3.87-3.57 6.07-8.83 6.07-14.82z"/>
                    <path fill="#34a853" d="M24 44c5.51 0 10.13-1.83 13.51-4.96l-6.61-5.14c-1.83 1.23-4.17 1.96-6.9 1.96-5.33 0-9.85-3.59-11.47-8.43H5.72v5.3A20 20 0 0 0 24 44z"/>
                    <path fill="#fbbc05" d="M12.53 27.43a12 12 0 0 1 0-6.86v-5.3H5.72a20.04 20.04 0 0 0 0 17.46l6.81-5.3z"/>
                    <path fill="#ea4335" d="M24 12.14c3 0 5.67 1.03 7.79 3.05l5.84-5.84A19.23 19.23 0 0 0 24 4 20 20 0 0 0 5.72 15.27l6.81 5.3C14.15 15.73 18.67 12.14 24 12.14z"/>
                </svg>
                <span><#if (pageId!"") == "register">Đăng ký bằng Google<#else>Đăng nhập bằng Google</#if></span>
            </a>
        </nav>
        </#if>
    </#if>
</#macro>
