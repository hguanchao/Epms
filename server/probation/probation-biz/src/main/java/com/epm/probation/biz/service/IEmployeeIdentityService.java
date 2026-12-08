package com.epm.probation.biz.service;

/**
 * 当前登录人的员工身份
 *
 * <p>环节执行人、本人查询都按「基座员工ID」判定，而登录态里存的是 sys_user。
 * 两者的映射只在登录时做一次（{@code sys_user.oauth_id → AuthUser.empId}），
 * 业务代码统一从这里取，不各自去猜账号口径。
 */
public interface IEmployeeIdentityService {

    /**
     * 当前登录人的基座员工ID
     *
     * <p>取不到时直接抛异常，不做「账号即员工ID」的兜底：账号与员工ID一旦混用，
     * 某些账号会意外匹配到别人的环节，且不会报错。宁可让配置缺失暴露出来。
     *
     * @return 基座员工ID
     */
    String currentEmpId();

    /**
     * 当前登录人姓名，用于流程记录展示
     *
     * @return 昵称，缺失时回退为账号
     */
    String currentEmpName();
}
