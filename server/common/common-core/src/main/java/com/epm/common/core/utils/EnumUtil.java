package com.epm.common.core.utils;

import com.epm.common.core.enums.CodeEnum;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 枚举工具类
 *
 * <p>按 code 查枚举是高频操作：列表渲染、导出逐行转描述、SQL 结果转枚举。
 * 原先每个枚举都用 {@code Arrays.stream(values())} 线性扫描，一次列表就是成百上千次数组遍历；
 * 这里按枚举类型缓存 code 索引，查找降为一次哈希。
 *
 * <p>注解驱动的枚举（{@code @EnumValue}）不受影响：本类只负责 code → 常量 的查找，
 * 落库映射仍由 MyBatis-Plus 处理。
 */
public final class EnumUtil {

    /**
     * 枚举类型 → code 索引
     *
     * <p>枚举常量在类初始化后不再变化，缓存无需失效；类数量有限，不存在无界增长。
     */
    private static final Map<Class<?>, Map<Object, Enum<?>>> CODE_INDEX = new ConcurrentHashMap<>();

    private EnumUtil() {
    }

    /**
     * 按编码查枚举
     *
     * @param type 枚举类型
     * @param code 编码
     * @param <E>  枚举类型
     * @param <C>  编码类型
     * @return 对应枚举；编码为空或未定义时返回 null，由调用方决定是否报错
     */
    public static <E extends Enum<E> & CodeEnum<C>, C> E of(Class<E> type, C code) {
        if (type == null || code == null) {
            return null;
        }
        Enum<?> hit = CODE_INDEX.computeIfAbsent(type, EnumUtil::indexByCode).get(code);
        return type.cast(hit);
    }

    /**
     * 按编码取描述
     *
     * <p>展示层的常见组合「code → 枚举 → desc」收成一次调用，省掉调用方判空。
     *
     * @param type 枚举类型
     * @param code 编码
     * @param <E>  枚举类型
     * @param <C>  编码类型
     * @return 描述；编码为空或未定义时返回 null
     */
    public static <E extends Enum<E> & CodeEnum<C>, C> String desc(Class<E> type, C code) {
        E value = of(type, code);
        return value == null ? null : value.getDesc();
    }

    /**
     * 取枚举实例的描述
     *
     * <p>调用方已经拿到枚举时的空安全取值，替代各服务里重复的
     * {@code value == null ? null : value.getDesc()} 与额外的 desc 辅助方法。
     *
     * @param value 枚举实例，允许为 null
     * @param <E>   枚举类型
     * @return 描述；入参为 null 时返回 null
     */
    public static <E extends Enum<E> & CodeEnum<?>> String desc(E value) {
        return value == null ? null : value.getDesc();
    }

    /**
     * 建立 code 索引
     *
     * <p>重复 code 保留声明顺序里的第一个，与原实现 {@code findFirst()} 的语义保持一致。
     *
     * @param type 枚举类型
     * @return code → 常量
     */
    private static Map<Object, Enum<?>> indexByCode(Class<?> type) {
        Object[] constants = type.getEnumConstants();
        // 枚举类还在静态初始化中时拿不到常量，返回空索引而不是抛空指针
        if (constants == null) {
            return Map.of();
        }
        Map<Object, Enum<?>> index = new HashMap<>(constants.length);
        for (Object constant : constants) {
            CodeEnum<?> item = (CodeEnum<?>) constant;
            index.putIfAbsent(item.getCode(), (Enum<?>) constant);
        }
        return index;
    }
}
