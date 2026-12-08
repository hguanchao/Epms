package com.epm.probation.biz.domain;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.epm.common.cache.utils.RedisUtil;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.constant.SysConst;
import com.epm.common.core.utils.DateUtil;

import java.util.concurrent.TimeUnit;

/**
 * 配置编码生成
 *
 * <p>格式：前缀 + 日期 + 4 位日流水，如 {@code MB202611210001}。编码只用于界面展示与沟通，
 * 不参与任何业务判定，因此 Redis 计数器不可用时退化为雪花尾号而不是让保存失败——
 * 配置保存失败一次，HR 要重填整张表单。
 */
public final class ConfigCodeGenerator {

    /**
     * 计数器键前缀，按 前缀 + 日期 分桶
     */
    private static final String CACHE_KEY = SysConst.PROBATION_CACHE_PREFIX + "code:";

    /**
     * 计数器保留天数：只需覆盖当天，多留一天用于跨零点排查
     */
    private static final long TTL_DAYS = 2L;

    private ConfigCodeGenerator() {
    }

    /**
     * 生成配置编码
     *
     * @param prefix 业务前缀，如模板 MB、方案 FA
     * @return 形如 {@code MB202611210001} 的编码
     */
    public static String generate(String prefix) {
        String day = DateUtil.format(DateUtil.now(), DateUtil.PURE_DATE_PATTERN);
        String key = CACHE_KEY + prefix.toLowerCase() + ":" + day;
        Long seq = RedisUtil.incr(key, 1L);
        if (seq == null) {
            String id = IdWorker.getIdStr();
            return prefix + day + id.substring(id.length() - IntConst.SIX);
        }
        if (Long.valueOf(1L).equals(seq)) {
            RedisUtil.expire(key, TTL_DAYS, TimeUnit.DAYS);
        }
        return prefix + day + String.format("%04d", seq);
    }
}
