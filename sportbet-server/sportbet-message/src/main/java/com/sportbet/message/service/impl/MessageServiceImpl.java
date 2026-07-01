package com.sportbet.message.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.common.result.PageResult;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.message.domain.dto.*;
import com.sportbet.message.domain.entity.*;
import com.sportbet.message.domain.enums.*;
import com.sportbet.message.domain.vo.*;
import com.sportbet.message.mapper.*;
import com.sportbet.message.service.MessagePushService;
import com.sportbet.message.service.MessageService;
import com.sportbet.message.support.MessageRedisCache;
import com.sportbet.message.support.MessageTemplateRenderer;
import com.sportbet.message.support.MessageUserResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private static final int BROADCAST_BATCH_SIZE = 500;

    private final MessageTemplateMapper templateMapper;
    private final MessageMapper messageMapper;
    private final MessageUserStatusMapper userStatusMapper;
    private final MessagePushLogMapper pushLogMapper;
    private final MessageBroadcastTaskMapper broadcastTaskMapper;
    private final MessagePushService pushService;
    private final MessageTemplateRenderer templateRenderer;
    private final MessageUserResolver userResolver;
    private final MessageRedisCache redisCache;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;

    @Override
    public List<MessageTemplateVO> listTemplates() {
        return templateMapper.selectList(new LambdaQueryWrapper<MessageTemplateEntity>()
                        .orderByDesc(MessageTemplateEntity::getCreateTime))
                .stream().map(this::toTemplateVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void saveTemplate(MessageTemplateSaveDTO dto) {
        MessageTemplateEntity entity;
        if (dto.getId() != null) {
            entity = templateMapper.selectById(dto.getId());
            if (entity == null) throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        } else {
            entity = new MessageTemplateEntity();
            entity.setId(snowflakeIdGenerator.nextId());
            entity.setCreateTime(LocalDateTime.now());
        }
        entity.setTemplateCode(dto.getTemplateCode());
        entity.setTemplateName(dto.getTemplateName());
        entity.setMessageType(dto.getMessageType());
        entity.setTitleTemplate(dto.getTitleTemplate());
        entity.setContentTemplate(dto.getContentTemplate());
        entity.setDefaultChannel(StringUtils.hasText(dto.getDefaultChannel()) ? dto.getDefaultChannel() : "INBOX");
        entity.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        entity.setRemark(dto.getRemark() != null ? dto.getRemark() : "");
        entity.setUpdateTime(LocalDateTime.now());
        if (dto.getId() != null) {
            templateMapper.updateById(entity);
        } else {
            templateMapper.insert(entity);
        }
    }

    @Override
    @Transactional
    public void deleteTemplate(Long id) {
        templateMapper.deleteById(id);
    }

    @Override
    @Transactional
    public Long sendMessage(MessageSendDTO dto, Long senderId) {
        MessageTemplateEntity template = resolveTemplate(dto);
        String title = dto.getTitle();
        String content = dto.getContent();
        String messageType = dto.getMessageType();

        if (template != null) {
            messageType = template.getMessageType();
            if (!StringUtils.hasText(title)) {
                title = templateRenderer.render(template.getTitleTemplate(), dto.getVariables());
            }
            if (!StringUtils.hasText(content)) {
                content = templateRenderer.render(template.getContentTemplate(), dto.getVariables());
            }
        }
        if (!StringUtils.hasText(messageType)) {
            messageType = MessageTypeEnum.SYSTEM.name();
        }
        if (!StringUtils.hasText(title)) title = "系统通知";
        if (!StringUtils.hasText(content)) content = "";

        String targetType = StringUtils.hasText(dto.getTargetType()) ? dto.getTargetType() : MessageTargetTypeEnum.SINGLE.name();
        LocalDateTime scheduledAt = dto.getScheduledAt();
        boolean immediate = scheduledAt == null || !scheduledAt.isAfter(LocalDateTime.now());

        MessageEntity message = new MessageEntity();
        message.setId(snowflakeIdGenerator.nextId());
        message.setMessageNo("MSG" + snowflakeIdGenerator.nextId());
        message.setTemplateId(template != null ? template.getId() : dto.getTemplateId());
        message.setMessageType(messageType);
        message.setTitle(title);
        message.setContent(content);
        message.setBizType(dto.getBizType() != null ? dto.getBizType() : "");
        message.setBizOrderNo(dto.getBizOrderNo() != null ? dto.getBizOrderNo() : "");
        message.setSenderType(senderId != null ? "ADMIN" : "SYSTEM");
        message.setSenderId(senderId);
        message.setTargetType(targetType);
        message.setTargetTag(dto.getTargetTag() != null ? dto.getTargetTag() : "");
        if (dto.getUserIds() != null && !dto.getUserIds().isEmpty()) {
            try {
                message.setTargetUserIds(objectMapper.writeValueAsString(dto.getUserIds()));
            } catch (Exception ignored) {
            }
        }
        message.setPriority(dto.getPriority() != null ? dto.getPriority() : 0);
        message.setScheduledAt(scheduledAt);
        message.setStatus(immediate ? MessageStatusEnum.SENT.name() : MessageStatusEnum.PENDING.name());
        message.setSentAt(immediate ? LocalDateTime.now() : null);
        message.setCreateTime(LocalDateTime.now());
        message.setUpdateTime(LocalDateTime.now());
        messageMapper.insert(message);

        if (MessageTargetTypeEnum.SINGLE.name().equals(targetType) && dto.getUserIds() != null && dto.getUserIds().size() == 1) {
            if (immediate) {
                dispatchToUser(message, dto.getUserIds().get(0));
            }
        } else if (immediate) {
            createBroadcastTask(message, dto);
        } else {
            createBroadcastTask(message, dto);
        }
        return message.getId();
    }

    @Override
    public void sendByTemplate(String templateCode, Long userId, Map<String, String> variables) {
        MessageSendDTO dto = new MessageSendDTO();
        dto.setTemplateCode(templateCode);
        dto.setTargetType(MessageTargetTypeEnum.SINGLE.name());
        dto.setUserIds(List.of(userId));
        dto.setVariables(enrichVariables(userId, variables));
        sendMessage(dto, null);
    }

    @Override
    public PageResult<MessageVO> listMessages(MessageQueryDTO query) {
        LambdaQueryWrapper<MessageEntity> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getMessageType())) w.eq(MessageEntity::getMessageType, query.getMessageType());
        if (StringUtils.hasText(query.getTargetType())) w.eq(MessageEntity::getTargetType, query.getTargetType());
        if (StringUtils.hasText(query.getStatus())) w.eq(MessageEntity::getStatus, query.getStatus());
        if (StringUtils.hasText(query.getKeyword())) {
            w.and(q -> q.like(MessageEntity::getTitle, query.getKeyword())
                    .or().like(MessageEntity::getMessageNo, query.getKeyword()));
        }
        w.orderByDesc(MessageEntity::getCreateTime);
        Page<MessageEntity> page = messageMapper.selectPage(new Page<>(query.getPage(), query.getPageSize()), w);
        List<MessageVO> list = page.getRecords().stream().map(this::toMessageVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), list);
    }

    @Override
    public PageResult<MessagePushLogVO> listPushLogs(PushLogQueryDTO query) {
        LambdaQueryWrapper<MessagePushLogEntity> w = new LambdaQueryWrapper<>();
        if (query.getMessageId() != null) w.eq(MessagePushLogEntity::getMessageId, query.getMessageId());
        if (query.getUserId() != null) w.eq(MessagePushLogEntity::getUserId, query.getUserId());
        if (StringUtils.hasText(query.getChannel())) w.eq(MessagePushLogEntity::getChannel, query.getChannel());
        if (StringUtils.hasText(query.getPushStatus())) w.eq(MessagePushLogEntity::getPushStatus, query.getPushStatus());
        w.orderByDesc(MessagePushLogEntity::getCreateTime);
        Page<MessagePushLogEntity> page = pushLogMapper.selectPage(new Page<>(query.getPage(), query.getPageSize()), w);
        List<MessagePushLogVO> list = page.getRecords().stream().map(this::toPushLogVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), list);
    }

    @Override
    public PageResult<MessageBroadcastTaskVO> listBroadcastTasks(MessageQueryDTO query) {
        LambdaQueryWrapper<MessageBroadcastTaskEntity> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getStatus())) w.eq(MessageBroadcastTaskEntity::getStatus, query.getStatus());
        w.orderByDesc(MessageBroadcastTaskEntity::getCreateTime);
        Page<MessageBroadcastTaskEntity> page = broadcastTaskMapper.selectPage(new Page<>(query.getPage(), query.getPageSize()), w);
        List<MessageBroadcastTaskVO> list = page.getRecords().stream().map(this::toBroadcastVO).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), list);
    }

    @Override
    public MessageCenterStatsVO getCenterStats() {
        MessageCenterStatsVO stats = new MessageCenterStatsVO();
        stats.setTotalMessages(messageMapper.selectCount(null));
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        stats.setTodayMessages(messageMapper.selectCount(new LambdaQueryWrapper<MessageEntity>()
                .ge(MessageEntity::getCreateTime, todayStart)));
        stats.setPendingBroadcasts(broadcastTaskMapper.selectCount(new LambdaQueryWrapper<MessageBroadcastTaskEntity>()
                .in(MessageBroadcastTaskEntity::getStatus,
                        BroadcastTaskStatusEnum.PENDING.name(), BroadcastTaskStatusEnum.PROCESSING.name())));
        stats.setFailedPushes(pushLogMapper.selectCount(new LambdaQueryWrapper<MessagePushLogEntity>()
                .eq(MessagePushLogEntity::getPushStatus, PushStatusEnum.FAILED.name())));
        stats.setTemplateCount(templateMapper.selectCount(null));

        Map<String, Long> typeDist = new LinkedHashMap<>();
        for (MessageTypeEnum type : MessageTypeEnum.values()) {
            long cnt = messageMapper.selectCount(new LambdaQueryWrapper<MessageEntity>()
                    .eq(MessageEntity::getMessageType, type.name()));
            typeDist.put(type.getLabel(), cnt);
        }
        stats.setTypeDistribution(typeDist);

        Map<String, Long> channelDist = new LinkedHashMap<>();
        for (MessageChannelEnum ch : MessageChannelEnum.values()) {
            long cnt = pushLogMapper.selectCount(new LambdaQueryWrapper<MessagePushLogEntity>()
                    .eq(MessagePushLogEntity::getChannel, ch.name()));
            channelDist.put(ch.name(), cnt);
        }
        stats.setChannelDistribution(channelDist);
        return stats;
    }

    @Override
    public PageResult<InboxMessageVO> listInbox(Long userId, InboxQueryDTO query) {
        LambdaQueryWrapper<MessageUserStatusEntity> w = new LambdaQueryWrapper<>();
        w.eq(MessageUserStatusEntity::getUserId, userId).eq(MessageUserStatusEntity::getDeleted, 0);
        if (StringUtils.hasText(query.getMessageType())) w.eq(MessageUserStatusEntity::getMessageType, query.getMessageType());
        if (query.getReadStatus() != null) w.eq(MessageUserStatusEntity::getReadStatus, query.getReadStatus());
        w.orderByDesc(MessageUserStatusEntity::getCreateTime);
        Page<MessageUserStatusEntity> page = userStatusMapper.selectPage(new Page<>(query.getPage(), query.getPageSize()), w);
        List<InboxMessageVO> list = page.getRecords().stream().map(s -> {
            MessageEntity msg = messageMapper.selectById(s.getMessageId());
            return toInboxVO(msg, s);
        }).collect(Collectors.toList());
        return PageResult.of(page.getTotal(), list);
    }

    @Override
    public InboxMessageVO getInboxDetail(Long userId, Long statusId) {
        MessageUserStatusEntity status = userStatusMapper.selectById(statusId);
        if (status == null || !status.getUserId().equals(userId) || status.getDeleted() == 1) {
            throw new BizException(ResultCodeEnum.ORDER_NOT_FOUND);
        }
        MessageEntity msg = messageMapper.selectById(status.getMessageId());
        return toInboxVO(msg, status);
    }

    @Override
    public UnreadCountVO getUnreadCount(Long userId) {
        return pushService.buildUnreadCount(userId);
    }

    @Override
    @Transactional
    public void markRead(Long userId, Long statusId) {
        MessageUserStatusEntity status = userStatusMapper.selectById(statusId);
        if (status == null || !status.getUserId().equals(userId)) return;
        if (status.getReadStatus() == 0) {
            status.setReadStatus(1);
            status.setReadAt(LocalDateTime.now());
            status.setUpdateTime(LocalDateTime.now());
            userStatusMapper.updateById(status);
            redisCache.decrementUnread(userId);
            pushService.pushUnreadCount(userId);
        }
    }

    @Override
    @Transactional
    public void markAllRead(Long userId, String messageType) {
        LambdaQueryWrapper<MessageUserStatusEntity> w = new LambdaQueryWrapper<>();
        w.eq(MessageUserStatusEntity::getUserId, userId)
                .eq(MessageUserStatusEntity::getDeleted, 0)
                .eq(MessageUserStatusEntity::getReadStatus, 0);
        if (StringUtils.hasText(messageType)) w.eq(MessageUserStatusEntity::getMessageType, messageType);
        List<MessageUserStatusEntity> list = userStatusMapper.selectList(w);
        for (MessageUserStatusEntity s : list) {
            s.setReadStatus(1);
            s.setReadAt(LocalDateTime.now());
            s.setUpdateTime(LocalDateTime.now());
            userStatusMapper.updateById(s);
        }
        redisCache.clearUnreadCache(userId);
        pushService.pushUnreadCount(userId);
    }

    @Override
    @Transactional
    public void deleteInbox(Long userId, Long statusId) {
        MessageUserStatusEntity status = userStatusMapper.selectById(statusId);
        if (status == null || !status.getUserId().equals(userId)) return;
        status.setDeleted(1);
        status.setUpdateTime(LocalDateTime.now());
        userStatusMapper.updateById(status);
        if (status.getReadStatus() == 0) {
            redisCache.decrementUnread(userId);
            pushService.pushUnreadCount(userId);
        }
    }

    @Override
    @Transactional
    public void processDelayedMessages() {
        List<MessageEntity> pending = messageMapper.selectList(new LambdaQueryWrapper<MessageEntity>()
                .eq(MessageEntity::getStatus, MessageStatusEnum.PENDING.name())
                .and(w -> w.isNull(MessageEntity::getScheduledAt)
                        .or().le(MessageEntity::getScheduledAt, LocalDateTime.now())));
        for (MessageEntity message : pending) {
            message.setStatus(MessageStatusEnum.SENT.name());
            message.setSentAt(LocalDateTime.now());
            message.setUpdateTime(LocalDateTime.now());
            messageMapper.updateById(message);

            if (MessageTargetTypeEnum.SINGLE.name().equals(message.getTargetType())) {
                List<Long> ids = userResolver.parseUserIds(message.getTargetUserIds());
                if (!ids.isEmpty()) {
                    dispatchToUser(message, ids.get(0));
                }
            } else {
                MessageBroadcastTaskEntity task = broadcastTaskMapper.selectOne(
                        new LambdaQueryWrapper<MessageBroadcastTaskEntity>()
                                .eq(MessageBroadcastTaskEntity::getMessageId, message.getId())
                                .last("LIMIT 1"));
                if (task != null && BroadcastTaskStatusEnum.PENDING.name().equals(task.getStatus())) {
                    processTaskBatch(task, message);
                }
            }
        }
    }

    @Override
    @Transactional
    public void processBroadcastTasks() {
        List<MessageBroadcastTaskEntity> tasks = broadcastTaskMapper.selectList(
                new LambdaQueryWrapper<MessageBroadcastTaskEntity>()
                        .in(MessageBroadcastTaskEntity::getStatus,
                                BroadcastTaskStatusEnum.PENDING.name(),
                                BroadcastTaskStatusEnum.PROCESSING.name())
                        .and(w -> w.isNull(MessageBroadcastTaskEntity::getScheduledAt)
                                .or().le(MessageBroadcastTaskEntity::getScheduledAt, LocalDateTime.now())));
        for (MessageBroadcastTaskEntity task : tasks) {
            MessageEntity message = messageMapper.selectById(task.getMessageId());
            if (message == null) continue;
            processTaskBatch(task, message);
        }
    }

    private void processTaskBatch(MessageBroadcastTaskEntity task, MessageEntity message) {
        if (task.getStartedAt() == null) {
            task.setStartedAt(LocalDateTime.now());
            task.setStatus(BroadcastTaskStatusEnum.PROCESSING.name());
        }
        List<Long> allUserIds = resolveTargetUserIds(task);
        if (task.getTotalCount() == 0) {
            task.setTotalCount(allUserIds.size());
        }
        int offset = task.getCursorOffset() != null ? task.getCursorOffset() : 0;
        int end = Math.min(offset + BROADCAST_BATCH_SIZE, allUserIds.size());
        if (offset >= allUserIds.size()) {
            task.setStatus(BroadcastTaskStatusEnum.DONE.name());
            task.setFinishedAt(LocalDateTime.now());
            task.setUpdateTime(LocalDateTime.now());
            broadcastTaskMapper.updateById(task);
            return;
        }
        List<Long> batch = allUserIds.subList(offset, end);
        int failed = 0;
        for (Long userId : batch) {
            try {
                dispatchToUser(message, userId);
            } catch (Exception ex) {
                failed++;
            }
        }
        task.setSentCount((task.getSentCount() != null ? task.getSentCount() : 0) + batch.size() - failed);
        task.setFailedCount((task.getFailedCount() != null ? task.getFailedCount() : 0) + failed);
        task.setCursorOffset(end);
        if (end >= allUserIds.size()) {
            task.setStatus(BroadcastTaskStatusEnum.DONE.name());
            task.setFinishedAt(LocalDateTime.now());
        }
        task.setUpdateTime(LocalDateTime.now());
        broadcastTaskMapper.updateById(task);
    }

    private List<Long> resolveTargetUserIds(MessageBroadcastTaskEntity task) {
        if (MessageTargetTypeEnum.BATCH.name().equals(task.getTargetType())) {
            return userResolver.parseUserIds(task.getTargetIdsJson());
        }
        if (MessageTargetTypeEnum.ALL.name().equals(task.getTargetType())) {
            return userResolver.resolveAllActiveUserIds();
        }
        if (MessageTargetTypeEnum.TAG.name().equals(task.getTargetType())) {
            return userResolver.resolveByTag(task.getTargetTag());
        }
        return Collections.emptyList();
    }

    private void createBroadcastTask(MessageEntity message, MessageSendDTO dto) {
        if (MessageTargetTypeEnum.SINGLE.name().equals(message.getTargetType())) {
            return;
        }
        MessageBroadcastTaskEntity task = new MessageBroadcastTaskEntity();
        task.setId(snowflakeIdGenerator.nextId());
        task.setTaskNo("MBT" + snowflakeIdGenerator.nextId());
        task.setMessageId(message.getId());
        task.setTargetType(message.getTargetType());
        task.setTargetTag(message.getTargetTag());
        task.setTargetIdsJson(message.getTargetUserIds());
        task.setTotalCount(0);
        task.setSentCount(0);
        task.setFailedCount(0);
        task.setCursorOffset(0);
        task.setScheduledAt(message.getScheduledAt());
        task.setStatus(BroadcastTaskStatusEnum.PENDING.name());
        task.setCreateTime(LocalDateTime.now());
        task.setUpdateTime(LocalDateTime.now());
        broadcastTaskMapper.insert(task);

        if (message.getScheduledAt() == null || !message.getScheduledAt().isAfter(LocalDateTime.now())) {
            processTaskBatch(task, message);
        }
    }

    private void dispatchToUser(MessageEntity message, Long userId) {
        Long exists = userStatusMapper.selectCount(new LambdaQueryWrapper<MessageUserStatusEntity>()
                .eq(MessageUserStatusEntity::getMessageId, message.getId())
                .eq(MessageUserStatusEntity::getUserId, userId));
        if (exists != null && exists > 0) return;

        MessageUserStatusEntity status = new MessageUserStatusEntity();
        status.setId(snowflakeIdGenerator.nextId());
        status.setMessageId(message.getId());
        status.setUserId(userId);
        status.setUsername(userResolver.usernameOf(userId));
        status.setMessageType(message.getMessageType());
        status.setTitle(message.getTitle());
        status.setReadStatus(0);
        status.setDeleted(0);
        status.setCreateTime(LocalDateTime.now());
        status.setUpdateTime(LocalDateTime.now());
        userStatusMapper.insert(status);
        pushService.pushToUser(message, status);
    }

    private MessageTemplateEntity resolveTemplate(MessageSendDTO dto) {
        if (dto.getTemplateId() != null) {
            return templateMapper.selectById(dto.getTemplateId());
        }
        if (StringUtils.hasText(dto.getTemplateCode())) {
            return templateMapper.selectOne(new LambdaQueryWrapper<MessageTemplateEntity>()
                    .eq(MessageTemplateEntity::getTemplateCode, dto.getTemplateCode())
                    .last("LIMIT 1"));
        }
        return null;
    }

    private Map<String, String> enrichVariables(Long userId, Map<String, String> variables) {
        Map<String, String> vars = variables != null ? new HashMap<>(variables) : new HashMap<>();
        vars.putIfAbsent("username", userResolver.usernameOf(userId));
        vars.putIfAbsent("time", LocalDateTime.now().toString());
        return vars;
    }

    private MessageTemplateVO toTemplateVO(MessageTemplateEntity e) {
        MessageTemplateVO vo = new MessageTemplateVO();
        vo.setId(e.getId());
        vo.setTemplateCode(e.getTemplateCode());
        vo.setTemplateName(e.getTemplateName());
        vo.setMessageType(e.getMessageType());
        vo.setMessageTypeLabel(MessageTypeEnum.labelOf(e.getMessageType()));
        vo.setTitleTemplate(e.getTitleTemplate());
        vo.setContentTemplate(e.getContentTemplate());
        vo.setDefaultChannel(e.getDefaultChannel());
        vo.setStatus(e.getStatus());
        vo.setStatusLabel(e.getStatus() == 1 ? "启用" : "禁用");
        vo.setRemark(e.getRemark());
        vo.setCreateTime(e.getCreateTime());
        vo.setUpdateTime(e.getUpdateTime());
        return vo;
    }

    private MessageVO toMessageVO(MessageEntity e) {
        MessageVO vo = new MessageVO();
        vo.setId(e.getId());
        vo.setMessageNo(e.getMessageNo());
        vo.setTemplateId(e.getTemplateId());
        vo.setMessageType(e.getMessageType());
        vo.setMessageTypeLabel(MessageTypeEnum.labelOf(e.getMessageType()));
        vo.setTitle(e.getTitle());
        vo.setContent(e.getContent());
        vo.setBizType(e.getBizType());
        vo.setBizOrderNo(e.getBizOrderNo());
        vo.setSenderType(e.getSenderType());
        vo.setTargetType(e.getTargetType());
        vo.setTargetTag(e.getTargetTag());
        vo.setPriority(e.getPriority());
        vo.setStatus(e.getStatus());
        vo.setStatusLabel(statusLabel(e.getStatus()));
        vo.setScheduledAt(e.getScheduledAt());
        vo.setSentAt(e.getSentAt());
        vo.setCreateTime(e.getCreateTime());
        return vo;
    }

    private InboxMessageVO toInboxVO(MessageEntity msg, MessageUserStatusEntity s) {
        InboxMessageVO vo = new InboxMessageVO();
        vo.setId(s.getId());
        vo.setMessageId(s.getMessageId());
        vo.setMessageType(s.getMessageType());
        vo.setMessageTypeLabel(MessageTypeEnum.labelOf(s.getMessageType()));
        vo.setTitle(s.getTitle());
        vo.setReadStatus(s.getReadStatus());
        vo.setReadStatusLabel(s.getReadStatus() == 1 ? "已读" : "未读");
        vo.setReadAt(s.getReadAt());
        vo.setCreateTime(s.getCreateTime());
        if (msg != null) {
            vo.setContent(msg.getContent());
            if (!StringUtils.hasText(vo.getTitle())) vo.setTitle(msg.getTitle());
        }
        return vo;
    }

    private MessagePushLogVO toPushLogVO(MessagePushLogEntity e) {
        MessagePushLogVO vo = new MessagePushLogVO();
        vo.setId(e.getId());
        vo.setMessageId(e.getMessageId());
        MessageEntity msg = messageMapper.selectById(e.getMessageId());
        if (msg != null) vo.setMessageNo(msg.getMessageNo());
        vo.setUserId(e.getUserId());
        vo.setUsername(userResolver.usernameOf(e.getUserId()));
        vo.setChannel(e.getChannel());
        vo.setPushStatus(e.getPushStatus());
        vo.setPushStatusLabel(e.getPushStatus());
        vo.setErrorMsg(e.getErrorMsg());
        vo.setPushedAt(e.getPushedAt());
        vo.setCreateTime(e.getCreateTime());
        return vo;
    }

    private MessageBroadcastTaskVO toBroadcastVO(MessageBroadcastTaskEntity e) {
        MessageBroadcastTaskVO vo = new MessageBroadcastTaskVO();
        vo.setId(e.getId());
        vo.setTaskNo(e.getTaskNo());
        vo.setMessageId(e.getMessageId());
        MessageEntity msg = messageMapper.selectById(e.getMessageId());
        if (msg != null) {
            vo.setMessageNo(msg.getMessageNo());
            vo.setTitle(msg.getTitle());
        }
        vo.setTargetType(e.getTargetType());
        vo.setTargetTag(e.getTargetTag());
        vo.setTotalCount(e.getTotalCount());
        vo.setSentCount(e.getSentCount());
        vo.setFailedCount(e.getFailedCount());
        vo.setStatus(e.getStatus());
        vo.setStatusLabel(e.getStatus());
        vo.setScheduledAt(e.getScheduledAt());
        vo.setStartedAt(e.getStartedAt());
        vo.setFinishedAt(e.getFinishedAt());
        vo.setCreateTime(e.getCreateTime());
        return vo;
    }

    private String statusLabel(String status) {
        if (MessageStatusEnum.SENT.name().equals(status)) return "已发送";
        if (MessageStatusEnum.PENDING.name().equals(status)) return "待发送";
        if (MessageStatusEnum.CANCELLED.name().equals(status)) return "已取消";
        return status;
    }
}
