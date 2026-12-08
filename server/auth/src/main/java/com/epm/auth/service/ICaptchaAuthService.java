package com.epm.auth.service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

public interface ICaptchaAuthService {

    /**
     * 认证管理-获取图形验证码
     *
     * @param request 当前请求
     * @return 验证码图片 base64
     */
    Map<String, String> graphicsCaptcha(HttpServletRequest request);

    /**
     * 认证管理-校验图形验证码
     *
     * <p>登录入口统一调用：所有授权类型都必须过验证码，只在某一种授权类型里校验，
     * 攻击者换一个 grantType 就绕开了。
     *
     * @param request 当前请求
     */
    void verifyGraphicsCaptcha(HttpServletRequest request);

    /**
     * 认证管理-发送手机验证码
     *
     * @param request 当前请求
     * @return 空集合，验证码仅经短信下发，不随响应返回
     */
    Map<String, String> sendPhoneCaptcha(HttpServletRequest request);
}
