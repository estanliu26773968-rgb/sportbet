package com.sportbet.message.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.message.domain.entity.MessageEntity;
import com.sportbet.message.domain.entity.MessagePushLogEntity;
import com.sportbet.message.domain.entity.MessageUserStatusEntity;
import com.sportbet.message.domain.enums.MessageChannelEnum;
import com.sportbet.message.domain.enums.MessageTypeEnum;
import com.sportbet.message.domain.enums.PushStatusEnum;
import com.sportbet.message.domain.vo.InboxMessageVO;
import com.sportbet.message.domain.vo.UnreadCountVO;
import com.sportbet.message.mapper.MessagePushLogMapper;
import com.sportbet.message.mapper.MessageUserStatusMapper;
import com.sportbet.message.service.MessagePushService;
import com.sportbet.message.support.MessageRedisCache;
import com.sportbet.message.websocket.MessageWebSocketHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MessagePushServiceImpl implements MessagePushService {

    private final MessagePushLogMapper pushLogMapper;
    private final MessageUserStatusMapper userStatusMapper;
    private final MessageWebSocketHandler webSocketHandler;
    private final MessageRedisCache redisCache;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    @Override
    public void pushToUser(MessageEntity message, MessageUserStatusEntity status) {
        logPush(message.getId(), status.getUserId(), MessageChannelEnum.INBOX.name(), PushStatusEnum.SUCCESS.name(), null);

        InboxMessageVO inbox = toInboxVO(message, status);
        boolean wsOk = tryWebSocketPush(message, status, inbox);
        logPush(message.getId(), status.getUserId(), MessageChannelEnum.WEBSOCKET.name(),
                wsOk ? PushStatusEnum.SUCCESS.name() : PushStatusEnum.FAILED.name(),
                wsOk ? null : "用户未在线");

        redisCache.incrementUnread(status.getUserId());
        pushUnreadCount(status.getUserId());

        if (isHighPriorityAlert(message)) {
            webSocketHandler.pushAlert(status.getUserId(), message.getTitle(), message.getContent());
        }
    }

    @Override
    public void pushUnreadCount(Long userId) {
        webSocketHandler.pushUnreadCount(userId, buildUnreadCount(userId));
    }

    @Override
    public UnreadCountVO buildUnreadCount(Long userId) {
        int cached = redisCache.getUnreadCount(userId);
        UnreadCountVO vo = new UnreadCountVO();
        Map<String, Integer> byType = new HashMap<>();
        int total = 0;

        List<MessageUserStatusEntity> unreadList = userStatusMapper.selectList(
                new LambdaQueryWrapper<MessageUserStatusEntity>()
                        .eq(MessageUserStatusEntity::getUserId, userId)
                        .eq(MessageUserStatusEntity::getDeleted, 0)
                        .eq(MessageUserStatusEntity::getReadStatus, 0));

        for (MessageUserStatusEntity item : unreadList) {
            byType.merge(item.getMessageType(), 1, Integer::sum);
            total++;
        }

        vo.setTotal(cached >= 0 ? cached : total);
        if (cached < 0) {
            redisCache.setUnreadCount(userId, total);
        }
        vo.setByType(byType);
        return vo;
    }

    private boolean tryWebSocketPush(MessageEntity message, MessageUserStatusEntity status, InboxMessageVO inbox) {
        try {
            webSocketHandler.pushNewMessage(status.getUserId(), inbox);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private boolean isHighPriorityAlert(MessageEntity message) {
        return message.getPriority() != null && message.getPriority() >= 5
                || "RISK".equals(message.getMessageType())
                || "FINANCE".equals(message.getMessageType());
    }

    private void logPush(Long messageId, Long userId, String channel, String status, String error) {
        MessagePushLogEntity log = new MessagePushLogEntity();
        log.setId(snowflakeIdGenerator.nextId());
        log.setMessageId(messageId);
        log.setUserId(userId);
        log.setChannel(channel);
        log.setPushStatus(status);
        log.setErrorMsg(error != null ? error : "");
        log.setPushedAt(LocalDateTime.now());
        log.setCreateTime(LocalDateTime.now());
        pushLogMapper.insert(log);
    }

    private InboxMessageVO toInboxVO(MessageEntity message, MessageUserStatusEntity status) {
        InboxMessageVO vo = new InboxMessageVO();
        vo.setId(status.getId());
        vo.setMessageId(message.getId());
        vo.setMessageType(message.getMessageType());
        vo.setMessageTypeLabel(MessageTypeEnum.labelOf(message.getMessageType()));
        vo.setTitle(message.getTitle());
        vo.setContent(message.getContent());
        vo.setReadStatus(status.getReadStatus());
        vo.setReadStatusLabel(status.getReadStatus() == 1 ? "已读" : "未读");
        vo.setReadAt(status.getReadAt());
        vo.setCreateTime(status.getCreateTime());
        return vo;
    }
}
