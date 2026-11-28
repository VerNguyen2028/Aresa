<#macro content>
    <#if (pageId!"") == "login">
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
                <p>Tìm công việc bạn yêu thích, kết nối với những người cùng chí hướng và phát triển sự nghiệp cùng Aresa.</p>
            </div>
        </aside>
    </#if>
</#macro>
