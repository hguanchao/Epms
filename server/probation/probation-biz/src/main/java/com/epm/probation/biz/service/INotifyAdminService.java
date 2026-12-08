package com.epm.probation.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.epm.probation.api.dto.query.NotifyLogQuery;
import com.epm.probation.api.vo.NotifyLogVO;
import com.epm.probation.biz.adapter.NotifyResult;

/**
 * 通知记录管理（管理端查询与人工重投）
 */
public interface INotifyAdminService {

    /**
     * 分页查询通知日志
     */
    IPage<NotifyLogVO> page(NotifyLogQuery query);

    /**
     * 人工重投
     *
     * @param id 通知日志主键
     * @return 投递结果
     */
    NotifyResult retry(Long id);
}
