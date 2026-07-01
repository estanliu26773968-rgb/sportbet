package com.sportbet.message.scheduler;

import com.sportbet.message.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MessageScheduler {

    private final MessageService messageService;

    @Scheduled(cron = "0 * * * * ?")
    public void sendDelayedMessages() {
        try {
            messageService.processDelayedMessages();
        } catch (Exception ex) {
            log.error("处理延迟消息失败", ex);
        }
    }

    @Scheduled(cron = "0 */5 * * * ?")
    public void batchPush() {
        try {
            messageService.processBroadcastTasks();
            log.debug("批量推送任务已执行");
        } catch (Exception ex) {
            log.error("批量推送失败", ex);
        }
    }
}
