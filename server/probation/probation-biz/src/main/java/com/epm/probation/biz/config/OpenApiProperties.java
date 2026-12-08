package com.epm.probation.biz.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 开放接口配置
 *
 * <p>开放接口供基座等外部系统调用，不走用户会话令牌，靠共享密钥做 HMAC 签名【设计 8.1】。
 * 密钥只放环境变量，不写进配置文件。
 */
@Data
@ConfigurationProperties(prefix = "epm.open-api")
public class OpenApiProperties {

    /**
     * 是否启用开放接口签名校验
     *
     * <p>默认开启。关闭只用于压测或临时排障，关闭期间 /open/** 对网关内网全开放，
     * 上线环境不允许改成 false。
     */
    private boolean enabled = true;

    /**
     * 应用标识，与请求头 X-App-Id 比对
     */
    private String appId;

    /**
     * 签名密钥，生产通过环境变量 EPM_OPEN_APP_SECRET 注入
     */
    private String appSecret;

    /**
     * 时间戳允许偏差（秒），超出即拒绝
     */
    private long timestampWindowSeconds = 300;

    /**
     * nonce 缓存时长（秒），应不小于时间窗，否则窗口内仍可重放
     */
    private long nonceTtlSeconds = 600;

    /**
     * 报文大小上限（字节），字段字典正常只有几十 KB，超过即视为误推
     */
    private long maxBodyBytes = 1024 * 1024L;
}
