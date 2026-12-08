package com.epm.probation.biz.config;

/**
 * nonce 消费器
 *
 * <p>把「防重放存储」从签名过滤器里拆出来，原因有两条：
 * <ul>
 *   <li>过滤器只该关心协议本身（头、时间窗、签名），存储形态与它无关；</li>
 *   <li>{@code RedisUtil.setNx} 把「键已存在」和「Redis 异常」都吞成 {@code false}，
 *       过滤器无法区分「真的重放」和「Redis 挂了」，只能一律拒绝——那会把基座推送
 *       全挡死，还给出误导性的报错。</li>
 * </ul>
 */
@FunctionalInterface
public interface NonceGuard {

    /**
     * 消费一次 nonce
     *
     * @param nonceKey   nonce 唯一键，调用方已拼好应用标识
     * @param ttlSeconds 缓存时长（秒）
     * @return {@code TRUE} 首次出现可放行；{@code FALSE} 已出现过；{@code null} 存储不可用
     */
    Boolean consume(String nonceKey, long ttlSeconds);
}
