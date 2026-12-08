package com.epm.probation.api.constant;

/**
 * 考核数据编码常量
 *
 * <p>只放**系统内部生成**、不依赖《考核数据口径》文档的编码。
 * 口径字典里的其余编码由 DHR 导入，代码侧不得硬编码（QD-22）。
 */
public interface MetricCodeConst {

    /**
     * 试用期评估得分：由评估事项汇算得出，不是外部取数
     */
    String ASSESS_SCORE = "ASSESS_SCORE";

    /**
     * 试用期评估得分名称，标准文案与 Prompt 中原样引用
     */
    String ASSESS_SCORE_NAME = "试用期评估得分";
}
