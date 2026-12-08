package com.epm.auth.service.impl;

import com.epm.auth.service.IAuthService;
import com.epm.auth.service.ICaptchaAuthService;
import com.epm.common.cache.utils.RedisUtil;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.constant.SysConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.common.core.utils.CollUtil;
import com.epm.common.core.utils.NumUtil;
import com.epm.common.core.utils.ObjUtil;
import com.epm.common.core.utils.RegexUtil;
import com.epm.common.core.utils.StrUtil;
import com.epm.common.security.model.AuthInfo;
import com.epm.common.web.utils.WebUtil;
import com.wf.captcha.SpecCaptcha;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 验证码认证
 */
@Slf4j
@Service("captcha")
@RequiredArgsConstructor
public class CaptchaAuthServiceImpl implements IAuthService, ICaptchaAuthService {
    private final PasswordAuthServiceImpl passwordAuthService;

    public static final String CAPTCHA_CODE = "Captcha-Code";
    public static final String MOBILE_PHONE = "Mobile-Phone";
    public static final String PHONE_CAPTCHA_CACHE_KEY = SysConst.AUTH_CACHE_PREFIX + "phoneCaptcha:";
    public static final String GRAPHICS_CAPTCHA_CACHE_KEY = SysConst.AUTH_CACHE_PREFIX + "graphicsCaptcha:";

    /**
     * 同一手机号每小时允许获取的验证码条数
     */
    private static final long PHONE_CAPTCHA_HOURLY_LIMIT = 10L;

    private static final long PHONE_CAPTCHA_LIMIT_SECONDS = 3600L;

    @Override
    public AuthInfo login(String tenantId, String account, String password) {
        // 验证码已在 AuthController 统一校验：放在这里会导致密码方式绕过验证码
        return passwordAuthService.login(tenantId, account, password);
    }

    @Override
    public void verifyGraphicsCaptcha(HttpServletRequest request) {
        String code = request.getHeader(CAPTCHA_CODE);
        String key = GRAPHICS_CAPTCHA_CACHE_KEY + WebUtil.getIp(request);
        if (StrUtil.isBlank(code) || !ObjUtil.equals(code, RedisUtil.get(key))) {
            throw new ServiceException("验证码不正确或已过期");
        }
        // 校验通过后立即作废验证码，防止同一码在有效期内反复提交
        RedisUtil.del(key);
    }

    @Override
    public Map<String, String> sendPhoneCaptcha(HttpServletRequest request) {
        String phone = request.getHeader(MOBILE_PHONE);
        if (StrUtil.isBlank(phone) || !RegexUtil.isPhone(phone)) {
            throw new ServiceException("手机号码格式不正确");
        }
        // 先限流再生成：短信通道有成本，没有频控等于给外部一个短信轰炸入口
        checkPhoneCaptchaLimit(phone);
        String code = StrUtil.toStr(NumUtil.randomInt(6));
        String key = PHONE_CAPTCHA_CACHE_KEY + phone;
        boolean isSuccess = RedisUtil.set(key, code, IntConst.THREE, TimeUnit.MINUTES);
        if (!isSuccess) {
            throw new ServiceException("验证码发送失败");
        }
        // 验证码只经短信通道下发，不从响应体返回，防止取码后冒用
        return Collections.emptyMap();
    }

    @Override
    public Map<String, String> graphicsCaptcha(HttpServletRequest request) {
        try {
            SpecCaptcha specCaptcha = new SpecCaptcha(130, 48, 4);
            String captchaCode = specCaptcha.text().toLowerCase();
            String key = GRAPHICS_CAPTCHA_CACHE_KEY + WebUtil.getIp(request);
            RedisUtil.set(key, captchaCode, IntConst.THREE, TimeUnit.MINUTES);
            return CollUtil.asMap("captcha", specCaptcha.toBase64());
        } catch (Exception e) {
            log.error("Failed to generate captcha: {}", e.getMessage(), e);
            throw new ServiceException("获取验证码失败");
        }
    }

    /**
     * 手机验证码频控
     *
     * <p>用自增计数而不是固定窗口时间戳：计数键首次写入时设置过期，
     * 一小时内的第 N 次请求直接读计数，不需要额外的键。
     *
     * @param phone 手机号
     */
    private void checkPhoneCaptchaLimit(String phone) {
        String limitKey = PHONE_CAPTCHA_CACHE_KEY + "limit:" + phone;
        Long count = RedisUtil.incr(limitKey, 1);
        if (count == null) {
            // 计数不可用时放行：短信通道本身有供应商侧限流，不能因为缓存抖动拒绝用户
            log.warn("Phone captcha limit unavailable, phone={}", phone);
            return;
        }
        if (count == 1L) {
            RedisUtil.expire(limitKey, PHONE_CAPTCHA_LIMIT_SECONDS);
        }
        if (count > PHONE_CAPTCHA_HOURLY_LIMIT) {
            throw new ServiceException("验证码获取过于频繁，请稍后再试");
        }
    }
}
