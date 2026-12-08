package com.epm.probation.biz.service;

import com.epm.common.core.exception.ServiceException;

/**
 * 导出任务并发超限（错误码 60001）
 */
public class ExportLimitException extends ServiceException {

    public ExportLimitException(String message) {
        super(message);
    }
}
