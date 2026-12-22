package com.graduation.resume.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.graduation.resume.config.AppProperties;
import com.graduation.resume.entity.ResumeRecord;
import com.graduation.resume.entity.SkillTag;
import com.graduation.resume.mapper.ResumeRecordMapper;
import com.graduation.resume.mapper.SkillTagMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 简历批量上传、文本提取、DeepSeek 结构化要素抽取、技能归一化与人工校对服务
 */
@Service
public class ResumeExtractionService {

    private static final String EXTRACTION_SYSTEM_PROMPT = """
            你是一名严谨的招聘简历结构化抽取专家。请严格按照以下 JSON 字段规范从简历原文中抽取信息，禁止编造原文中不存在的内容，缺失字段填 null 或空数组 []。
            必须输出合法 JSON 对象，字段如下：
            {
              "candidateName": "姓名",
              "gender": "男/女/null",
              "phone": "手机号或null",
              "email": "邮箱或null",
              "highestEducation": "大专/本科/硕士/博士/其他",
              "school": "最高学历毕业院校",
              "major": "专业名称",
              "graduationYear": 2024,
              "workYears": 2.0,
              "expectedPosition": "期望岗位",
              "expectedCity": "期望城市",
              "expectedSalary": "期望薪资",
              "skills": ["Java", "Spring Boot"],
              "educationList": [{"school":"","major":"","degree":"","startDate":"","endDate":""}],
              "workExperienceList": [{"company":"","title":"","startDate":"","endDate":"","summary":""}],
              "projectExperienceList": [{"name":"","role":"","techStack":[],"highlights":""}],
              "selfEvaluation": "个人总结"
            }
            """;

    private final DocumentParserService documentParserService;
    private final DeepSeekClient deepSeekClient;
    private final ResumeRecordMapper resumeRecordMapper;
    private final SkillTagMapper skillTagMapper;
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    public ResumeExtractionService(DocumentParserService documentParserService,
                                   DeepSeekClient deepSeekClient,
                                   ResumeRecordMapper resumeRecordMapper,
                                   SkillTagMapper skillTagMapper,
                                   AppProperties appProperties,
                                   ObjectMapper objectMapper) {
        this.documentParserService = documentParserService;
        this.deepSeekClient = deepSeekClient;
        this.resumeRecordMapper = resumeRecordMapper;
        this.skillTagMapper = skillTagMapper;
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
    }

    public List<ResumeRecord> batchUploadAndParse(MultipartFile[] files, Long ownerUserId) {
        String batchId = "BATCH-" + System.currentTimeMillis();
        List<ResumeRecord> results = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            String fileName = Objects.requireNonNullElse(file.getOriginalFilename(), "resume.txt");
            String fileType = documentParserService.detectFileType(fileName);
            String savedPath = saveFileQuietly(file, batchId, fileName);
            String rawText = documentParserService.extractText(file);

            ResumeRecord record = extractAndBuildRecord(rawText, fileName, fileType, savedPath, batchId, ownerUserId);
            resumeRecordMapper.insert(record);
            results.add(record);
        }
        return results;
    }

    public ResumeRecord parsePlainText(String fileName, String rawText, Long ownerUserId) {
        String batchId = "TEXT-" + System.currentTimeMillis();
        ResumeRecord record = extractAndBuildRecord(rawText, fileName != null ? fileName : "在线粘贴简历.txt",
                "TEXT", null, batchId, ownerUserId);
        resumeRecordMapper.insert(record);
        return record;
    }

    private ResumeRecord extractAndBuildRecord(String rawText, String fileName, String fileType,
                                               String savedPath, String batchId, Long ownerUserId) {
        List<SkillTag> activeTags = skillTagMapper.findAllActive();
        ResumeRecord record = new ResumeRecord();
        record.setOwnerUserId(ownerUserId);
        record.setBatchId(batchId);
        record.setFileName(fileName);
        record.setFileType(fileType);
        record.setFilePath(savedPath);
        record.setRawText(rawText);
        record.setParseStatus("SUCCESS");
        record.setProofreadStatus("UNVERIFIED");

        Optional<String> llmJsonOpt = deepSeekClient.chatJson(EXTRACTION_SYSTEM_PROMPT,
                "请抽取以下简历文本的结构化字段：\n\n" + rawText);

        if (llmJsonOpt.isPresent()) {
            try {
                populateFromJson(record, llmJsonOpt.get(), activeTags);
                record.setAiExtractedJson(llmJsonOpt.get());
                record.setParseSource("DEEPSEEK");
                return record;
            } catch (Exception ignored) {
                // JSON 解析失败时降级到本地规则抽取
            }
        }

        populateByFallbackRules(record, rawText, fileName, activeTags);
        record.setParseSource("FALLBACK_RULE");
        return record;
    }

    private void populateFromJson(ResumeRecord record, String json, List<SkillTag> activeTags) throws Exception {
        JsonNode root = objectMapper.readTree(json);
        record.setCandidateName(textOrNull(root, "candidateName"));
        record.setGender(textOrNull(root, "gender"));
        record.setPhone(textOrNull(root, "phone"));
        record.setEmail(textOrNull(root, "email"));
        record.setHighestEducation(normalizeEducation(textOrNull(root, "highestEducation")));
        record.setSchool(textOrNull(root, "school"));
        record.setMajor(textOrNull(root, "major"));
        if (root.has("graduationYear") && root.get("graduationYear").isInt()) {
            record.setGraduationYear(root.get("graduationYear").asInt());
        }
        double years = root.path("workYears").asDouble(0.0);
        record.setWorkYears(BigDecimal.valueOf(Math.max(0.0, years)));
        record.setExpectedPosition(textOrNull(root, "expectedPosition"));
        record.setExpectedCity(textOrNull(root, "expectedCity"));
        record.setExpectedSalary(textOrNull(root, "expectedSalary"));
        record.setSelfEvaluation(textOrNull(root, "selfEvaluation"));

        List<String> rawSkills = new ArrayList<>();
        if (root.has("skills") && root.get("skills").isArray()) {
            root.get("skills").forEach(n -> rawSkills.add(n.asText()));
        }
        List<String> normalizedSkills = normalizeSkills(rawSkills, record.getRawText(), activeTags);
        record.setSkillsJson(objectMapper.writeValueAsString(normalizedSkills));
        record.setEducationJson(root.has("educationList") ? root.get("educationList").toString() : "[]");
        record.setWorkExperienceJson(root.has("workExperienceList") ? root.get("workExperienceList").toString() : "[]");
        record.setProjectExperienceJson(root.has("projectExperienceList") ? root.get("projectExperienceList").toString() : "[]");
    }

    private void populateByFallbackRules(ResumeRecord record, String text, String fileName, List<SkillTag> activeTags) {
        String safeText = text == null ? "" : text;
        record.setCandidateName(extractName(safeText, fileName));
        record.setGender(safeText.contains("女") ? "女" : (safeText.contains("男") ? "男" : null));
        record.setPhone(matchFirst(safeText, "(1[3-9]\\d{9})"));
        record.setEmail(matchFirst(safeText, "([a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,})"));
        record.setHighestEducation(normalizeEducation(detectEducation(safeText)));
        record.setSchool(matchFirst(safeText, "([\\u4e00-\\u9fa5]{2,14}(?:大学|学院))"));
        record.setMajor(matchFirst(safeText, "(软件工程|计算机科学与技术|人工智能|数据科学与大数据技术|网络工程|信息安全|电子信息工程)"));
        record.setWorkYears(detectWorkYears(safeText));
        record.setExpectedPosition(matchFirst(safeText, "(Java后端开发工程师|Java开发工程师|后端开发工程师|前端开发工程师|Vue开发工程师|全栈开发工程师|算法工程师|测试工程师)"));
        record.setExpectedCity(matchFirst(safeText, "(桂林|南宁|深圳|广州|北京|上海|杭州|成都|武汉)"));

        List<String> normalizedSkills = normalizeSkills(Collections.emptyList(), safeText, activeTags);
        try {
            record.setSkillsJson(objectMapper.writeValueAsString(normalizedSkills));
            record.setEducationJson("[]");
            record.setWorkExperienceJson("[]");
            record.setProjectExperienceJson("[]");
            Map<String, Object> fallbackMap = new LinkedHashMap<>();
            fallbackMap.put("candidateName", record.getCandidateName());
            fallbackMap.put("highestEducation", record.getHighestEducation());
            fallbackMap.put("school", record.getSchool());
            fallbackMap.put("major", record.getMajor());
            fallbackMap.put("workYears", record.getWorkYears());
            fallbackMap.put("skills", normalizedSkills);
            record.setAiExtractedJson(objectMapper.writeValueAsString(fallbackMap));
        } catch (Exception ignored) {
            record.setSkillsJson("[]");
        }
        record.setSelfEvaluation(safeText.length() > 160 ? safeText.substring(0, 160) + "..." : safeText);
    }

    public List<String> normalizeSkills(List<String> extractedSkills, String rawText, List<SkillTag> activeTags) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        String lowerText = rawText == null ? "" : rawText.toLowerCase(Locale.ROOT);
        Map<String, String> synonymToCanonical = new HashMap<>();

        for (SkillTag tag : activeTags) {
            synonymToCanonical.put(tag.getTagName().toLowerCase(Locale.ROOT), tag.getTagName());
            if (tag.getSynonymsJson() != null) {
                try {
                    List<String> syns = objectMapper.readValue(tag.getSynonymsJson(), new TypeReference<>() {});
                    for (String syn : syns) {
                        synonymToCanonical.put(syn.toLowerCase(Locale.ROOT), tag.getTagName());
                    }
                } catch (Exception ignored) {
                }
            }
        }

        for (String skill : extractedSkills) {
            if (skill == null || skill.isBlank()) continue;
            String mapped = synonymToCanonical.get(skill.trim().toLowerCase(Locale.ROOT));
            result.add(mapped != null ? mapped : skill.trim());
        }

        // 补充扫描原文中出现但未列出的标准技能词典项
        for (Map.Entry<String, String> entry : synonymToCanonical.entrySet()) {
            if (entry.getKey().length() >= 2 && lowerText.contains(entry.getKey())) {
                result.add(entry.getValue());
            }
        }
        return new ArrayList<>(result);
    }

    private String saveFileQuietly(MultipartFile file, String batchId, String fileName) {
        try {
            Path dir = Paths.get(appProperties.getUploadDir(), batchId);
            Files.createDirectories(dir);
            String safeName = fileName.replaceAll("[^a-zA-Z0-9._\\-\\u4e00-\\u9fa5]", "_");
            Path target = dir.resolve(safeName);
            file.transferTo(target.toAbsolutePath());
            return target.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private String extractName(String text, String fileName) {
        String byLabel = matchFirst(text, "姓\\s*名[：:\\s]+([\\u4e00-\\u9fa5]{2,4})");
        if (byLabel != null) return byLabel;
        if (fileName != null && fileName.contains("_")) {
            String prefix = fileName.substring(0, fileName.indexOf('_')).trim();
            if (prefix.matches("[\\u4e00-\\u9fa5]{2,4}")) return prefix;
        }
        String first = matchFirst(text, "^([\\u4e00-\\u9fa5]{2,4})[，,\\s]");
        return first != null ? first : "待校对候选人";
    }

    private String detectEducation(String text) {
        if (text.contains("博士")) return "博士";
        if (text.contains("硕士") || text.contains("研究生")) return "硕士";
        if (text.contains("本科") || text.contains("学士")) return "本科";
        if (text.contains("大专") || text.contains("专科")) return "大专";
        return "本科";
    }

    private String normalizeEducation(String edu) {
        if (edu == null || edu.isBlank()) return "其他";
        if (edu.contains("博")) return "博士";
        if (edu.contains("硕") || edu.contains("研")) return "硕士";
        if (edu.contains("本") || edu.contains("学士")) return "本科";
        if (edu.contains("专")) return "大专";
        return "其他";
    }

    private BigDecimal detectWorkYears(String text) {
        String m = matchFirst(text, "(\\d+(?:\\.\\d+)?)\\s*年(?:以上)?(?:工作|开发|研发|前端|后端)?经验");
        if (m != null) {
            return new BigDecimal(m);
        }
        return BigDecimal.ZERO;
    }

    private String matchFirst(String text, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }

    private String textOrNull(JsonNode node, String field) {
        if (!node.has(field) || node.get(field).isNull()) return null;
        String val = node.get(field).asText().trim();
        return val.isEmpty() || "null".equalsIgnoreCase(val) ? null : val;
    }
}
