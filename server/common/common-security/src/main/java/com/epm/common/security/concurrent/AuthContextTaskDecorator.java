package com.epm.common.security.concurrent;

import com.epm.common.security.model.AuthUser;
import com.epm.common.security.utils.AuthUtil;
import org.springframework.core.task.TaskDecorator;

/**
 * 会话传递装饰器
 *
 * <p>线程池里的任务没有请求上下文，但数据范围、数据权限、审计填充都要按「谁发起的」算。
 * 用 {@link TaskDecorator} 而不是在每个提交处手写 bind/finally unbind：
 * 装饰在提交线程执行，能直接拿到发起人会话；执行完自动解绑，不会把会话带给下一个复用该线程的任务。
 *
 * <p>只对配置了该装饰器的线程池生效，不要挂到全局。
 */
public class AuthContextTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable runnable) {
        // decorate 由提交线程调用，此时请求上下文尚未销毁
        AuthUser operator = AuthUtil.getUser();
        return () -> {
            AuthUtil.bind(operator);
            try {
                runnable.run();
            } finally {
                AuthUtil.unbind();
            }
        };
    }
}
