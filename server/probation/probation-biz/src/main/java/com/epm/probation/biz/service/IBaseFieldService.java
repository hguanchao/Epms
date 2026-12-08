package com.epm.probation.biz.service;

import com.epm.probation.api.dto.open.BaseFieldSyncDTO;
import com.epm.probation.api.vo.BaseFieldSyncVO;
import com.epm.probation.api.vo.BaseFieldVO;

import java.util.List;
import java.util.Map;

/**
 * 基座表单字段字典服务
 *
 * <p>字段由基座维护，本系统只读：写入只有同步入口 {@link #sync}，没有人工新增/编辑。
 * 页面下拉与方案保存校验都从这里取。
 */
public interface IBaseFieldService {

    /**
     * 全量同步字段字典
     *
     * <p>报文即快照：逐条 upsert 后，未出现在报文里的既有字段置为停用而不删除——
     * 历史方案的 {@code ep_scheme_value_map.base_field_key} 还引用着它，物理删除会让
     * 已发布方案的传值定义失去字段名。
     *
     * @param dto 同步报文
     * @return 同步结果
     */
    BaseFieldSyncVO sync(BaseFieldSyncDTO dto);

    /**
     * 查询启用状态的字段
     *
     * @return 字段列表，按排序号升序
     */
    List<BaseFieldVO> listEnabled();

    /**
     * 启用字段的标识到名称映射
     *
     * <p>方案保存时的存在性校验用；返回空映射表示字典尚未同步（QD-26），此时调用方跳过校验。
     *
     * @return 字段标识到名称
     */
    Map<String, String> enabledNameMap();
}
