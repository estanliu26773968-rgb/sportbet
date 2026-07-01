package com.sportbet.message.controller;

import com.sportbet.common.result.PageResult;
import com.sportbet.common.result.Result;
import com.sportbet.message.domain.dto.*;
import com.sportbet.message.domain.vo.*;
import com.sportbet.message.security.MessageSecurityExpressions;
import com.sportbet.message.service.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "AdminMessage", description = "消息中心管理")
@RestController
@RequestMapping("/api/admin/message")
public class AdminMessageController {

    private final MessageService messageService;

    public AdminMessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @Operation(summary = "消息中心统计")
    @GetMapping("/stats")
    @PreAuthorize(MessageSecurityExpressions.READ)
    public Result<MessageCenterStatsVO> stats() {
        return Result.success(messageService.getCenterStats());
    }

    @Operation(summary = "模板列表")
    @GetMapping("/template/list")
    @PreAuthorize(MessageSecurityExpressions.READ)
    public Result<List<MessageTemplateVO>> listTemplates() {
        return Result.success(messageService.listTemplates());
    }

    @Operation(summary = "保存模板")
    @PostMapping("/template/save")
    @PreAuthorize(MessageSecurityExpressions.WRITE)
    public Result<Void> saveTemplate(@RequestBody MessageTemplateSaveDTO dto) {
        messageService.saveTemplate(dto);
        return Result.success();
    }

    @Operation(summary = "删除模板")
    @DeleteMapping("/template/{id}")
    @PreAuthorize(MessageSecurityExpressions.WRITE)
    public Result<Void> deleteTemplate(@PathVariable Long id) {
        messageService.deleteTemplate(id);
        return Result.success();
    }

    @Operation(summary = "发送消息")
    @PostMapping("/send")
    @PreAuthorize(MessageSecurityExpressions.SEND)
    public Result<Long> send(@RequestBody MessageSendDTO dto) {
        return Result.success(messageService.sendMessage(dto, currentUserId()));
    }

    @Operation(summary = "消息列表")
    @GetMapping("/list")
    @PreAuthorize(MessageSecurityExpressions.READ)
    public Result<PageResult<MessageVO>> list(MessageQueryDTO query) {
        if (query == null) query = new MessageQueryDTO();
        return Result.success(messageService.listMessages(query));
    }

    @Operation(summary = "推送日志")
    @GetMapping("/log/list")
    @PreAuthorize(MessageSecurityExpressions.READ)
    public Result<PageResult<MessagePushLogVO>> logs(PushLogQueryDTO query) {
        if (query == null) query = new PushLogQueryDTO();
        return Result.success(messageService.listPushLogs(query));
    }

    @Operation(summary = "广播任务列表")
    @GetMapping("/broadcast/list")
    @PreAuthorize(MessageSecurityExpressions.READ)
    public Result<PageResult<MessageBroadcastTaskVO>> broadcasts(MessageQueryDTO query) {
        if (query == null) query = new MessageQueryDTO();
        return Result.success(messageService.listBroadcastTasks(query));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return Long.parseLong(authentication.getPrincipal().toString());
    }
}
