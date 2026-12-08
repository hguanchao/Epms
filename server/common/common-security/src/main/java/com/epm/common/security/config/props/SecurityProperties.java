package com.epm.common.security.config.props;

import com.epm.common.core.utils.StrUtil;
import com.epm.common.security.constant.AuthConst;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * Security属性配置类
 */
@Slf4j
@Data
@ConfigurationProperties(prefix = "epm.security")
public class SecurityProperties {

    /**
     * 认证请求头名称
     */
    private String tokenHeader = "Authorization";

    /**
     * Token头前缀
     */
    private String tokenPrefix = "Bearer";

    /**
     * Token有效期(秒)
     */
    private Long tokenTimeout = 3600L;

    /**
     * Token刷新时间(秒)
     */
    private Long refreshTimeout = 86400L;

    /**
     * 是否自动续签Token
     */
    private boolean isAutoRenew = true;

    /**
     * 令牌剩余有效期低于该值时自动续签（秒），须小于 token-timeout
     */
    private Long renewThreshold = 600L;

    /**
     * 登录连续失败达到该次数后锁定账号，调整需安全评审
     */
    private Integer maxFailCount = 5;

    /**
     * 登录失败锁定时长（秒），调整需安全评审
     */
    private Long lockDuration = 900L;

    /**
     * 令牌加密密钥（AES-GCM 只接受 16/24/32 字节）
     *
     * <p>不设代码内默认值：默认密钥等于把密钥公开在版本库，一旦忘记注入环境变量，
     * 所有环境就共用一把谁都能算出来的密钥。必须由配置中心或环境变量提供。
     */
    private String secretKey;

    /**
     * 服务间内部接口令牌
     *
     * <p>网关已挡住外部对 {@code /internal/**} 的访问，这里是第二道防线：
     * 服务端口被直接访问时，没有该令牌的请求一律拒绝。
     */
    private String internalToken;

    /**
     * 排除的API路径
     */
    private Set<String> excludePath = new HashSet<>();

    /**
     * 启动期初始化：校验必填项并合并默认放行路径
     *
     * <p>密钥长度不符会在运行期首次加密时抛异常，那时接口已经在收流量了；
     * 放在这里启动即失败，问题在发布阶段就暴露。
     *
     * <p>默认放行路径也在这里合并：过滤器每个请求都会取一次 excludePath，
     * 在 getter 里做 addAll 既多一次写操作，也有并发读写下被改坏的风险。
     */
    @PostConstruct
    public void init() {
        if (StrUtil.isBlank(secretKey)) {
            throw new IllegalStateException("epm.security.secret-key 未配置");
        }
        int length = secretKey.getBytes(StandardCharsets.UTF_8).length;
        if (length != 16 && length != 24 && length != 32) {
            throw new IllegalStateException("epm.security.secret-key 长度必须为 16/24/32 字节，当前为 " + length);
        }
        if (AuthConst.DEV_SECRET_KEY.equals(secretKey)) {
            log.warn("当前使用开发默认令牌密钥，生产环境必须通过 EPM_SECRET_KEY 注入独立密钥");
        }
        if (StrUtil.isBlank(internalToken)) {
            // 留空等于内部接口无保护，宁可启动失败也不静默放行
            throw new IllegalStateException("epm.security.internal-token 未配置");
        }
        if (this.excludePath == null) {
            this.excludePath = new HashSet<>();
        }
        this.excludePath.addAll(AuthConst.DEFAULT_EXCLUDE_PATH);
    }

    /**
     * 获取排除的路径列表
     *
     * <p>默认放行项已在启动期合并，这里只读返回。
     *
     * @return 排除的路径列表
     */
    public Set<String> getExcludePath() {
        return this.excludePath;
    }
}
