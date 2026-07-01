package com.sportbet.message.service;

import com.sportbet.message.domain.entity.MessageEntity;
import com.sportbet.message.domain.entity.MessageUserStatusEntity;
import com.sportbet.message.domain.vo.InboxMessageVO;
import com.sportbet.message.domain.vo.UnreadCountVO;

public interface MessagePushService {

    void pushToUser(MessageEntity message, MessageUserStatusEntity status);

    void pushUnreadCount(Long userId);

    UnreadCountVO buildUnreadCount(Long userId);
}
