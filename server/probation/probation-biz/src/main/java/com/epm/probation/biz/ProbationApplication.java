package com.epm.probation.biz;

import com.epm.common.core.constant.SysConst;
import com.epm.common.web.annotation.CloudApplication;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 门店员工试用期转正服务启动类
 *
 * <p>本服务承载试用期档案、考核数据、三层配置、评估执行、转正发起与回传、AI 总结。
 * 跑批任务由 XXL-Job 触发，任务入口统一放在 scheduler 包，不与管理端接口混用。
 */
@CloudApplication
@MapperScan("com.epm.probation.biz.mapper")
@EnableFeignClients({SysConst.BASE_PACKAGES})
public class ProbationApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProbationApplication.class, args);
    }
}
