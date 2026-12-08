package com.epm.probation.biz.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.epm.common.core.constant.IntConst;
import com.epm.common.core.exception.ServiceException;
import com.epm.probation.api.dto.open.BaseFieldItemDTO;
import com.epm.probation.api.dto.open.BaseFieldSyncDTO;
import com.epm.probation.api.entity.BaseField;
import com.epm.probation.api.vo.BaseFieldSyncVO;
import com.epm.probation.biz.mapper.BaseFieldMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 基座字段字典同步测试
 *
 * <p>核心是三条语义：报文里有且库里没有要新增；有变化才更新；报文里没有的既有字段要停用
 * 而不是删除——历史方案的传值映射还按 {@code field_key} 引用它。
 */
class BaseFieldServiceImplTest {

    private final BaseFieldMapper mapper = mock(BaseFieldMapper.class);

    private final BaseFieldServiceImpl service = new BaseFieldServiceImpl();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        when(mapper.insert(any(BaseField.class))).thenReturn(1);
        when(mapper.updateById(any(BaseField.class))).thenReturn(1);
    }

    @Test
    @DisplayName("库里没有的字段新增入库")
    void sync_newField_inserted() {
        when(mapper.selectList(anyWrapper())).thenReturn(List.of());

        BaseFieldSyncVO result = service.sync(dto(item("regularApplyDate", "转正申请日期", 3)));

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getInserted());
        assertEquals(0, result.getUpdated());
        assertEquals(0, result.getDisabled());
        verify(mapper).insert(any(BaseField.class));
    }

    @Test
    @DisplayName("字段名称有变化时更新并刷新同步时间")
    void sync_changedField_updated() {
        when(mapper.selectList(anyWrapper())).thenReturn(List.of(existing("regularApplyDate", "旧名称", 3, IntConst.ONE)));

        BaseFieldSyncVO result = service.sync(dto(item("regularApplyDate", "转正申请日期", 3)));

        assertEquals(1, result.getUpdated());
        ArgumentCaptor<BaseField> captor = ArgumentCaptor.forClass(BaseField.class);
        verify(mapper).updateById(captor.capture());
        assertEquals("转正申请日期", captor.getValue().getFieldName());
        assertNotNull(captor.getValue().getSyncTime());
    }

    @Test
    @DisplayName("内容完全一致时不落库，避免 update_time 无意义抖动")
    void sync_sameField_unchanged() {
        when(mapper.selectList(anyWrapper())).thenReturn(List.of(existing("regularApplyDate", "转正申请日期", 3, IntConst.ONE)));

        BaseFieldSyncVO result = service.sync(dto(item("regularApplyDate", "转正申请日期", 3)));

        assertEquals(1, result.getUnchanged());
        assertEquals(0, result.getUpdated());
        verify(mapper, never()).updateById(any(BaseField.class));
    }

    @Test
    @DisplayName("报文缺席的既有字段置为停用而不是删除")
    void sync_absentField_disabled() {
        when(mapper.selectList(anyWrapper())).thenReturn(List.of(
                existing("regularApplyDate", "转正申请日期", 3, IntConst.ONE),
                existing("probationScore", "试用期得分", 1, IntConst.ONE),
                existing("legacyField", "已下线字段", 2, IntConst.ONE)));

        BaseFieldSyncVO result = service.sync(dto(
                item("regularApplyDate", "转正申请日期", 3),
                item("probationScore", "试用期得分", 1)));

        assertEquals(1, result.getDisabled());
        ArgumentCaptor<BaseField> captor = ArgumentCaptor.forClass(BaseField.class);
        verify(mapper).updateById(captor.capture());
        assertEquals("legacyField", captor.getValue().getFieldKey());
        assertEquals(0, captor.getValue().getStatus());
    }

    @Test
    @DisplayName("已停用的字段再次缺席时不重复计数")
    void sync_alreadyDisabledField_notCountedAgain() {
        when(mapper.selectList(anyWrapper())).thenReturn(List.of(
                existing("regularApplyDate", "转正申请日期", 3, IntConst.ONE),
                existing("legacyField", "已下线字段", 2, IntConst.ZERO)));

        BaseFieldSyncVO result = service.sync(dto(item("regularApplyDate", "转正申请日期", 3)));

        assertEquals(0, result.getDisabled());
        verify(mapper, never()).updateById(any(BaseField.class));
    }

    @Test
    @DisplayName("空报文被拒绝且不触碰数据库")
    void sync_emptyFields_throws() {
        BaseFieldSyncDTO dto = new BaseFieldSyncDTO();
        dto.setFields(List.of());

        assertThrows(ServiceException.class, () -> service.sync(dto));
        verify(mapper, never()).selectList(anyWrapper());
    }

    @Test
    @DisplayName("数据类型非法被拒绝且不触碰数据库")
    void sync_unknownDataType_throws() {
        assertThrows(ServiceException.class, () -> service.sync(dto(item("regularApplyDate", "转正申请日期", 9))));
        verify(mapper, never()).selectList(anyWrapper());
    }

    /**
     * 匹配任意条件构造器，含 null
     *
     * <p>{@code list()} 无参版本实际传的是 null，用 {@code any(Wrapper.class)} 会漏掉它。
     *
     * @return 条件构造器匹配器
     */
    @SuppressWarnings("unchecked")
    private Wrapper<BaseField> anyWrapper() {
        return any();
    }

    /**
     * 构造同步报文
     *
     * @param items 字段条目
     * @return 同步报文
     */
    private BaseFieldSyncDTO dto(BaseFieldItemDTO... items) {
        BaseFieldSyncDTO dto = new BaseFieldSyncDTO();
        dto.setRequestId("mock-001");
        dto.setFields(List.of(items));
        return dto;
    }

    /**
     * 构造报文字段
     *
     * @param fieldKey  字段标识
     * @param fieldName 字段名称
     * @param dataType  数据类型
     * @return 报文字段
     */
    private BaseFieldItemDTO item(String fieldKey, String fieldName, Integer dataType) {
        BaseFieldItemDTO item = new BaseFieldItemDTO();
        item.setFieldKey(fieldKey);
        item.setFieldName(fieldName);
        item.setDataType(dataType);
        return item;
    }

    /**
     * 构造库内字段
     *
     * @param fieldKey  字段标识
     * @param fieldName 字段名称
     * @param dataType  数据类型
     * @param status    状态
     * @return 库内字段
     */
    private BaseField existing(String fieldKey, String fieldName, Integer dataType, Integer status) {
        BaseField field = new BaseField();
        field.setFieldKey(fieldKey);
        field.setFieldName(fieldName);
        field.setDataType(dataType);
        field.setSortNo(0);
        field.setStatus(status);
        return field;
    }
}
