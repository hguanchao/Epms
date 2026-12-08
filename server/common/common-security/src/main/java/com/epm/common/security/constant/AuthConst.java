package com.epm.common.security.constant;

import com.epm.common.core.utils.CollUtil;

import java.util.Set;

/**
 * 认证常量
 */
public interface AuthConst {

    /**
     * 内部接口令牌请求头
     */
    String INTERNAL_TOKEN_HEADER = "X-Internal-Token";

    /**
     * 开发用令牌密钥，仅用于启动时识别「忘了注入密钥」的情况
     */
    String DEV_SECRET_KEY = "EpmDevSecret2026";

    /**
     * 默认鉴权排除的请求路径
     */
    Set<String> DEFAULT_EXCLUDE_PATH = CollUtil.asSet(
            "/login",
            "/**/captcha",
            // 内部接口由网关挡住外部访问，这里放行是因为服务间调用不带会话令牌。
            // 登记的是具体路径而不是 /internal/**：新增内部接口要显式加一行，避免一条通配把业务接口也放进来。
            // 服务侧还有 InternalTokenFilter 做第二道校验，要求服务间令牌头。
            // Jenkins 结果回传走公开回调：不携带登录令牌，由回调控制器自行做签名校验。
            "/callback/**",
            "/internal/user/auth",
            // 登录页选择租户用，此时还没有会话，标注权限会直接 401。
            "/tenant/list",
            "/actuator/health",
            "/v3/api-docs/**",
            "/error/**"
    );
}
