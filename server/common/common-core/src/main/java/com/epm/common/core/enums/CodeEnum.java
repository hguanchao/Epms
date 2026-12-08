package com.epm.common.core.enums;

/**
 * 带编码与描述的枚举
 *
 * <p>本项目的字典型枚举统一是「code + desc」两字段，并且每个枚举都手写了一份
 * {@code of(Integer)} 做线性扫描。统一实现本接口后，查表逻辑只留在 {@code EnumUtil} 一处，
 * 枚举自身不再重复实现。
 *
 * @param <C> 编码类型（字典枚举统一为 Integer，允许其他类型是为了兼容后续新增场景）
 */
public interface CodeEnum<C> {

    /**
     * 编码，落库与外部交互使用
     *
     * @return 编码
     */
    C getCode();

    /**
     * 中文描述，仅用于展示
     *
     * @return 描述
     */
    String getDesc();
}
