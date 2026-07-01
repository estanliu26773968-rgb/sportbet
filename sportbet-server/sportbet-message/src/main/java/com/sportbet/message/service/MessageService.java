package com.sportbet.message.service;

import com.sportbet.common.result.PageResult;
import com.sportbet.message.domain.dto.*;
import com.sportbet.message.domain.vo.*;

import java.util.List;

public interface MessageService {

    List<MessageTemplateVO> listTemplates();

    void saveTemplate(MessageTemplateSaveDTO dto);

    void deleteTemplate(Long id);

    Long sendMessage(MessageSendDTO dto, Long senderId);

    PageResult<MessageVO> listMessages(MessageQueryDTO query);

    PageResult<MessagePushLogVO> listPushLogs(PushLogQueryDTO query);

    PageResult<MessageBroadcastTaskVO> listBroadcastTasks(MessageQueryDTO query);

    MessageCenterStatsVO getCenterStats();

    PageResult<InboxMessageVO> listInbox(Long userId, InboxQueryDTO query);

    InboxMessageVO getInboxDetail(Long userId, Long statusId);

    UnreadCountVO getUnreadCount(Long userId);

    void markRead(Long userId, Long statusId);

    void markAllRead(Long userId, String messageType);

    void deleteInbox(Long userId, Long statusId);

    void processDelayedMessages();

    void processBroadcastTasks();

    void sendByTemplate(String templateCode, Long userId, java.util.Map<String, String> variables);
}
