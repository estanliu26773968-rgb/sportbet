package com.sportbet.risk.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.common.result.Result;
import com.sportbet.risk.domain.entity.RiskRuleEntity;
import com.sportbet.risk.mapper.RiskRuleMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "AdminRiskRules", description = "风险规则")
@RestController
@RequestMapping("/api/admin/risk/rules")
public class AdminRiskRulesController {

    private final RiskRuleMapper ruleMapper;

    public AdminRiskRulesController(RiskRuleMapper ruleMapper) {
        this.ruleMapper = ruleMapper;
    }

    @Operation(summary = "风险规则列表")
    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPER_ADMIN') or hasRole('RISK') or hasRole('FINANCE')")
    public Result<List<RiskRuleEntity>> list() {
        return Result.success(ruleMapper.selectList(new LambdaQueryWrapper<RiskRuleEntity>()
                .orderByAsc(RiskRuleEntity::getSortOrder)));
    }
}
