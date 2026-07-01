package com.sportbet.risk.riskcase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.risk.riskcase.domain.dto.RiskCaseCreateDTO;
import com.sportbet.risk.riskcase.domain.dto.RiskCaseQueryDTO;
import com.sportbet.risk.riskcase.domain.dto.RiskCaseReviewDTO;
import com.sportbet.risk.riskcase.domain.entity.RiskCaseEntity;
import com.sportbet.risk.riskcase.mapper.RiskCaseMapper;
import com.sportbet.risk.riskcase.service.RiskCaseService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Set;

@Service
public class RiskCaseServiceImpl implements RiskCaseService {

    private static final String STATUS_PENDING = "PENDING";
    private static final Set<String> REVIEW_STATUSES = Set.of("APPROVED", "REJECTED");

    private final RiskCaseMapper riskCaseMapper;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;

    public RiskCaseServiceImpl(RiskCaseMapper riskCaseMapper,
                               SnowflakeIdGenerator snowflakeIdGenerator,
                               ObjectMapper objectMapper) {
        this.riskCaseMapper = riskCaseMapper;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
    }

    @Override
    public RiskCaseEntity createCase(RiskCaseCreateDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "用户ID不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        RiskCaseEntity entity = new RiskCaseEntity();
        entity.setId(snowflakeIdGenerator.nextId());
        entity.setCaseNo("RC" + snowflakeIdGenerator.nextId());
        entity.setTenantId(TenantContext.getTenantId());
        entity.setUserId(dto.getUserId());
        entity.setUsername(dto.getUsername() != null ? dto.getUsername() : "");
        entity.setBizType(dto.getBizType() != null ? dto.getBizType() : "RISK_EVAL");
        entity.setBizOrderNo(dto.getBizOrderNo() != null ? dto.getBizOrderNo() : "");
        entity.setRiskScore(dto.getRiskScore() != null ? dto.getRiskScore() : 0);
        entity.setDecision(dto.getDecision() != null ? dto.getDecision() : "REVIEW");
        entity.setStatus(STATUS_PENDING);
        entity.setClientIp(dto.getClientIp() != null ? dto.getClientIp() : "");
        entity.setDeviceId(dto.getDeviceId() != null ? dto.getDeviceId() : "");
        entity.setMatchId(dto.getMatchId());
        entity.setMarketId(dto.getMarketId());
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        if (dto.getHitRules() != null) {
            try {
                entity.setHitRulesJson(objectMapper.writeValueAsString(dto.getHitRules()));
            } catch (Exception ignored) {
            }
        }
        riskCaseMapper.insert(entity);
        return entity;
    }

    @Override
    public PageResult<RiskCaseEntity> listCases(RiskCaseQueryDTO query) {
        RiskCaseQueryDTO q = query != null ? query : new RiskCaseQueryDTO();
        int page = q.getPage() != null && q.getPage() > 0 ? q.getPage() : 1;
        int pageSize = q.getPageSize() != null && q.getPageSize() > 0 ? q.getPageSize() : 20;

        LambdaQueryWrapper<RiskCaseEntity> wrapper = new LambdaQueryWrapper<RiskCaseEntity>()
                .eq(RiskCaseEntity::getTenantId, TenantContext.getTenantId());
        if (q.getUserId() != null) {
            wrapper.eq(RiskCaseEntity::getUserId, q.getUserId());
        }
        if (StringUtils.hasText(q.getStatus())) {
            wrapper.eq(RiskCaseEntity::getStatus, q.getStatus().trim().toUpperCase());
        }
        if (StringUtils.hasText(q.getDeviceId())) {
            wrapper.eq(RiskCaseEntity::getDeviceId, q.getDeviceId().trim());
        }
        if (q.getMatchId() != null) {
            wrapper.eq(RiskCaseEntity::getMatchId, q.getMatchId());
        }
        if (q.getMarketId() != null) {
            wrapper.eq(RiskCaseEntity::getMarketId, q.getMarketId());
        }
        wrapper.orderByDesc(RiskCaseEntity::getCreatedAt);

        Page<RiskCaseEntity> pageResult = riskCaseMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(pageResult.getTotal(), pageResult.getRecords());
    }

    @Override
    public RiskCaseEntity reviewCase(RiskCaseReviewDTO dto) {
        if (dto == null || dto.getCaseId() == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "案件ID不能为空");
        }
        if (!StringUtils.hasText(dto.getStatus()) || !REVIEW_STATUSES.contains(dto.getStatus().trim().toUpperCase())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "审核状态必须为 APPROVED 或 REJECTED");
        }

        RiskCaseEntity entity = riskCaseMapper.selectById(dto.getCaseId());
        if (entity == null) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND, "风险案件不存在");
        }
        if (!STATUS_PENDING.equals(entity.getStatus())) {
            throw new BizException(ResultCodeEnum.ORDER_STATUS_ERROR, "案件已审核");
        }

        entity.setStatus(dto.getStatus().trim().toUpperCase());
        entity.setReviewRemark(dto.getReviewRemark() != null ? dto.getReviewRemark() : "");
        entity.setReviewerId(dto.getReviewerId());
        entity.setReviewerName(dto.getReviewerName() != null ? dto.getReviewerName() : "");
        entity.setReviewedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        riskCaseMapper.updateById(entity);
        return entity;
    }
}
