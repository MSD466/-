package com.graduation.resume.controller;

import com.graduation.resume.common.Result;
import com.graduation.resume.entity.AiChatMessage;
import com.graduation.resume.entity.AiChatSession;
import com.graduation.resume.security.UserContext;
import com.graduation.resume.service.AiChatService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class AiChatController {
    private final AiChatService aiChatService;

    public AiChatController(AiChatService aiChatService) {
        this.aiChatService = aiChatService;
    }

    @GetMapping("/sessions")
    public Result<List<AiChatSession>> listSessions() {
        return Result.ok(aiChatService.listSessions(UserContext.getUserId()));
    }

    @PostMapping("/sessions")
    public Result<AiChatSession> createSession(@RequestBody(required = false) Map<String, String> body) {
        String title = body != null ? body.get("title") : null;
        return Result.ok(aiChatService.createSession(UserContext.getUserId(), title));
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public Result<List<AiChatMessage>> listMessages(@PathVariable Long sessionId) {
        return Result.ok(aiChatService.listMessages(sessionId));
    }

    @PostMapping("/sessions/{sessionId}/messages")
    public Result<AiChatMessage> sendMessage(@PathVariable Long sessionId, @RequestBody Map<String, String> body) {
        return Result.ok(aiChatService.sendMessage(sessionId, body.get("content")));
    }
}
