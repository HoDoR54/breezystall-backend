package com.supplychain.common.infrastructure.audit;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Audit {

    String action();

    String resource();

    String description() default "";

    String entityId() default "";
}