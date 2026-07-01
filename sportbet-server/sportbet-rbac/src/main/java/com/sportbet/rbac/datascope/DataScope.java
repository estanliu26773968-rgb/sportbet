package com.sportbet.rbac.datascope;

import com.sportbet.rbac.domain.enums.ResourceTypeEnum;

import java.lang.annotation.*;

@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DataScope {
    ResourceTypeEnum resource() default ResourceTypeEnum.ALL;
    String userAlias() default "";
    String agentAlias() default "";
}
