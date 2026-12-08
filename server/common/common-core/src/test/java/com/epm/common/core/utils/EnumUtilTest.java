package com.epm.common.core.utils;

import com.epm.common.core.enums.CodeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * 枚举查找测试
 *
 * <p>36 个枚举的 {@code of()} 都委托到这里，方法语义一旦变化影响面是整个业务层。
 */
class EnumUtilTest {

    /**
     * 测试用枚举：取值为空、正常、以及一个重复取值的场景
     */
    private enum Sample implements CodeEnum<Integer> {

        FIRST(1, "第一"),

        SECOND(2, "第二"),

        DUPLICATE(1, "重复取值");

        private final Integer code;

        private final String desc;

        Sample(Integer code, String desc) {
            this.code = code;
            this.desc = desc;
        }

        @Override
        public Integer getCode() {
            return code;
        }

        @Override
        public String getDesc() {
            return desc;
        }
    }

    @Test
    @DisplayName("按编码查到对应枚举")
    void of_existingCode_returnsConstant() {
        assertSame(Sample.SECOND, EnumUtil.of(Sample.class, 2));
    }

    @Test
    @DisplayName("编码为空或未定义时返回空，不抛异常")
    void of_unknownOrNullCode_returnsNull() {
        assertNull(EnumUtil.of(Sample.class, null));
        assertNull(EnumUtil.of(Sample.class, 99));
        assertNull(EnumUtil.of(null, 1));
    }

    @Test
    @DisplayName("重复编码取声明顺序里的第一个，与原 findFirst 语义一致")
    void of_duplicateCode_keepsFirst() {
        assertSame(Sample.FIRST, EnumUtil.of(Sample.class, 1));
    }

    @Test
    @DisplayName("重复调用命中同一索引，结果稳定")
    void of_repeatedCalls_stayStable() {
        for (int i = 0; i < 100; i++) {
            assertSame(Sample.SECOND, EnumUtil.of(Sample.class, 2));
        }
    }

    @Test
    @DisplayName("按编码取描述，枚举不存在时返回空")
    void desc_byCode_returnsDescription() {
        assertEquals("第二", EnumUtil.desc(Sample.class, 2));
        assertNull(EnumUtil.desc(Sample.class, 99));
    }

    @Test
    @DisplayName("按枚举实例取描述，入参为空时返回空")
    void desc_byInstance_handlesNull() {
        assertEquals("第一", EnumUtil.desc(Sample.FIRST));
        assertNull(EnumUtil.desc((Sample) null));
    }
}
