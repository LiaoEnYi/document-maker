package com.guang.documentmaker.annotation;

import java.lang.annotation.*;

/**
 * @Author L.
 * @Date 2026/5/12 11:42
 * @Description TODO
 * @Version 1.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AgentExecute {
    /**
     * 智能体名称
     */
    String value();

    /**
     * 智能体描述
     */
    String description() default "";
}
