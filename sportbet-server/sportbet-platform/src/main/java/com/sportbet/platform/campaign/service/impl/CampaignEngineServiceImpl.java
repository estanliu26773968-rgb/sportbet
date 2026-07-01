package com.sportbet.platform.campaign.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.platform.campaign.domain.dto.CampaignSaveDTO;
import com.sportbet.platform.campaign.domain.dto.CampaignTriggerDTO;
import com.sportbet.platform.campaign.domain.entity.CampaignDefinitionEntity;
import com.sportbet.platform.campaign.domain.vo.CampaignExecutionVO;
import com.sportbet.platform.campaign.domain.vo.CampaignVO;
import com.sportbet.platform.campaign.mapper.CampaignDefinitionMapper;
import com.sportbet.platform.campaign.service.CampaignEngineService;
import com.sportbet.platform.feature.service.FeatureToggleService;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.service.LedgerService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CampaignEngineServiceImpl implements CampaignEngineService {

    private final CampaignDefinitionMapper campaignMapper;
    private final FeatureToggleService featureToggleService;
    private final LedgerService ledgerService;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public CampaignEngineServiceImpl(CampaignDefinitionMapper campaignMapper,
                                       FeatureToggleService featureToggleService,
                                       LedgerService ledgerService, JdbcTemplate jdbcTemplate,
                                       ObjectMapper objectMapper, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.campaignMapper = campaignMapper;
        this.featureToggleService = featureToggleService;
        this.ledgerService = ledgerService;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<CampaignExecutionVO> evaluateAndExecute(CampaignTriggerDTO trigger) {
        if (!featureToggleService.isEnabled("activity.global.enabled", trigger.getUserId(),
                trigger.getVipLevel(), trigger.getAgentId(), null)) {
            return List.of();
        }
        LocalDateTime now = LocalDateTime.now();
        List<CampaignDefinitionEntity> campaigns = campaignMapper.selectList(
                new LambdaQueryWrapper<CampaignDefinitionEntity>()
                        .eq(CampaignDefinitionEntity::getTenantId, TenantContext.getTenantId())
                        .eq(CampaignDefinitionEntity::getStatus, 1)
                        .le(CampaignDefinitionEntity::getStartTime, now)
                        .ge(CampaignDefinitionEntity::getEndTime, now)
                        .orderByDesc(CampaignDefinitionEntity::getPriority));

        List<CampaignExecutionVO> results = new ArrayList<>();
        for (CampaignDefinitionEntity campaign : campaigns) {
            if (!matchCondition(campaign, trigger)) {
                continue;
            }
            BigDecimal reward = resolveReward(campaign, trigger);
            if (reward.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            CampaignExecutionVO vo = executeReward(campaign, trigger, reward);
            results.add(vo);
        }
        return results;
    }

    @Override
    public List<CampaignVO> listActive() {
        LocalDateTime now = LocalDateTime.now();
        return campaignMapper.selectList(new LambdaQueryWrapper<CampaignDefinitionEntity>()
                        .eq(CampaignDefinitionEntity::getTenantId, TenantContext.getTenantId())
                        .eq(CampaignDefinitionEntity::getStatus, 1)
                        .le(CampaignDefinitionEntity::getStartTime, now)
                        .ge(CampaignDefinitionEntity::getEndTime, now))
                .stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public void save(CampaignSaveDTO dto) {
        CampaignDefinitionEntity entity;
        if (dto.getId() != null) {
            entity = campaignMapper.selectById(dto.getId());
        } else {
            entity = new CampaignDefinitionEntity();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
        }
        entity.setTenantId(dto.getTenantId() != null ? dto.getTenantId() : TenantContext.getTenantId());
        entity.setCampaignCode(dto.getCampaignCode());
        entity.setCampaignName(dto.getCampaignName());
        entity.setCampaignType(dto.getCampaignType());
        entity.setConditionJson(dto.getConditionJson());
        entity.setActionJson(dto.getActionJson());
        entity.setStartTime(dto.getStartTime());
        entity.setEndTime(dto.getEndTime());
        entity.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        entity.setPriority(dto.getPriority() != null ? dto.getPriority() : 0);
        entity.setUpdateTime(LocalDateTime.now());
        if (dto.getId() != null) {
            campaignMapper.updateById(entity);
        } else {
            campaignMapper.insert(entity);
        }
    }

    private boolean matchCondition(CampaignDefinitionEntity campaign, CampaignTriggerDTO trigger) {
        try {
            JsonNode cond = objectMapper.readTree(campaign.getConditionJson());
            String event = cond.path("event").asText("");
            if (!event.isEmpty() && !event.equals(trigger.getTriggerEvent())) {
                return false;
            }
            BigDecimal minAmount = cond.has("minAmount")
                    ? BigDecimal.valueOf(cond.get("minAmount").asDouble(0)) : BigDecimal.ZERO;
            if (trigger.getAmount() != null && trigger.getAmount().compareTo(minAmount) < 0) {
                return false;
            }
            if (cond.has("bizType") && trigger.getBizType() != null
                    && !cond.get("bizType").asText().equals(trigger.getBizType())) {
                return false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private BigDecimal resolveReward(CampaignDefinitionEntity campaign, CampaignTriggerDTO trigger) {
        try {
            JsonNode action = objectMapper.readTree(campaign.getActionJson());
            String type = action.path("type").asText("FIXED");
            if ("PERCENT".equals(type) && trigger.getAmount() != null) {
                return trigger.getAmount().multiply(BigDecimal.valueOf(action.path("percent").asDouble(0) / 100.0));
            }
            return BigDecimal.valueOf(action.path("amount").asDouble(0));
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private CampaignExecutionVO executeReward(CampaignDefinitionEntity campaign,
                                              CampaignTriggerDTO trigger, BigDecimal reward) {
        CampaignExecutionVO vo = new CampaignExecutionVO();
        vo.setCampaignId(campaign.getId());
        vo.setCampaignCode(campaign.getCampaignCode());
        vo.setRewardAmount(reward);
        try {
            String rewardOrderNo = "CP" + snowflakeIdGenerator.nextId();
            LedgerCommand cmd = new LedgerCommand();
            cmd.setUserId(trigger.getUserId());
            cmd.setAccountType(AccountType.FIAT);
            cmd.setCurrency("CNY");
            cmd.setBizType(LedgerBizType.ACTIVITY_REWARD);
            cmd.setBizOrderNo(rewardOrderNo);
            cmd.setAmount(reward);
            cmd.setIdempotentKey("CAMPAIGN:" + campaign.getCampaignCode() + ":" + trigger.getBizOrderNo());
            cmd.setRemark("Campaign:" + campaign.getCampaignCode());
            ledgerService.recharge(cmd);

            jdbcTemplate.update("""
                    INSERT INTO campaign_execution_log
                    (id, tenant_id, campaign_id, user_id, biz_type, biz_order_no, trigger_event,
                     reward_amount, status, create_time)
                    VALUES (?,?,?,?,?,?,?,?,?,?)
                    """,
                    snowflakeIdGenerator.nextId(), TenantContext.getTenantId(), campaign.getId(),
                    trigger.getUserId(), trigger.getBizType() != null ? trigger.getBizType() : "",
                    trigger.getBizOrderNo() != null ? trigger.getBizOrderNo() : "",
                    trigger.getTriggerEvent(), reward, "SUCCESS", LocalDateTime.now());
            vo.setStatus("SUCCESS");
            vo.setMessage("奖励已发放");
        } catch (Exception ex) {
            vo.setStatus("FAILED");
            vo.setMessage(ex.getMessage());
        }
        return vo;
    }

    private CampaignVO toVO(CampaignDefinitionEntity e) {
        CampaignVO vo = new CampaignVO();
        vo.setId(e.getId());
        vo.setCampaignCode(e.getCampaignCode());
        vo.setCampaignName(e.getCampaignName());
        vo.setCampaignType(e.getCampaignType());
        vo.setConditionJson(e.getConditionJson());
        vo.setActionJson(e.getActionJson());
        vo.setStartTime(e.getStartTime());
        vo.setEndTime(e.getEndTime());
        vo.setStatus(e.getStatus());
        return vo;
    }
}
