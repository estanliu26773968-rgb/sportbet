package com.sportbet.message.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.message.domain.dto.InboxQueryDTO;
import com.sportbet.message.domain.vo.InboxMessageVO;
import com.sportbet.message.domain.vo.UnreadCountVO;
import com.sportbet.message.service.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Message", description = "用户消息中心")
@RestController
@RequestMapping("/api/message")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @Operation(summary = "收件箱列表")
    @GetMapping("/inbox")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public Result<PageResult<InboxMessageVO>> inbox(InboxQueryDTO query) {
        if (query == null) query = new InboxQueryDTO();
        return Result.success(messageService.listInbox(currentUserId(), query));
    }

    @Operation(summary = "消息详情")
    @GetMapping("/{statusId}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public Result<InboxMessageVO> detail(@PathVariable Long statusId) {
        return Result.success(messageService.getInboxDetail(currentUserId(), statusId));
    }

    @Operation(summary = "未读数")
    @GetMapping("/unread-count")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public Result<UnreadCountVO> unreadCount() {
        return Result.success(messageService.getUnreadCount(currentUserId()));
    }

    @Operation(summary = "标记已读")
    @PostMapping("/{statusId}/read")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public Result<Void> markRead(@PathVariable Long statusId) {
        messageService.markRead(currentUserId(), statusId);
        return Result.success();
    }

    @Operation(summary = "全部已读")
    @PostMapping("/read-all")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public Result<Void> markAllRead(@RequestParam(required = false) String messageType) {
        messageService.markAllRead(currentUserId(), messageType);
        return Result.success();
    }

    @Operation(summary = "删除消息")
    @PostMapping("/{statusId}/delete")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long statusId) {
        messageService.deleteInbox(currentUserId(), statusId);
        return Result.success();
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
