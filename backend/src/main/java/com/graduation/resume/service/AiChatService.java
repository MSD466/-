package com.graduation.resume.service;

import com.graduation.resume.entity.AiChatMessage;
import com.graduation.resume.entity.AiChatSession;
import com.graduation.resume.mapper.AiChatMapper;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * AI 多轮求职问答服务
 */
@Service
public class AiChatService {

    private static final String CAREER_SYSTEM_PROMPT =
            "你是智能求职招聘平台的 AI 职业规划与面试辅导专家。请用清晰、结构化、务实的中文回答用户关于简历优化、技术面试准备、薪资谈判及防骗辨别的问题。";

    private final AiChatMapper aiChatMapper;
    private final DeepSeekClient deepSeekClient;

    public AiChatService(AiChatMapper aiChatMapper, DeepSeekClient deepSeekClient) {
        this.aiChatMapper = aiChatMapper;
        this.deepSeekClient = deepSeekClient;
    }

    public AiChatSession createSession(Long userId, String title) {
        AiChatSession session = new AiChatSession();
        session.setUserId(userId);
        session.setTitle(title != null && !title.isBlank() ? title : "AI 求职咨询会话");
        aiChatMapper.insertSession(session);
        return session;
    }

    public List<AiChatSession> listSessions(Long userId) {
        return aiChatMapper.findSessionsByUser(userId);
    }

    public List<AiChatMessage> listMessages(Long sessionId) {
        return aiChatMapper.findMessagesBySession(sessionId);
    }

    public AiChatMessage sendMessage(Long sessionId, String userContent) {
        AiChatMessage userMsg = new AiChatMessage();
        userMsg.setSessionId(sessionId);
        userMsg.setRole("user");
        userMsg.setContent(userContent);
        aiChatMapper.insertMessage(userMsg);

        List<AiChatMessage> history = aiChatMapper.findMessagesBySession(sessionId);
        List<Map<String, String>> payload = new ArrayList<>();
        payload.add(Map.of("role", "system", "content", CAREER_SYSTEM_PROMPT));
        int start = Math.max(0, history.size() - 10);
        for (int i = start; i < history.size(); i++) {
            AiChatMessage m = history.get(i);
            payload.add(Map.of("role", m.getRole(), "content", m.getContent()));
        }

        String reply = deepSeekClient.chatMessages(payload)
                .orElseGet(() -> buildOfflineReply(userContent));

        AiChatMessage assistantMsg = new AiChatMessage();
        assistantMsg.setSessionId(sessionId);
        assistantMsg.setRole("assistant");
        assistantMsg.setContent(reply);
        aiChatMapper.insertMessage(assistantMsg);
        return assistantMsg;
    }

    private String buildOfflineReply(String question) {
        if (question.contains("简历")) {
            return "【简历优化建议（本地知识库模式）】\n1. 采用 STAR 法则量化项目成果（如将查询响应时间降低 45%）；\n2. 将核心技能标签与目标岗位 JD 中的必备技能对齐；\n3. 建议上传 PDF/Word 至本系统“简历校对工作台”查看结构化抽取与人岗缺失技能报告。";
        }
        if (question.contains("面试")) {
            return "【面试准备建议（本地知识库模式）】\n1. 重点梳理简历中排名第一的项目架构、核心难点与个人贡献；\n2. 针对 Java/Spring Boot 岗位重点复习 MySQL 索引优化、事务隔离、Redis 缓存与并发基础；\n3. 准备 2 个反问面试官的业务或团队工程实践问题。";
        }
        return "【AI 求职助手（本地降级模式）】已收到您的提问：“" + question + "”。当前未配置 DeepSeek API Key，配置环境变量 `DEEPSEEK_API_KEY` 后即可启用完整多轮大模型深度推理。建议结合本平台的“岗位匹配中心”与“虚假招聘话术检测”功能辅助求职决策。";
    }
}
