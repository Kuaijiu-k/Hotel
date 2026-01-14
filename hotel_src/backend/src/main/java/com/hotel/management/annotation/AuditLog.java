package com.hotel.management.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 审计日志注解
 * 用于标记需要记录审计日志的方法
 */
@Target(ElementType.METHOD) // 作用于方法
@Retention(RetentionPolicy.RUNTIME) // 运行时保留
public @interface AuditLog {

    /**
     * 操作类型
     */
    String operationType() default "";

    /**
     * 操作模块
     */
    String operationModule() default "";

    /**
     * 操作描述
     */
    String operationDesc() default "";

    /**
     * 是否记录请求参数
     */
    boolean recordParams() default true;
}