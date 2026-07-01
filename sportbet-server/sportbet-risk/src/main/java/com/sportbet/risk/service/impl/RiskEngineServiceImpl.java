package com.sportbet.risk.service.impl;



import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import com.fasterxml.jackson.databind.JsonNode;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.sportbet.common.util.SnowflakeIdGenerator;

import com.sportbet.configcenter.service.ConfigCenterService;

import com.sportbet.risk.device.service.UserDeviceService;

import com.sportbet.risk.domain.dto.RiskEvaluateDTO;

import com.sportbet.risk.domain.entity.RiskRuleEntity;

import com.sportbet.risk.domain.entity.RiskScoreRecordEntity;

import com.sportbet.risk.domain.enums.RiskDecisionEnum;

import com.sportbet.risk.domain.vo.RiskEvaluateVO;

import com.sportbet.risk.mapper.RiskRuleMapper;

import com.sportbet.risk.mapper.RiskScoreRecordMapper;

import com.sportbet.risk.riskcase.domain.dto.RiskCaseCreateDTO;

import com.sportbet.risk.riskcase.service.RiskCaseService;

import com.sportbet.risk.service.RiskEngineService;

import org.springframework.data.redis.core.StringRedisTemplate;

import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.stereotype.Service;

import org.springframework.util.StringUtils;



import java.math.BigDecimal;

import java.math.RoundingMode;

import java.time.LocalDateTime;

import java.util.ArrayList;

import java.util.List;



@Service

public class RiskEngineServiceImpl implements RiskEngineService {



    private final RiskRuleMapper ruleMapper;

    private final RiskScoreRecordMapper scoreRecordMapper;

    private final ConfigCenterService configCenterService;

    private final JdbcTemplate jdbcTemplate;

    private final StringRedisTemplate redisTemplate;

    private final ObjectMapper objectMapper;

    private final SnowflakeIdGenerator snowflakeIdGenerator;

    private final RiskCaseService riskCaseService;

    private final UserDeviceService userDeviceService;



    public RiskEngineServiceImpl(RiskRuleMapper ruleMapper, RiskScoreRecordMapper scoreRecordMapper,

                                 ConfigCenterService configCenterService, JdbcTemplate jdbcTemplate,

                                 StringRedisTemplate redisTemplate, ObjectMapper objectMapper,

                                 SnowflakeIdGenerator snowflakeIdGenerator,

                                 RiskCaseService riskCaseService,

                                 UserDeviceService userDeviceService) {

        this.ruleMapper = ruleMapper;

        this.scoreRecordMapper = scoreRecordMapper;

        this.configCenterService = configCenterService;

        this.jdbcTemplate = jdbcTemplate;

        this.redisTemplate = redisTemplate;

        this.objectMapper = objectMapper;

        this.snowflakeIdGenerator = snowflakeIdGenerator;

        this.riskCaseService = riskCaseService;

        this.userDeviceService = userDeviceService;

    }



    @Override

    public RiskEvaluateVO evaluate(RiskEvaluateDTO dto) {

        if (StringUtils.hasText(dto.getDeviceId())) {

            userDeviceService.upsertDeviceLog(dto.getUserId(), dto.getDeviceId(), dto.getClientIp());

        }



        if (isBlacklisted("IP", dto.getClientIp()) || isBlacklisted("USER", String.valueOf(dto.getUserId()))) {

            return buildResult(dto, 100, RiskDecisionEnum.FREEZE, List.of("BLACKLIST"));

        }



        List<RiskRuleEntity> rules = ruleMapper.selectList(new LambdaQueryWrapper<RiskRuleEntity>()

                .eq(RiskRuleEntity::getStatus, 1).orderByAsc(RiskRuleEntity::getSortOrder));



        int totalScore = 0;

        List<String> hitRules = new ArrayList<>();

        RiskDecisionEnum maxDecision = RiskDecisionEnum.ALLOW;



        for (RiskRuleEntity rule : rules) {

            if (matchRule(rule, dto)) {

                totalScore += rule.getScoreWeight();

                hitRules.add(rule.getRuleCode());

                RiskDecisionEnum action = mapAction(rule.getAction());

                if (action.ordinal() > maxDecision.ordinal()) {

                    maxDecision = action;

                }

            }

        }



        int reviewThreshold = configCenterService.getInt("risk.review.score.threshold", 60);

        int freezeThreshold = configCenterService.getInt("risk.freeze.score.threshold", 80);

        int blockThreshold = configCenterService.getInt("risk.block.score.threshold", 95);



        if (totalScore >= blockThreshold) {

            maxDecision = RiskDecisionEnum.BLOCK;

        } else if (totalScore >= freezeThreshold) {

            maxDecision = RiskDecisionEnum.FREEZE;

        } else if (totalScore >= reviewThreshold && maxDecision.ordinal() < RiskDecisionEnum.REVIEW.ordinal()) {

            maxDecision = RiskDecisionEnum.REVIEW;

        }



        persistRecord(dto, totalScore, maxDecision, hitRules);

        persistDecisionLog(dto, totalScore, maxDecision, hitRules);

        cacheScore(dto.getUserId(), totalScore);



        if (maxDecision == RiskDecisionEnum.REVIEW) {

            createRiskCase(dto, totalScore, maxDecision, hitRules);

        } else if (shouldCreateCaseOnRuleHit(hitRules)) {

            createRiskCase(dto, totalScore, maxDecision, hitRules);

        }



        return buildResult(dto, totalScore, maxDecision, hitRules);

    }



    @Override

    public boolean isBlacklisted(String type, String value) {

        if (value == null || value.isBlank()) return false;

        String cacheKey = "risk:blacklist:" + type + ":" + value;

        if ("1".equals(redisTemplate.opsForValue().get(cacheKey))) {

            return true;

        }

        Long count = jdbcTemplate.queryForObject(

                "SELECT COUNT(1) FROM risk_blacklist WHERE blacklist_type = ? AND blacklist_value = ? AND status = 1 AND (expire_time IS NULL OR expire_time > NOW())",

                Long.class, type, value);

        boolean hit = count != null && count > 0;

        if (hit) {

            redisTemplate.opsForValue().set(cacheKey, "1");

        }

        return hit;

    }



    private boolean shouldCreateCaseOnRuleHit(List<String> hitRules) {
        if (hitRules == null || hitRules.isEmpty()) {
            return false;
        }
        for (String code : hitRules) {
            if (code == null) {
                continue;
            }
            if (code.contains("ARBITRAGE") || code.contains("MULTI_ACCOUNT")
                    || code.contains("BONUS") || code.contains("DEVICE")) {
                return true;
            }
        }
        return false;
    }



    private boolean matchRule(RiskRuleEntity rule, RiskEvaluateDTO dto) {

        try {

            JsonNode cond = objectMapper.readTree(rule.getConditionJson());

            return switch (rule.getDimension()) {

                case "WITHDRAW" -> dto.getAmount() != null

                        && dto.getAmount().compareTo(BigDecimal.valueOf(cond.path("amountThreshold").asDouble(0))) >= 0;

                case "FUND_CYCLE" -> dto.getAmount() != null

                        && dto.getAmount().compareTo(BigDecimal.valueOf(

                        cond.has("minAmount") ? cond.path("minAmount").asDouble() : cond.path("amountThreshold").asDouble(0))) >= 0;

                case "BET_FREQ" -> countRecentBets(dto.getUserId()) > cond.path("maxBetsPerHour").asInt(100);

                case "IP" -> countIpAccounts(dto.getClientIp()) > cond.path("maxAccounts").asInt(3);

                case "DEVICE" -> countUserDevices(dto.getUserId(), cond.path("windowHours").asInt(24))

                        > cond.path("maxDevices").asInt(5);

                case "MULTI_ACCOUNT" -> countAccountsOnDevice(dto.getDeviceId(), cond.path("windowHours").asInt(24))

                        > cond.path("maxAccountsOnDevice").asInt(3);

                case "ARBITRAGE" -> hasArbitragePattern(dto.getUserId(), cond.path("windowHours").asInt(24));

                case "BONUS_ABUSE" -> isBonusAbusePattern(dto.getUserId(), cond);

                default -> false;

            };

        } catch (Exception e) {

            return false;

        }

    }



    private int countRecentBets(Long userId) {

        Integer cnt = jdbcTemplate.queryForObject(

                "SELECT COUNT(1) FROM bet_order WHERE user_id = ? AND created_at > DATE_SUB(NOW(), INTERVAL 1 HOUR)",

                Integer.class, userId);

        return cnt != null ? cnt : 0;

    }



    private int countIpAccounts(String ip) {

        if (ip == null) return 0;

        Integer cnt = jdbcTemplate.queryForObject(

                "SELECT COUNT(DISTINCT user_id) FROM login_log WHERE login_ip = ? AND login_at > DATE_SUB(NOW(), INTERVAL 24 HOUR)",

                Integer.class, ip);

        return cnt != null ? cnt : 0;

    }



    private int countUserDevices(Long userId, int windowHours) {

        Integer cnt = jdbcTemplate.queryForObject(

                "SELECT COUNT(DISTINCT device_id) FROM user_device_log WHERE user_id = ? AND last_seen > DATE_SUB(NOW(), INTERVAL ? HOUR)",

                Integer.class, userId, windowHours);

        return cnt != null ? cnt : 0;

    }



    private int countAccountsOnDevice(String deviceId, int windowHours) {

        if (!StringUtils.hasText(deviceId)) {

            return 0;

        }

        Integer cnt = jdbcTemplate.queryForObject(

                "SELECT COUNT(DISTINCT user_id) FROM user_device_log WHERE device_id = ? AND last_seen > DATE_SUB(NOW(), INTERVAL ? HOUR)",

                Integer.class, deviceId.trim(), windowHours);

        return cnt != null ? cnt : 0;

    }



    private boolean hasArbitragePattern(Long userId, int windowHours) {

        Integer cnt = jdbcTemplate.queryForObject("""

                SELECT COUNT(1) FROM (

                    SELECT bd1.match_id, bd1.market_type

                    FROM bet_detail bd1

                    JOIN bet_order bo1 ON bd1.bet_order_id = bo1.id

                    JOIN bet_detail bd2 ON bd1.match_id = bd2.match_id

                        AND bd1.market_type = bd2.market_type

                        AND bd1.selection <> bd2.selection

                        AND bd1.id < bd2.id

                    JOIN bet_order bo2 ON bd2.bet_order_id = bo2.id

                    WHERE bo1.user_id = ? AND bo2.user_id = ?

                      AND bo1.created_at > DATE_SUB(NOW(), INTERVAL ? HOUR)

                      AND bo2.created_at > DATE_SUB(NOW(), INTERVAL ? HOUR)

                ) t

                """, Integer.class, userId, userId, windowHours, windowHours);

        return cnt != null && cnt > 0;

    }



    private boolean isBonusAbusePattern(Long userId, JsonNode cond) {

        int maxBonusBetsPerDay = cond.path("maxBonusBetsPerDay").asInt(20);

        double minDepositRatio = cond.path("minDepositRatio").asDouble(0.1);



        Integer bonusBetCount = jdbcTemplate.queryForObject("""

                SELECT COUNT(1) FROM bet_order bo

                WHERE bo.user_id = ? AND bo.created_at >= CURDATE()

                  AND EXISTS (

                    SELECT 1 FROM reward_record rr

                    WHERE rr.user_id = bo.user_id AND rr.status = 'ISSUED'

                      AND DATE(rr.issue_time) = CURDATE()

                  )

                """, Integer.class, userId);

        if (bonusBetCount != null && bonusBetCount > maxBonusBetsPerDay) {

            return true;

        }



        BigDecimal totalDeposit = jdbcTemplate.queryForObject(

                "SELECT COALESCE(SUM(COALESCE(actual_amount, amount)), 0) FROM recharge_order WHERE user_id = ? AND status = 2",

                BigDecimal.class, userId);

        BigDecimal totalBet = jdbcTemplate.queryForObject("""

                SELECT COALESCE(SUM(stake), 0) FROM (

                    SELECT total_stake AS stake FROM bet_order WHERE user_id = ? AND created_at >= CURDATE()

                    UNION ALL

                    SELECT stake_amount AS stake FROM sport_parlay_order WHERE user_id = ? AND created_at >= CURDATE()

                ) t

                """, BigDecimal.class, userId, userId);



        if (totalDeposit == null || totalBet == null || totalDeposit.compareTo(BigDecimal.ZERO) <= 0) {

            return false;

        }

        BigDecimal ratio = totalBet.divide(totalDeposit, 4, RoundingMode.HALF_UP);

        return ratio.compareTo(BigDecimal.valueOf(minDepositRatio)) < 0;

    }



    private void createRiskCase(RiskEvaluateDTO dto, int score, RiskDecisionEnum decision, List<String> hitRules) {

        try {

            RiskCaseCreateDTO caseDto = new RiskCaseCreateDTO();

            caseDto.setUserId(dto.getUserId());

            caseDto.setUsername(dto.getUsername());

            caseDto.setBizType(dto.getBizType());

            caseDto.setBizOrderNo(dto.getBizOrderNo());

            caseDto.setRiskScore(score);

            caseDto.setDecision(decision.name());

            caseDto.setHitRules(hitRules);

            caseDto.setClientIp(dto.getClientIp());

            caseDto.setDeviceId(dto.getDeviceId());

            caseDto.setMatchId(dto.getMatchId());

            caseDto.setMarketId(dto.getMarketId());

            riskCaseService.createCase(caseDto);

        } catch (Exception ignored) {

        }

    }



    private void persistDecisionLog(RiskEvaluateDTO dto, int score, RiskDecisionEnum decision, List<String> hitRules) {

        try {

            String hitJson = objectMapper.writeValueAsString(hitRules);

            jdbcTemplate.update("""

                    INSERT INTO risk_decision_log

                    (id, record_no, user_id, biz_type, biz_order_no, risk_score, decision,

                     hit_rules_json, client_ip, trace_id, create_time)

                    VALUES (?,?,?,?,?,?,?,?,?,?,?)

                    """,

                    snowflakeIdGenerator.nextId(), "RDL" + snowflakeIdGenerator.nextId(),

                    dto.getUserId(), dto.getBizType() != null ? dto.getBizType() : "",

                    dto.getBizOrderNo() != null ? dto.getBizOrderNo() : "",

                    score, decision.name(), hitJson,

                    dto.getClientIp() != null ? dto.getClientIp() : "",

                    dto.getBizOrderNo() != null ? dto.getBizOrderNo() : "",

                    LocalDateTime.now());

        } catch (Exception ignored) {

        }

    }



    private void persistRecord(RiskEvaluateDTO dto, int score, RiskDecisionEnum decision, List<String> hitRules) {

        RiskScoreRecordEntity record = new RiskScoreRecordEntity();

        record.setId(snowflakeIdGenerator.nextId());

        record.setRecordNo("RSK" + snowflakeIdGenerator.nextId());

        record.setUserId(dto.getUserId());

        record.setUsername(dto.getUsername() != null ? dto.getUsername() : "");

        record.setBizType(dto.getBizType());

        record.setBizOrderNo(dto.getBizOrderNo() != null ? dto.getBizOrderNo() : "");

        record.setRiskScore(score);

        record.setDecision(decision.name());

        try {

            record.setHitRulesJson(objectMapper.writeValueAsString(hitRules));

        } catch (Exception ignored) {

        }

        record.setClientIp(dto.getClientIp() != null ? dto.getClientIp() : "");

        record.setDeviceId(dto.getDeviceId() != null ? dto.getDeviceId() : "");

        record.setCreateTime(LocalDateTime.now());

        scoreRecordMapper.insert(record);

    }



    private void cacheScore(Long userId, int score) {

        redisTemplate.opsForValue().set("risk:score:" + userId, String.valueOf(score));

    }



    private RiskDecisionEnum mapAction(String action) {

        try {

            return RiskDecisionEnum.valueOf(action);

        } catch (Exception e) {

            return RiskDecisionEnum.ALLOW;

        }

    }



    private RiskEvaluateVO buildResult(RiskEvaluateDTO dto, int score, RiskDecisionEnum decision, List<String> hitRules) {

        RiskEvaluateVO vo = new RiskEvaluateVO();

        vo.setRecordNo("RSK" + System.currentTimeMillis());

        vo.setRiskScore(score);

        vo.setDecision(decision.name());

        vo.setDecisionLabel(decisionLabel(decision));

        vo.setHitRules(hitRules);

        vo.setMessage("风控评分 " + score + "，决策：" + vo.getDecisionLabel());

        return vo;

    }



    private String decisionLabel(RiskDecisionEnum d) {

        return switch (d) {

            case ALLOW -> "允许";

            case LIMIT -> "限制";

            case REVIEW -> "人工审核";

            case FREEZE -> "冻结";

            case BLOCK -> "阻断";

        };

    }

}

