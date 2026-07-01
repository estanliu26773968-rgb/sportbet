package com.sportbet.operation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.operation.domain.dto.PromotionRewardRiskQueryDTO;
import com.sportbet.operation.domain.dto.PromotionRewardRiskRuleSaveDTO;
import com.sportbet.operation.domain.entity.PromotionRewardActivity;
import com.sportbet.operation.domain.entity.PromotionRewardBlacklist;
import com.sportbet.operation.domain.entity.PromotionRewardRiskRecord;
import com.sportbet.operation.domain.entity.PromotionRewardRiskRule;
import com.sportbet.operation.domain.entity.UserActionLog;
import com.sportbet.operation.domain.enums.PromotionRewardRiskStatus;
import com.sportbet.operation.domain.enums.PromotionRewardRiskType;
import com.sportbet.operation.domain.vo.PromotionRewardRiskRecordVO;
import com.sportbet.operation.domain.vo.PromotionRewardRiskRuleVO;
import com.sportbet.operation.mapper.PromotionRewardActivityMapper;
import com.sportbet.operation.mapper.PromotionRewardBlacklistMapper;
import com.sportbet.operation.mapper.PromotionRewardRiskRecordMapper;
import com.sportbet.operation.mapper.PromotionRewardRiskRuleMapper;
import com.sportbet.operation.mapper.UserActionLogMapper;
import com.sportbet.operation.service.PromotionRewardRiskService;
import com.sportbet.payment.domain.entity.WithdrawOrder;
import com.sportbet.payment.mapper.WithdrawOrderMapper;
import com.sportbet.user.domain.entity.User;
import com.sportbet.user.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PromotionRewardRiskServiceImpl implements PromotionRewardRiskService {

    private final PromotionRewardRiskRuleMapper riskRuleMapper;
    private final PromotionRewardRiskRecordMapper riskRecordMapper;
    private final PromotionRewardBlacklistMapper blacklistMapper;
    private final PromotionRewardActivityMapper activityMapper;
    private final UserMapper userMapper;
    private final UserActionLogMapper userActionLogMapper;
    private final WithdrawOrderMapper withdrawOrderMapper;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;

    public PromotionRewardRiskServiceImpl(PromotionRewardRiskRuleMapper riskRuleMapper,
                                          PromotionRewardRiskRecordMapper riskRecordMapper,
                                          PromotionRewardBlacklistMapper blacklistMapper,
                                          PromotionRewardActivityMapper activityMapper,
                                          UserMapper userMapper,
                                          UserActionLogMapper userActionLogMapper,
                                          WithdrawOrderMapper withdrawOrderMapper,
                                          SnowflakeIdGenerator snowflakeIdGenerator,
                                          ObjectMapper objectMapper) {
        this.riskRuleMapper = riskRuleMapper;
        this.riskRecordMapper = riskRecordMapper;
        this.blacklistMapper = blacklistMapper;
        this.activityMapper = activityMapper;
        this.userMapper = userMapper;
        this.userActionLogMapper = userActionLogMapper;
        this.withdrawOrderMapper = withdrawOrderMapper;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
    }

    @Override
    public PromotionRewardRiskRuleVO getRiskRule(Long activityId) {
        return toRuleVO(resolveRule(activityId));
    }

    @Override
    @Transactional
    public PromotionRewardRiskRuleVO saveRiskRule(PromotionRewardRiskRuleSaveDTO dto) {
        if (dto == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "风控规则不能为空");
        }
        Long activityId = dto.getActivityId() == null ? 0L : dto.getActivityId();
        PromotionRewardRiskRule rule = riskRuleMapper.selectOne(new LambdaQueryWrapper<PromotionRewardRiskRule>()
                .eq(PromotionRewardRiskRule::getActivityId, activityId));
        if (rule == null) {
            rule = new PromotionRewardRiskRule();
            rule.setId(snowflakeIdGenerator.nextId());
            rule.setActivityId(activityId);
            rule.setCreateTime(LocalDateTime.now());
        }
        applyRuleDto(rule, dto);
        rule.setUpdateTime(LocalDateTime.now());
        if (riskRuleMapper.selectById(rule.getId()) == null) {
            riskRuleMapper.insert(rule);
        } else {
            riskRuleMapper.updateById(rule);
        }
        return toRuleVO(rule);
    }

    @Override
    public void checkBeforeClaim(Long userId, Long activityId) {
        if (isBlacklisted(userId, activityId)) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "您已被列入异常名单，暂不可领取奖励");
        }
        PromotionRewardRiskRule rule = resolveRule(activityId);
        List<User> relatedUsers = collectRelatedUsers(userId);
        RiskScanResult scan = scanUsers(relatedUsers, rule);
        if (!scan.hit) {
            return;
        }
        User user = userMapper.selectById(userId);
        PromotionRewardRiskRecord record = new PromotionRewardRiskRecord();
        record.setId(snowflakeIdGenerator.nextId());
        record.setUserId(userId);
        record.setUsername(user == null ? "" : user.getUsername());
        record.setActivityId(activityId == null ? 0L : activityId);
        record.setRiskType(scan.riskType);
        record.setRiskReason(scan.reason);
        record.setRelatedAccountCount(scan.relatedAccountCount);
        record.setDeviceCount(scan.deviceCount);
        record.setIpCount(scan.ipCount);
        record.setSource("AUTO");
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());

        if (rule.getAutoBlockEnabled() != null && rule.getAutoBlockEnabled() == 1) {
            record.setStatus(PromotionRewardRiskStatus.BLACKLISTED.getCode());
            record.setReviewTime(LocalDateTime.now());
            riskRecordMapper.insert(record);
            addBlacklist(userId, user == null ? "" : user.getUsername(), activityId, scan.reason, 0L, "system-risk");
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "检测到刷奖励风险，已加入异常名单");
        }
        record.setStatus(PromotionRewardRiskStatus.PENDING.getCode());
        riskRecordMapper.insert(record);
        throw new BizException(ResultCodeEnum.PARAM_ERROR, "检测到异常关联，请等待风控审核");
    }

    @Override
    public PageResult<PromotionRewardRiskRecordVO> listRiskRecords(PromotionRewardRiskQueryDTO query) {
        Page<PromotionRewardRiskRecord> page = riskRecordMapper.selectPage(
                new Page<>(query.resolvePage(), query.resolveSize()), buildRiskWrapper(query));
        Map<Long, String> activityNames = loadActivityNames(page.getRecords());
        List<PromotionRewardRiskRecordVO> records = page.getRecords().stream()
                .map(r -> toRiskVO(r, activityNames.get(r.getActivityId())))
                .collect(Collectors.toList());
        return PageResult.of(page.getTotal(), records);
    }

    @Override
    @Transactional
    public void approveRisk(Long id, Long operatorId, String operatorName) {
        PromotionRewardRiskRecord record = requireRisk(id);
        if (!PromotionRewardRiskStatus.PENDING.getCode().equals(record.getStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅待审核记录可通过");
        }
        record.setStatus(PromotionRewardRiskStatus.APPROVED.getCode());
        record.setAuditorId(operatorId);
        record.setAuditorName(operatorName == null ? "" : operatorName);
        record.setReviewTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        riskRecordMapper.updateById(record);
    }

    @Override
    @Transactional
    public void rejectRisk(Long id, Long operatorId, String operatorName, String remark) {
        PromotionRewardRiskRecord record = requireRisk(id);
        if (!PromotionRewardRiskStatus.PENDING.getCode().equals(record.getStatus())) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "仅待审核记录可拒绝");
        }
        record.setStatus(PromotionRewardRiskStatus.REJECTED.getCode());
        record.setAuditorId(operatorId);
        record.setAuditorName(operatorName == null ? "" : operatorName);
        record.setReviewTime(LocalDateTime.now());
        record.setRemark(remark == null ? "" : remark);
        record.setUpdateTime(LocalDateTime.now());
        riskRecordMapper.updateById(record);
    }

    @Override
    @Transactional
    public void blacklistRisk(Long id, Long operatorId, String operatorName, String remark) {
        PromotionRewardRiskRecord record = requireRisk(id);
        record.setStatus(PromotionRewardRiskStatus.BLACKLISTED.getCode());
        record.setAuditorId(operatorId);
        record.setAuditorName(operatorName == null ? "" : operatorName);
        record.setReviewTime(LocalDateTime.now());
        record.setRemark(remark == null ? "风控拉黑" : remark);
        record.setUpdateTime(LocalDateTime.now());
        riskRecordMapper.updateById(record);
        addBlacklist(record.getUserId(), record.getUsername(), record.getActivityId(),
                record.getRiskReason(), operatorId, operatorName == null ? "" : operatorName);
    }

    @Override
    public void scanActivityRisk(Long activityId) {
        List<User> promoters = userMapper.selectList(new LambdaQueryWrapper<User>()
                .isNotNull(User::getInviteCode));
        PromotionRewardRiskRule rule = resolveRule(activityId);
        for (User promoter : promoters) {
            List<User> related = collectRelatedUsers(promoter.getId());
            RiskScanResult scan = scanUsers(related, rule);
            if (!scan.hit) {
                continue;
            }
            Long exists = riskRecordMapper.selectCount(new LambdaQueryWrapper<PromotionRewardRiskRecord>()
                    .eq(PromotionRewardRiskRecord::getUserId, promoter.getId())
                    .eq(PromotionRewardRiskRecord::getActivityId, activityId == null ? 0L : activityId)
                    .in(PromotionRewardRiskRecord::getStatus,
                            PromotionRewardRiskStatus.PENDING.getCode(),
                            PromotionRewardRiskStatus.BLACKLISTED.getCode()));
            if (exists != null && exists > 0) {
                continue;
            }
            PromotionRewardRiskRecord record = new PromotionRewardRiskRecord();
            record.setId(snowflakeIdGenerator.nextId());
            record.setUserId(promoter.getId());
            record.setUsername(promoter.getUsername());
            record.setActivityId(activityId == null ? 0L : activityId);
            record.setRiskType(scan.riskType);
            record.setRiskReason(scan.reason);
            record.setRelatedAccountCount(scan.relatedAccountCount);
            record.setDeviceCount(scan.deviceCount);
            record.setIpCount(scan.ipCount);
            record.setSource("AUTO");
            record.setCreateTime(LocalDateTime.now());
            record.setUpdateTime(LocalDateTime.now());
            if (rule.getAutoBlockEnabled() != null && rule.getAutoBlockEnabled() == 1) {
                record.setStatus(PromotionRewardRiskStatus.BLACKLISTED.getCode());
                record.setReviewTime(LocalDateTime.now());
                riskRecordMapper.insert(record);
                addBlacklist(promoter.getId(), promoter.getUsername(), activityId, scan.reason, 0L, "system-scan");
            } else {
                record.setStatus(PromotionRewardRiskStatus.PENDING.getCode());
                riskRecordMapper.insert(record);
            }
        }
    }

    private boolean isBlacklisted(Long userId, Long activityId) {
        Long global = blacklistMapper.selectCount(new LambdaQueryWrapper<PromotionRewardBlacklist>()
                .eq(PromotionRewardBlacklist::getUserId, userId)
                .eq(PromotionRewardBlacklist::getActivityId, 0L));
        if (global != null && global > 0) {
            return true;
        }
        if (activityId == null || activityId == 0L) {
            return false;
        }
        Long scoped = blacklistMapper.selectCount(new LambdaQueryWrapper<PromotionRewardBlacklist>()
                .eq(PromotionRewardBlacklist::getUserId, userId)
                .eq(PromotionRewardBlacklist::getActivityId, activityId));
        return scoped != null && scoped > 0;
    }

    private void addBlacklist(Long userId, String username, Long activityId, String reason,
                            Long operatorId, String operatorName) {
        Long aid = activityId == null ? 0L : activityId;
        Long exists = blacklistMapper.selectCount(new LambdaQueryWrapper<PromotionRewardBlacklist>()
                .eq(PromotionRewardBlacklist::getUserId, userId)
                .eq(PromotionRewardBlacklist::getActivityId, aid));
        if (exists != null && exists > 0) {
            return;
        }
        PromotionRewardBlacklist item = new PromotionRewardBlacklist();
        item.setId(snowflakeIdGenerator.nextId());
        item.setUserId(userId);
        item.setUsername(username == null ? "" : username);
        item.setActivityId(aid);
        item.setReason(reason == null ? "" : reason);
        item.setOperatorId(operatorId);
        item.setOperatorName(operatorName == null ? "" : operatorName);
        item.setCreateTime(LocalDateTime.now());
        blacklistMapper.insert(item);
    }

    private PromotionRewardRiskRule resolveRule(Long activityId) {
        Long aid = activityId == null ? 0L : activityId;
        PromotionRewardRiskRule rule = riskRuleMapper.selectOne(new LambdaQueryWrapper<PromotionRewardRiskRule>()
                .eq(PromotionRewardRiskRule::getActivityId, aid));
        if (rule == null && aid != 0L) {
            rule = riskRuleMapper.selectOne(new LambdaQueryWrapper<PromotionRewardRiskRule>()
                    .eq(PromotionRewardRiskRule::getActivityId, 0L));
        }
        if (rule == null) {
            rule = defaultRule();
        }
        return rule;
    }

    private PromotionRewardRiskRule defaultRule() {
        PromotionRewardRiskRule rule = new PromotionRewardRiskRule();
        rule.setSameIpEnabled(1);
        rule.setSameIpThreshold(2);
        rule.setSameDeviceEnabled(1);
        rule.setSameDeviceThreshold(2);
        rule.setSameBankEnabled(1);
        rule.setSameBankThreshold(2);
        rule.setSameRealnameEnabled(1);
        rule.setSameRealnameThreshold(2);
        rule.setAutoBlockEnabled(1);
        return rule;
    }

    private List<User> collectRelatedUsers(Long userId) {
        List<User> directs = userMapper.selectList(new LambdaQueryWrapper<User>().eq(User::getInviterId, userId));
        List<User> all = new ArrayList<>();
        User self = userMapper.selectById(userId);
        if (self != null) {
            all.add(self);
        }
        all.addAll(directs);
        return all;
    }

    private RiskScanResult scanUsers(List<User> users, PromotionRewardRiskRule rule) {
        Map<String, Integer> ipMap = new HashMap<>();
        Map<String, Integer> deviceMap = new HashMap<>();
        Map<String, Integer> bankMap = new HashMap<>();
        Map<String, Integer> realnameMap = new HashMap<>();
        Set<String> ips = new HashSet<>();
        Set<String> devices = new HashSet<>();

        for (User user : users) {
            String ip = latestIp(user.getId());
            if (StringUtils.hasText(ip)) {
                ips.add(ip);
                ipMap.merge(ip, 1, Integer::sum);
            }
            String device = latestDevice(user.getId());
            if (StringUtils.hasText(device)) {
                devices.add(device);
                deviceMap.merge(device, 1, Integer::sum);
            }
            if (StringUtils.hasText(user.getKycIdNumber())) {
                realnameMap.merge(user.getKycIdNumber(), 1, Integer::sum);
            }
            String bank = latestBankCard(user.getId());
            if (StringUtils.hasText(bank)) {
                bankMap.merge(bank, 1, Integer::sum);
            }
        }

        if (enabled(rule.getSameIpEnabled()) && exceeds(ipMap, rule.getSameIpThreshold())) {
            return RiskScanResult.hit(PromotionRewardRiskType.SAME_IP.getCode(),
                    "检测到同IP关联账号超过阈值", users.size(), devices.size(), ips.size());
        }
        if (enabled(rule.getSameDeviceEnabled()) && exceeds(deviceMap, rule.getSameDeviceThreshold())) {
            return RiskScanResult.hit(PromotionRewardRiskType.SAME_DEVICE.getCode(),
                    "检测到同设备关联账号超过阈值", users.size(), devices.size(), ips.size());
        }
        if (enabled(rule.getSameBankEnabled()) && exceeds(bankMap, rule.getSameBankThreshold())) {
            return RiskScanResult.hit(PromotionRewardRiskType.SAME_BANK.getCode(),
                    "检测到同银行卡关联账号超过阈值", users.size(), devices.size(), ips.size());
        }
        if (enabled(rule.getSameRealnameEnabled()) && exceeds(realnameMap, rule.getSameRealnameThreshold())) {
            return RiskScanResult.hit(PromotionRewardRiskType.SAME_REALNAME.getCode(),
                    "检测到同实名关联账号超过阈值", users.size(), devices.size(), ips.size());
        }
        return RiskScanResult.ok();
    }

    private boolean enabled(Integer flag) {
        return flag == null || flag == 1;
    }

    private boolean exceeds(Map<String, Integer> map, Integer threshold) {
        int limit = threshold == null || threshold <= 0 ? 2 : threshold;
        for (Integer count : map.values()) {
            if (count >= limit) {
                return true;
            }
        }
        return false;
    }

    private String latestIp(Long userId) {
        UserActionLog log = userActionLogMapper.selectOne(new LambdaQueryWrapper<UserActionLog>()
                .eq(UserActionLog::getUserId, userId)
                .orderByDesc(UserActionLog::getCreatedAt)
                .last("LIMIT 1"));
        return log == null ? null : log.getIp();
    }

    private String latestDevice(Long userId) {
        UserActionLog log = userActionLogMapper.selectOne(new LambdaQueryWrapper<UserActionLog>()
                .eq(UserActionLog::getUserId, userId)
                .orderByDesc(UserActionLog::getCreatedAt)
                .last("LIMIT 1"));
        return log == null ? null : log.getDevice();
    }

    private String latestBankCard(Long userId) {
        WithdrawOrder order = withdrawOrderMapper.selectOne(new LambdaQueryWrapper<WithdrawOrder>()
                .eq(WithdrawOrder::getUserId, userId)
                .isNotNull(WithdrawOrder::getBankInfo)
                .orderByDesc(WithdrawOrder::getCreatedAt)
                .last("LIMIT 1"));
        if (order == null || !StringUtils.hasText(order.getBankInfo())) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(order.getBankInfo());
            if (node.hasNonNull("cardNo")) {
                return node.get("cardNo").asText();
            }
            if (node.hasNonNull("accountNo")) {
                return node.get("accountNo").asText();
            }
            if (node.hasNonNull("bankAccount")) {
                return node.get("bankAccount").asText();
            }
        } catch (Exception ignored) {
            return order.getBankInfo();
        }
        return null;
    }

    private PromotionRewardRiskRecord requireRisk(Long id) {
        PromotionRewardRiskRecord record = riskRecordMapper.selectById(id);
        if (record == null) {
            throw new BizException(ResultCodeEnum.PARAM_ERROR, "风控记录不存在");
        }
        return record;
    }

    private void applyRuleDto(PromotionRewardRiskRule rule, PromotionRewardRiskRuleSaveDTO dto) {
        rule.setSameIpEnabled(Boolean.TRUE.equals(dto.getSameIpEnabled()) ? 1 : 0);
        rule.setSameIpThreshold(dto.getSameIpThreshold() == null ? 2 : dto.getSameIpThreshold());
        rule.setSameDeviceEnabled(Boolean.TRUE.equals(dto.getSameDeviceEnabled()) ? 1 : 0);
        rule.setSameDeviceThreshold(dto.getSameDeviceThreshold() == null ? 2 : dto.getSameDeviceThreshold());
        rule.setSameBankEnabled(Boolean.TRUE.equals(dto.getSameBankEnabled()) ? 1 : 0);
        rule.setSameBankThreshold(dto.getSameBankThreshold() == null ? 2 : dto.getSameBankThreshold());
        rule.setSameRealnameEnabled(Boolean.TRUE.equals(dto.getSameRealnameEnabled()) ? 1 : 0);
        rule.setSameRealnameThreshold(dto.getSameRealnameThreshold() == null ? 2 : dto.getSameRealnameThreshold());
        rule.setAutoBlockEnabled(Boolean.TRUE.equals(dto.getAutoBlockEnabled()) ? 1 : 0);
    }

    private LambdaQueryWrapper<PromotionRewardRiskRecord> buildRiskWrapper(PromotionRewardRiskQueryDTO query) {
        LambdaQueryWrapper<PromotionRewardRiskRecord> w = new LambdaQueryWrapper<>();
        if (query.getUserId() != null) {
            w.eq(PromotionRewardRiskRecord::getUserId, query.getUserId());
        }
        if (StringUtils.hasText(query.getUsername())) {
            w.like(PromotionRewardRiskRecord::getUsername, query.getUsername());
        }
        if (query.getActivityId() != null) {
            w.eq(PromotionRewardRiskRecord::getActivityId, query.getActivityId());
        }
        if (StringUtils.hasText(query.getStatus())) {
            w.eq(PromotionRewardRiskRecord::getStatus, query.getStatus());
        }
        if (StringUtils.hasText(query.getRiskType())) {
            w.eq(PromotionRewardRiskRecord::getRiskType, query.getRiskType());
        }
        w.orderByDesc(PromotionRewardRiskRecord::getCreateTime);
        return w;
    }

    private Map<Long, String> loadActivityNames(List<PromotionRewardRiskRecord> records) {
        Set<Long> ids = records.stream().map(PromotionRewardRiskRecord::getActivityId).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return activityMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(PromotionRewardActivity::getId, PromotionRewardActivity::getActivityName));
    }

    private PromotionRewardRiskRuleVO toRuleVO(PromotionRewardRiskRule rule) {
        return PromotionRewardRiskRuleVO.builder()
                .id(rule.getId())
                .activityId(rule.getActivityId())
                .sameIpEnabled(rule.getSameIpEnabled() == null || rule.getSameIpEnabled() == 1)
                .sameIpThreshold(rule.getSameIpThreshold())
                .sameDeviceEnabled(rule.getSameDeviceEnabled() == null || rule.getSameDeviceEnabled() == 1)
                .sameDeviceThreshold(rule.getSameDeviceThreshold())
                .sameBankEnabled(rule.getSameBankEnabled() == null || rule.getSameBankEnabled() == 1)
                .sameBankThreshold(rule.getSameBankThreshold())
                .sameRealnameEnabled(rule.getSameRealnameEnabled() == null || rule.getSameRealnameEnabled() == 1)
                .sameRealnameThreshold(rule.getSameRealnameThreshold())
                .autoBlockEnabled(rule.getAutoBlockEnabled() == null || rule.getAutoBlockEnabled() == 1)
                .build();
    }

    private PromotionRewardRiskRecordVO toRiskVO(PromotionRewardRiskRecord e, String activityName) {
        return PromotionRewardRiskRecordVO.builder()
                .id(e.getId())
                .username(e.getUsername())
                .userId(e.getUserId())
                .activityId(e.getActivityId())
                .activityName(activityName)
                .riskType(e.getRiskType())
                .riskTypeLabel(PromotionRewardRiskType.labelOf(e.getRiskType()))
                .riskReason(e.getRiskReason())
                .relatedAccountCount(e.getRelatedAccountCount())
                .deviceCount(e.getDeviceCount())
                .ipCount(e.getIpCount())
                .status(e.getStatus())
                .statusLabel(PromotionRewardRiskStatus.labelOf(e.getStatus()))
                .source(e.getSource())
                .auditorName(e.getAuditorName())
                .reviewTime(e.getReviewTime())
                .remark(e.getRemark())
                .createTime(e.getCreateTime())
                .build();
    }

    private static class RiskScanResult {
        private final boolean hit;
        private final String riskType;
        private final String reason;
        private final int relatedAccountCount;
        private final int deviceCount;
        private final int ipCount;

        private RiskScanResult(boolean hit, String riskType, String reason,
                               int relatedAccountCount, int deviceCount, int ipCount) {
            this.hit = hit;
            this.riskType = riskType;
            this.reason = reason;
            this.relatedAccountCount = relatedAccountCount;
            this.deviceCount = deviceCount;
            this.ipCount = ipCount;
        }

        static RiskScanResult ok() {
            return new RiskScanResult(false, "", "", 0, 0, 0);
        }

        static RiskScanResult hit(String riskType, String reason, int related, int devices, int ips) {
            return new RiskScanResult(true, riskType, reason, related, devices, ips);
        }
    }
}
