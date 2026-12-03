<#macro content>
    <#if ["login", "register"]?seq_contains(pageId!"")>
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
        </nav>
    </#if>
</#macro>
