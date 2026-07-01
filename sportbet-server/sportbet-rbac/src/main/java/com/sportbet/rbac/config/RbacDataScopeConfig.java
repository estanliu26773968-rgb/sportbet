package com.sportbet.rbac.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.sportbet.rbac.datascope.DataScopeInnerInterceptor;
import com.sportbet.rbac.datascope.DataScopeSqlBuilder;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RbacDataScopeConfig {

    private final MybatisPlusInterceptor mybatisPlusInterceptor;
    private final DataScopeSqlBuilder dataScopeSqlBuilder;

    public RbacDataScopeConfig(MybatisPlusInterceptor mybatisPlusInterceptor, DataScopeSqlBuilder dataScopeSqlBuilder) {
        this.mybatisPlusInterceptor = mybatisPlusInterceptor;
        this.dataScopeSqlBuilder = dataScopeSqlBuilder;
    }

    @PostConstruct
    public void registerDataScopeInterceptor() {
        mybatisPlusInterceptor.addInnerInterceptor(new DataScopeInnerInterceptor(dataScopeSqlBuilder));
    }
}
