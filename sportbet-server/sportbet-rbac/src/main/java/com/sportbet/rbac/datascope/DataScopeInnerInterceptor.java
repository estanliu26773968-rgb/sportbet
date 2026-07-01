package com.sportbet.rbac.datascope;

import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;

import java.sql.SQLException;

public class DataScopeInnerInterceptor implements InnerInterceptor {

    private final DataScopeSqlBuilder sqlBuilder;

    public DataScopeInnerInterceptor(DataScopeSqlBuilder sqlBuilder) {
        this.sqlBuilder = sqlBuilder;
    }

    @Override
    public void beforeQuery(Executor executor, MappedStatement ms, Object parameter,
                            RowBounds rowBounds, ResultHandler resultHandler, BoundSql boundSql) throws SQLException {
        DataScopeContext.ScopeParam param = DataScopeContext.get();
        if (param == null || param.isSkip()) {
            return;
        }
        String scopeSql = sqlBuilder.build(param);
        if (!org.springframework.util.StringUtils.hasText(scopeSql)) {
            return;
        }
        String originalSql = boundSql.getSql();
        String newSql = injectScope(originalSql, scopeSql);
        if (!originalSql.equals(newSql)) {
            resetSql(boundSql, newSql);
        }
    }

    private String injectScope(String sql, String scopeSql) {
        String upper = sql.toUpperCase();
        int orderIdx = upper.lastIndexOf("ORDER BY");
        int groupIdx = upper.lastIndexOf("GROUP BY");
        int insertIdx = -1;
        if (orderIdx > 0) insertIdx = orderIdx;
        if (groupIdx > 0 && (insertIdx < 0 || groupIdx < insertIdx)) insertIdx = groupIdx;

        String fragment = (upper.contains(" WHERE ") ? " AND " : " WHERE ") + scopeSql;
        if (insertIdx > 0) {
            return sql.substring(0, insertIdx) + fragment + " " + sql.substring(insertIdx);
        }
        return sql + fragment;
    }

    private void resetSql(BoundSql boundSql, String sql) {
        try {
            var field = BoundSql.class.getDeclaredField("sql");
            field.setAccessible(true);
            field.set(boundSql, sql);
        } catch (Exception ignored) {
        }
    }
}
