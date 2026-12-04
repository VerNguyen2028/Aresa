<#import "template.ftl" as layout>
<@layout.registrationLayout displayMessage=false; section>
    <#if section = "header">
        ${msg("confirmLinkIdpTitle")}
    <#elseif section = "form">
        <div class="aresa-broker-actions">
            <form class="aresa-broker-verify" action="${url.loginAction}" method="post">
                <p>Để dùng Google cho email này, hãy xác minh tài khoản Aresa hiện có. Bạn sẽ tiếp tục dùng tài khoản và dữ liệu đã có.</p>
                <button type="submit" id="linkAccount" name="submitAction" value="linkAccount">
                    Xác minh tài khoản để liên kết
                </button>
            </form>
            <div class="aresa-broker-register" hidden>
                <p>Email Google này đã có tài khoản Aresa. Nếu đây là lần đầu dùng Google, hãy chọn đăng ký bằng Google rồi xác minh tài khoản Aresa hiện có.</p>
                <a class="aresa-broker-primary" href="${properties.aresaHome}/register">Đến trang đăng ký</a>
            </div>
            <a class="aresa-broker-back" href="${properties.aresaHome}/login">Quay lại đăng nhập</a>
        </div>
    </#if>
</@layout.registrationLayout>
