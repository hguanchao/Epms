package com.epm.auth.controller;

import com.epm.auth.model.dto.LoginDTO;
import com.epm.auth.service.IAuthService;
import com.epm.auth.service.ICaptchaAuthService;
import com.epm.common.core.exception.AuthException;
import com.epm.common.core.http.R;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.security.model.AuthInfo;
import com.epm.common.security.utils.AuthUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@Tag(name = "认证服务", description = "认证服务API接口控制器")
public class AuthController {

    /**
     * 授权类型 → 认证实现
     *
     * <p>由 Spring 按 bean 名注入，等价于一份白名单。不能用 getBean(请求体里的值)：
     * 那等于把「取哪个 bean」的决定权交给调用方，未知名字会抛异常，还能用来探测容器内容。
     */
    private final Map<String, IAuthService> authServices;

    private final ICaptchaAuthService captchaAuthService;

    @PostMapping("/login")
    @Operation(summary = "认证服务-登录", description = "传入账号和密码，所有授权类型均需图形验证码")
    public R<AuthInfo> login(@Valid @RequestBody LoginDTO body, HttpServletRequest request) {
        IAuthService authService = authServices.get(body.getGrantType());
        if (authService == null) {
            throw new AuthException("登录失败，授权类型不正确");
        }
        // 验证码在分发前统一校验：只在某一种授权类型里校验，换个 grantType 就能绕过
        captchaAuthService.verifyGraphicsCaptcha(request);
        return R.data(authService.login(body.getTenantId(), body.getAccount(), body.getPassword()));
    }

    @PostMapping("/logout")
    @Operation(summary = "认证服务-退出登录")
    public R<String> logout(HttpServletRequest request) {
        boolean isSuccess = AuthUtil.logout(request);
        return isSuccess ? R.success("退出成功") : R.fail("退出失败");
    }

    @GetMapping("/{type}/captcha")
    @Operation(summary = "认证服务-获取验证码")
    public R<Map<String, String>> captcha(@PathVariable("type") Integer type, HttpServletRequest request) {
        if (ObjUtil.equals(1, type)) {
            // 图形验证码
            return R.data(captchaAuthService.graphicsCaptcha(request));
        } else {
            // 手机验证码
            return R.data(captchaAuthService.sendPhoneCaptcha(request));
        }
    }
}
