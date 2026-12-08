package com.epm.probation.biz.domain;

import com.epm.probation.api.constant.OpenApiConst;
import com.epm.probation.api.dto.open.BaseFieldItemDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 基座字段字典同步校验测试
 *
 * <p>报文来自外部系统，校验必须做到「一次报全、能定位到第几条」，
 * 所以断言不只看通过与否，还要看错误文案是否带序号。
 */
class BaseFieldSyncCheckerTest {

    @Test
    @DisplayName("合法报文校验通过")
    void check_validItems_returnsEmpty() {
        assertTrue(BaseFieldSyncChecker.check(List.of(item("regularApplyDate", "转正申请日期", 3))).isEmpty());
    }

    @Test
    @DisplayName("空列表被拒绝：全量语义下空报文会停用全部字段")
    void check_emptyItems_rejected() {
        List<String> errors = BaseFieldSyncChecker.check(new ArrayList<>());

        assertEquals(1, errors.size());
        assertTrue(errors.get(0).contains("字段列表不能为空"));
    }

    @Test
    @DisplayName("超出条数上限被拒绝")
    void check_tooManyItems_rejected() {
        List<BaseFieldItemDTO> items = new ArrayList<>();
        for (int i = 0; i <= OpenApiConst.MAX_BASE_FIELD_COUNT; i++) {
            items.add(item("field" + i, "字段" + i, 1));
        }

        List<String> errors = BaseFieldSyncChecker.check(items);

        assertEquals(1, errors.size());
        assertTrue(errors.get(0).contains("单次最多同步"));
    }

    @Test
    @DisplayName("字段标识重复时定位到具体序号")
    void check_duplicateKey_reportsSeq() {
        List<String> errors = BaseFieldSyncChecker.check(List.of(
                item("regularApplyDate", "转正申请日期", 3),
                item("regularApplyDate", "重复的字段", 3)));

        assertEquals(1, errors.size());
        assertTrue(errors.get(0).startsWith("第2条："));
        assertTrue(errors.get(0).contains("字段标识重复"));
    }

    @Test
    @DisplayName("字段标识带空白被拒绝")
    void check_keyWithWhitespace_rejected() {
        List<String> errors = BaseFieldSyncChecker.check(List.of(item("regular ApplyDate", "转正申请日期", 3)));

        assertEquals(1, errors.size());
        assertTrue(errors.get(0).contains("不能包含空白字符"));
    }

    @Test
    @DisplayName("数据类型未定义时给出取值范围")
    void check_unknownDataType_rejected() {
        List<String> errors = BaseFieldSyncChecker.check(List.of(item("regularApplyDate", "转正申请日期", 9)));

        assertEquals(1, errors.size());
        assertTrue(errors.get(0).contains("1数值 2文本 3日期"));
    }

    @Test
    @DisplayName("字段名称超长被拒绝")
    void check_nameTooLong_rejected() {
        List<String> errors = BaseFieldSyncChecker.check(List.of(item("regularApplyDate", "名".repeat(129), 3)));

        assertEquals(1, errors.size());
        assertTrue(errors.get(0).contains("不能超过128个字符"));
    }

    @Test
    @DisplayName("多条问题一次全部返回")
    void check_multipleProblems_collectsAll() {
        BaseFieldItemDTO broken = new BaseFieldItemDTO();
        broken.setFieldKey(" ");
        broken.setFieldName("");
        broken.setDataType(null);

        List<String> errors = BaseFieldSyncChecker.check(List.of(broken));

        assertEquals(3, errors.size());
    }

    /**
     * 构造同步条目
     *
     * @param fieldKey  字段标识
     * @param fieldName 字段名称
     * @param dataType  数据类型
     * @return 同步条目
     */
    private BaseFieldItemDTO item(String fieldKey, String fieldName, Integer dataType) {
        BaseFieldItemDTO item = new BaseFieldItemDTO();
        item.setFieldKey(fieldKey);
        item.setFieldName(fieldName);
        item.setDataType(dataType);
        return item;
    }
}
