package com.graduation.resume.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.graduation.resume.entity.RiskAuditLog;
import com.graduation.resume.mapper.RiskAuditLogMapper;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 虚假招聘 AI 预检与话术风险识别服务
 */
@Service
public class RiskDetectionService {

    private static final Map<String, Integer> RISK_LEXICON = new LinkedHashMap<>();
    static {
        RISK_LEXICON.put("培训贷", 45);
        RISK_LEXICON.put("分期贷款", 45);
        RISK_LEXICON.put("岗前实训", 30);
        RISK_LEXICON.put("押金", 35);
        RISK_LEXICON.put("报名费", 35);
        RISK_LEXICON.put("体检费", 25);
        RISK_LEXICON.put("零基础", 20);
        RISK_LEXICON.put("包就业", 25);
        RISK_LEXICON.put("日结高薪", 30);
        RISK_LEXICON.put("刷单", 50);
        RISK_LEXICON.put("私下转账", 40);
        RISK_LEXICON.put("扣押身份证", 50);
    }

    private static final String RISK_SYSTEM_PROMPT = """
            你是互联网招聘风控专家，专门识别虚假招聘、培训贷（招转培）、收费押金、传销引流等求职诈骗风险。
            请分析给定岗位或招聘话术，严格返回 JSON：
            {
              "riskScore": 0-100的整数,
              "riskLevel": "LOW/MEDIUM/HIGH",
              "riskFlags": ["命中风险标签1", "标签2"],
              "analysis": "简明风险评估结论与防骗建议"
            }
            """;

    private final DeepSeekClient deepSeekClient;
    private final RiskAuditLogMapper riskAuditLogMapper;
    private final ObjectMapper objectMapper;

    public RiskDetectionService(DeepSeekClient deepSeekClient,
                                RiskAuditLogMapper riskAuditLogMapper,
                                ObjectMapper objectMapper) {
        this.deepSeekClient = deepSeekClient;
        this.riskAuditLogMapper = riskAuditLogMapper;
        this.objectMapper = objectMapper;
    }

    public RiskAuditLog analyzeAndRecord(String targetType, Long targetId, Long submittedBy, String contentText) {
        RiskAuditLog log = evaluate(contentText);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setSubmittedBy(submittedBy);
        log.setContentText(contentText);
        log.setReviewStatus("HIGH".equals(log.getAiRiskLevel()) ? "PENDING" : "CLEARED");
        riskAuditLogMapper.insert(log);
        return log;
    }

    public RiskAuditLog evaluate(String contentText) {
        String text = contentText == null ? "" : contentText;
        List<String> matchedFlags = new ArrayList<>();
        int ruleScore = 5;
        for (Map.Entry<String, Integer> e : RISK_LEXICON.entrySet()) {
            if (text.contains(e.getKey())) {
                matchedFlags.add(e.getKey());
                ruleScore += e.getValue();
            }
        }
        ruleScore = Math.min(100, ruleScore);

        Optional<String> llmOpt = deepSeekClient.chatJson(RISK_SYSTEM_PROMPT, "待检测招聘内容：\n" + text);
        RiskAuditLog result = new RiskAuditLog();
        if (llmOpt.isPresent()) {
            try {
                JsonNode node = objectMapper.readTree(llmOpt.get());
                int llmScore = node.path("riskScore").asInt(ruleScore);
                int finalScore = Math.min(100, Math.max(ruleScore, llmScore));
                result.setAiRiskScore(finalScore);
                result.setAiRiskLevel(scoreToLevel(finalScore));
                Set<String> allFlags = new LinkedHashSet<>(matchedFlags);
                if (node.has("riskFlags") && node.get("riskFlags").isArray()) {
                    node.get("riskFlags").forEach(f -> allFlags.add(f.asText()));
                }
                result.setRiskFlagsJson(objectMapper.writeValueAsString(allFlags));
                result.setAiAnalysis(node.path("analysis").asText("AI风控分析完成"));
                return result;
            } catch (Exception ignored) {
            }
        }

        result.setAiRiskScore(ruleScore);
        result.setAiRiskLevel(scoreToLevel(ruleScore));
        try {
            result.setRiskFlagsJson(objectMapper.writeValueAsString(matchedFlags));
        } catch (Exception ignored) {
            result.setRiskFlagsJson("[]");
        }
        if ("HIGH".equals(result.getAiRiskLevel())) {
            result.setAiAnalysis("【高风险预警】检测到涉嫌虚假招聘/收费/培训贷特征词 " + matchedFlags + "，已触发管理员人工复核队列。");
        } else if ("MEDIUM".equals(result.getAiRiskLevel())) {
            result.setAiAnalysis("【中风险提示】内容包含敏感营销特征 " + matchedFlags + "，建议核实企业资质与薪资构成。");
        } else {
            result.setAiAnalysis("未检测到明显虚假招聘或违规收费特征，预检通过。");
        }
        return result;
    }

    private String scoreToLevel(int score) {
        if (score >= 60) return "HIGH";
        if (score >= 30) return "MEDIUM";
        return "LOW";
    }
}
