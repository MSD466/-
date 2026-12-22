package com.graduation.resume.controller;

import com.graduation.resume.common.Result;
import com.graduation.resume.entity.DirectMessage;
import com.graduation.resume.entity.RiskAuditLog;
import com.graduation.resume.security.RequireRole;
import com.graduation.resume.security.UserContext;
import com.graduation.resume.service.DirectChatService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 「立即沟通」人企直聊控制器
 */
@RestController
@RequestMapping("/api/direct-chat")
public class DirectChatController {

    private final DirectChatService directChatService;

    public DirectChatController(DirectChatService directChatService) {
        this.directChatService = directChatService;
    }

    @GetMapping("/conversations")
    @RequireRole({"JOB_SEEKER", "ENTERPRISE"})
    public Result<List<Map<String, Object>>> conversations() {
        return Result.ok(directChatService.listConversations(UserContext.getUserId()));
    }

    @GetMapping("/context")
    @RequireRole({"JOB_SEEKER", "ENTERPRISE"})
    public Result<Map<String, Object>> context(@RequestParam Long peerUserId,
                                               @RequestParam(required = false) Long jobId,
                                               @RequestParam(required = false) Long resumeId) {
        return Result.ok(directChatService.getConversationContext(
                UserContext.getUserId(), peerUserId, jobId, resumeId));
    }

    @GetMapping("/messages")
    @RequireRole({"JOB_SEEKER", "ENTERPRISE"})
    public Result<List<DirectMessage>> messages(@RequestParam Long peerUserId,
                                                @RequestParam(required = false) Long jobId) {
        return Result.ok(directChatService.getMessagesAndMarkRead(UserContext.getUserId(), peerUserId, jobId));
    }

    @PostMapping("/messages")
    @RequireRole({"JOB_SEEKER", "ENTERPRISE"})
    public Result<DirectMessage> send(@RequestBody Map<String, Object> body) {
        Long receiverId = toLong(body.get("receiverId"));
        Long jobId = toLong(body.get("jobId"));
        Long resumeId = toLong(body.get("resumeId"));
        String content = body.get("content") != null ? body.get("content").toString() : "";
        String msgType = body.get("msgType") != null ? body.get("msgType").toString() : "TEXT";
        return Result.ok(directChatService.sendMessage(
                UserContext.getUserId(), receiverId, jobId, resumeId, content, msgType));
    }

    @PostMapping("/messages/{id}/recall")
    @RequireRole({"JOB_SEEKER", "ENTERPRISE"})
    public Result<DirectMessage> recall(@PathVariable Long id) {
        return Result.ok("消息已撤回", directChatService.recallMessage(UserContext.getUserId(), id));
    }

    @PostMapping("/read")
    @RequireRole({"JOB_SEEKER", "ENTERPRISE"})
    public Result<Void> markRead(@RequestBody Map<String, Object> body) {
        directChatService.markConversationRead(
                UserContext.getUserId(), toLong(body.get("peerUserId")), toLong(body.get("jobId")));
        return Result.ok();
    }

    @GetMapping("/unread-count")
    public Result<Map<String, Integer>> unreadCount() {
        int count = directChatService.getTotalUnreadCount(UserContext.getUserId());
        return Result.ok(Map.of("unreadCount", count));
    }

    /**
     * AI 一键生成高回复率定制打招呼语
     */
    @PostMapping("/ai-greeting")
    @RequireRole({"JOB_SEEKER", "ENTERPRISE"})
    public Result<Map<String, Object>> aiGreeting(@RequestBody Map<String, Object> body) {
        Long peerUserId = toLong(body.get("peerUserId"));
        Long jobId = toLong(body.get("jobId"));
        Long resumeId = toLong(body.get("resumeId"));
        String style = body.get("style") != null ? body.get("style").toString() : "PROFESSIONAL";
        return Result.ok(directChatService.generateAiGreeting(
                UserContext.getUserId(), UserContext.getRole(), peerUserId, jobId, resumeId, style));
    }

    /**
     * 聊天记录一键 AI 防骗检测（直连虚假招聘风控引擎）
     */
    @PostMapping("/risk-check")
    @RequireRole({"JOB_SEEKER", "ENTERPRISE"})
    public Result<RiskAuditLog> riskCheck(@RequestBody Map<String, Object> body) {
        Long messageId = toLong(body.get("messageId"));
        String contentText = body.get("contentText") != null ? body.get("contentText").toString() : null;
        return Result.ok(directChatService.checkMessageRisk(UserContext.getUserId(), messageId, contentText));
    }

    private Long toLong(Object val) {
        if (val == null) return null;
        String s = val.toString().trim();
        if (s.isEmpty() || "null".equalsIgnoreCase(s)) return null;
        return Long.valueOf(s);
    }
}
