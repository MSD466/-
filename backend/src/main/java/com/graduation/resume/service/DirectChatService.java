package com.graduation.resume.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.graduation.resume.common.BusinessException;
import com.graduation.resume.entity.*;
import com.graduation.resume.mapper.*;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 「立即沟通」人企直聊 + AI 定制打招呼语 + 一键 AI 防骗检测服务
 */
@Service
public class DirectChatService {
    private static final Logger log = LoggerFactory.getLogger(DirectChatService.class);

    private final DirectMessageMapper directMessageMapper;
    private final SysUserMapper sysUserMapper;
    private final EnterpriseProfileMapper enterpriseProfileMapper;
    private final JobPostingMapper jobPostingMapper;
    private final ResumeRecordMapper resumeRecordMapper;
    private final DeepSeekClient deepSeekClient;
    private final RiskDetectionService riskDetectionService;
    private final ObjectMapper objectMapper;
    private final Map<String, Integer> lastGreetingIndexMap = new ConcurrentHashMap<>();

    public DirectChatService(DirectMessageMapper directMessageMapper,
                             SysUserMapper sysUserMapper,
                             EnterpriseProfileMapper enterpriseProfileMapper,
                             JobPostingMapper jobPostingMapper,
                             ResumeRecordMapper resumeRecordMapper,
                             DeepSeekClient deepSeekClient,
                             RiskDetectionService riskDetectionService,
                             ObjectMapper objectMapper) {
        this.directMessageMapper = directMessageMapper;
        this.sysUserMapper = sysUserMapper;
        this.enterpriseProfileMapper = enterpriseProfileMapper;
        this.jobPostingMapper = jobPostingMapper;
        this.resumeRecordMapper = resumeRecordMapper;
        this.deepSeekClient = deepSeekClient;
        this.riskDetectionService = riskDetectionService;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void ensureTableExists() {
        try {
            directMessageMapper.createTableIfNotExists();
        } catch (Exception e) {
            log.warn("自动检查 direct_message 表时跳过: {}", e.getMessage());
        }
    }

    /**
     * 获取当前用户的会话列表（按最后消息时间倒序，按 (peerUserId, jobId) 聚合）
     */
    public List<Map<String, Object>> listConversations(Long currentUserId) {
        List<DirectMessage> all = directMessageMapper.findAllByUserId(currentUserId);
        Map<String, List<DirectMessage>> grouped = new LinkedHashMap<>();
        for (DirectMessage m : all) {
            Long peerId = Objects.equals(m.getSenderId(), currentUserId) ? m.getReceiverId() : m.getSenderId();
            String key = peerId + ":" + (m.getJobId() != null ? m.getJobId() : "0");
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(m);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (List<DirectMessage> list : grouped.values()) {
            DirectMessage latest = list.get(0); // 已按 created_at DESC 排序
            Long peerId = Objects.equals(latest.getSenderId(), currentUserId) ? latest.getReceiverId() : latest.getSenderId();
            Long jobId = latest.getJobId();
            Long resumeId = list.stream().map(DirectMessage::getResumeId).filter(Objects::nonNull).findFirst().orElse(null);

            long unreadCount = list.stream()
                    .filter(m -> Objects.equals(m.getReceiverId(), currentUserId) && Integer.valueOf(0).equals(m.getIsRead()))
                    .count();

            Map<String, Object> conv = buildConversationMeta(peerId, jobId, resumeId);
            String previewText = "RECALLED".equals(latest.getMsgType())
                    ? (Objects.equals(latest.getSenderId(), currentUserId) ? "你撤回了一条消息" : "对方撤回了一条消息")
                    : latest.getContent();
            conv.put("lastMessage", previewText);
            conv.put("lastTime", latest.getCreatedAt());
            conv.put("lastSenderId", latest.getSenderId());
            conv.put("unreadCount", unreadCount);
            result.add(conv);
        }
        return result;
    }

    /**
     * 获取会话上下文元信息（用于从岗位列表/匹配榜点击「立即沟通」时初始化新会话头部卡片）
     */
    public Map<String, Object> getConversationContext(Long currentUserId, Long peerUserId, Long jobId, Long resumeId) {
        if (peerUserId == null) {
            throw new BusinessException("缺少沟通对象信息");
        }
        if (Objects.equals(currentUserId, peerUserId)) {
            throw new BusinessException("不能与自己发起沟通（若为企业本地导入简历，候选人尚未绑定站内求职者账号）");
        }
        SysUser peer = sysUserMapper.findById(peerUserId);
        if (peer == null) {
            throw new BusinessException("对方账号不存在");
        }
        return buildConversationMeta(peerUserId, jobId, resumeId);
    }

    /**
     * 查询某会话全部消息，并自动将对方发来的未读消息标为已读
     */
    public List<DirectMessage> getMessagesAndMarkRead(Long currentUserId, Long peerUserId, Long jobId) {
        directMessageMapper.markAsRead(currentUserId, peerUserId, jobId);
        return directMessageMapper.findConversationMessages(currentUserId, peerUserId, jobId);
    }

    /**
     * 发送直聊消息
     */
    public DirectMessage sendMessage(Long senderId, Long receiverId, Long jobId, Long resumeId, String content, String msgType) {
        if (receiverId == null) {
            throw new BusinessException("接收方不能为空");
        }
        if (Objects.equals(senderId, receiverId)) {
            throw new BusinessException("不能给自己发送消息");
        }
        if (content == null || content.isBlank()) {
            throw new BusinessException("消息内容不能为空");
        }
        DirectMessage msg = new DirectMessage();
        msg.setSenderId(senderId);
        msg.setReceiverId(receiverId);
        msg.setJobId(jobId);
        msg.setResumeId(resumeId);
        msg.setContent(content.trim());
        msg.setMsgType("AI_GREETING".equals(msgType) ? "AI_GREETING" : "TEXT");
        directMessageMapper.insert(msg);
        return directMessageMapper.findById(msg.getId());
    }

    /**
     * 撤回消息（双方角色均可在发出后 3 分钟内撤回自己发送的消息）
     */
    public DirectMessage recallMessage(Long currentUserId, Long messageId) {
        if (messageId == null) {
            throw new BusinessException("消息ID不能为空");
        }
        DirectMessage msg = directMessageMapper.findById(messageId);
        if (msg == null) {
            throw new BusinessException("消息不存在");
        }
        if (!Objects.equals(msg.getSenderId(), currentUserId)) {
            throw new BusinessException("只能撤回自己发送的消息");
        }
        if ("RECALLED".equals(msg.getMsgType())) {
            throw new BusinessException("该消息已撤回");
        }
        if (msg.getCreatedAt() != null) {
            long elapsedSeconds = Duration.between(msg.getCreatedAt(), LocalDateTime.now()).getSeconds();
            if (elapsedSeconds > 180) {
                throw new BusinessException("消息发送已超过3分钟，无法撤回");
            }
        }
        directMessageMapper.recallMessage(messageId, currentUserId);
        return directMessageMapper.findById(messageId);
    }

    /**
     * 显式标记会话已读
     */
    public void markConversationRead(Long currentUserId, Long peerUserId, Long jobId) {
        directMessageMapper.markAsRead(currentUserId, peerUserId, jobId);
    }

    /**
     * 获取当前用户总未读数
     */
    public int getTotalUnreadCount(Long currentUserId) {
        return directMessageMapper.countTotalUnread(currentUserId);
    }

    /**
     * AI 定制打招呼语：DeepSeek 结合简历亮点与岗位要求一键生成高回复率开场白
     */
    public Map<String, Object> generateAiGreeting(Long currentUserId, String currentRole,
                                                  Long peerUserId, Long jobId, Long resumeId, String style) {
        JobPosting job = jobId != null ? jobPostingMapper.findById(jobId) : null;
        ResumeRecord resume = resolveResume(currentUserId, currentRole, peerUserId, resumeId);
        SysUser peerUser = peerUserId != null ? sysUserMapper.findById(peerUserId) : null;
        SysUser me = sysUserMapper.findById(currentUserId);

        String normalizedStyle = style == null ? "PROFESSIONAL" : style.toUpperCase();
        String styleDesc = switch (normalizedStyle) {
            case "ENTHUSIASTIC" -> "热情诚恳、展现强烈加入意愿与团队契合度";
            case "CONCISE" -> "简明直接、100字以内直击核心技术与项目亮点";
            default -> "专业干练、逻辑清晰、突出量化成果与岗位匹配点";
        };
        List<String> angles = List.of("侧重核心技术栈与岗位必备要求的精准契合", "侧重完整项目实战落地与解决问题能力", "侧重业务理解、快速上手与团队协作价值");
        int variantIdx = pickRandomVariantIndex(currentUserId + ":" + normalizedStyle, 3);

        boolean isEnterprise = "ENTERPRISE".equals(currentRole);
        String systemPrompt = isEnterprise
                ? "你是资深互联网招聘 HR 沟通专家。请根据给定岗位要求和候选人简历亮点，为 HR 撰写一条发送给候选人的高回复率直聊开场白。要求：称呼得体、精准提及候选人 1-2 个与岗位高度匹配的核心技能或项目亮点、真诚邀约进一步沟通或面试，语气自然不油腻，80-150字，直接输出开场白正文，不要加引号或多余说明。"
                : "你是 BOSS直聘 高回复率求职沟通专家。请根据求职者简历亮点与目标岗位要求，撰写一条发送给招聘 HR 的定制打招呼语。要求：称呼礼貌、开头点明应聘岗位、精准突出 2-3 个与岗位必备技能吻合的核心优势或项目成果、结尾自然引导对方查看简历并回复，80-150字，直接输出开场白正文，不要加引号或多余说明。";

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("【沟通风格要求】").append(styleDesc).append("\n");
        userPrompt.append("【切入角度】").append(angles.get(variantIdx)).append("\n");
        if (peerUser != null) {
            userPrompt.append("【对方称呼】").append(peerUser.getRealName() != null ? peerUser.getRealName() : peerUser.getUsername()).append("\n");
        }
        if (me != null) {
            userPrompt.append("【我方身份】").append(isEnterprise ? "招聘企业HR" : "求职者")
                    .append("（").append(me.getRealName() != null ? me.getRealName() : me.getUsername()).append("）\n");
        }
        if (job != null) {
            userPrompt.append("【目标岗位】").append(job.getTitle())
                    .append(" | 企业：").append(job.getCompanyName() != null ? job.getCompanyName() : "目标企业")
                    .append(" | 城市：").append(job.getCity())
                    .append(" | 薪资：").append(job.getSalaryMin()).append("-").append(job.getSalaryMax()).append("K\n")
                    .append("【岗位必备技能】").append(job.getRequiredSkillsJson()).append("\n")
                    .append("【岗位加分技能】").append(job.getBonusSkillsJson()).append("\n")
                    .append("【岗位职责】").append(truncate(job.getResponsibilities(), 240)).append("\n")
                    .append("【任职要求】").append(truncate(job.getRequirements(), 240)).append("\n");
        }
        if (resume != null) {
            userPrompt.append("【候选人简历亮点】姓名：").append(resume.getCandidateName())
                    .append(" | 学历：").append(resume.getHighestEducation())
                    .append(" | 院校专业：").append(nullSafe(resume.getSchool())).append(" ").append(nullSafe(resume.getMajor()))
                    .append(" | 工作年限：").append(resume.getWorkYears()).append("年\n")
                    .append("【掌握技能】").append(resume.getSkillsJson()).append("\n")
                    .append("【项目经历】").append(truncate(resume.getProjectExperienceJson(), 300)).append("\n")
                    .append("【自我评价】").append(truncate(resume.getSelfEvaluation(), 160)).append("\n");
        }

        Optional<String> aiOpt = deepSeekClient.chatMessages(List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt.toString())
        ));

        String greeting;
        String source;
        if (aiOpt.isPresent() && !aiOpt.get().isBlank()) {
            greeting = aiOpt.get().trim();
            source = "DEEPSEEK";
        } else {
            greeting = buildFallbackGreeting(isEnterprise, peerUser, job, resume, normalizedStyle, variantIdx);
            source = "FALLBACK_TEMPLATE";
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("greeting", greeting);
        resp.put("source", source);
        resp.put("resumeId", resume != null ? resume.getId() : null);
        resp.put("jobId", job != null ? job.getId() : null);
        return resp;
    }

    /**
     * 一键 AI 防骗检测：将聊天记录中的可疑话术直接送入风控引擎鉴定并留存审计日志
     */
    public RiskAuditLog checkMessageRisk(Long currentUserId, Long messageId, String contentText) {
        String textToCheck = contentText;
        if ((textToCheck == null || textToCheck.isBlank()) && messageId != null) {
            DirectMessage msg = directMessageMapper.findById(messageId);
            if (msg == null) {
                throw new BusinessException("待检测的消息不存在");
            }
            textToCheck = msg.getContent();
        }
        if (textToCheck == null || textToCheck.isBlank()) {
            throw new BusinessException("待检测的话术内容不能为空");
        }
        return riskDetectionService.analyzeAndRecord("CHAT_SCRIPT", messageId, currentUserId, textToCheck);
    }

    private Map<String, Object> buildConversationMeta(Long peerId, Long jobId, Long resumeId) {
        SysUser peer = sysUserMapper.findById(peerId);
        EnterpriseProfile ent = peer != null && "ENTERPRISE".equals(peer.getRole())
                ? enterpriseProfileMapper.findByUserId(peerId) : null;
        JobPosting job = jobId != null ? jobPostingMapper.findById(jobId) : null;
        ResumeRecord resume = resumeId != null ? resumeRecordMapper.findById(resumeId) : null;

        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("peerUserId", peerId);
        meta.put("peerName", peer != null ? (peer.getRealName() != null ? peer.getRealName() : peer.getUsername()) : "用户#" + peerId);
        meta.put("peerRole", peer != null ? peer.getRole() : "JOB_SEEKER");
        meta.put("companyName", ent != null ? ent.getCompanyName() : (job != null ? job.getCompanyName() : null));
        meta.put("jobId", jobId);
        meta.put("jobTitle", job != null ? job.getTitle() : null);
        meta.put("jobCity", job != null ? job.getCity() : null);
        meta.put("salaryRange", job != null && job.getSalaryMin() != null ? job.getSalaryMin() + "-" + job.getSalaryMax() + "K" : null);
        meta.put("resumeId", resumeId);
        meta.put("candidateName", resume != null ? resume.getCandidateName() : null);
        return meta;
    }

    private ResumeRecord resolveResume(Long currentUserId, String currentRole, Long peerUserId, Long resumeId) {
        if (resumeId != null) {
            ResumeRecord r = resumeRecordMapper.findById(resumeId);
            if (r != null) return r;
        }
        Long targetOwnerId = "ENTERPRISE".equals(currentRole) ? peerUserId : currentUserId;
        if (targetOwnerId != null) {
            List<ResumeRecord> list = resumeRecordMapper.findList(targetOwnerId, null, null);
            if (list != null && !list.isEmpty()) {
                return list.get(0);
            }
        }
        return null;
    }

    private int pickRandomVariantIndex(String key, int size) {
        if (size <= 1) return 0;
        Integer prev = lastGreetingIndexMap.get(key);
        int idx = ThreadLocalRandom.current().nextInt(size);
        if (prev != null && idx == prev) {
            idx = (idx + 1 + ThreadLocalRandom.current().nextInt(size - 1)) % size;
        }
        lastGreetingIndexMap.put(key, idx);
        return idx;
    }

    private String buildFallbackGreeting(boolean isEnterprise, SysUser peerUser, JobPosting job,
                                         ResumeRecord resume, String style, int variantIdx) {
        String peerCall = peerUser != null && peerUser.getRealName() != null ? peerUser.getRealName() : (isEnterprise ? "同学" : "HR老师");
        String jobTitle = job != null ? job.getTitle() : "目标岗位";
        String companyName = job != null && job.getCompanyName() != null ? job.getCompanyName() : "贵司";
        List<String> resumeSkills = parseStringList(resume != null ? resume.getSkillsJson() : null);
        List<String> jobSkills = parseStringList(job != null ? job.getRequiredSkillsJson() : null);

        List<String> overlap = new ArrayList<>();
        for (String js : jobSkills) {
            for (String rs : resumeSkills) {
                if (rs.equalsIgnoreCase(js)) {
                    overlap.add(rs);
                    break;
                }
            }
        }
        String skillHighlight = !overlap.isEmpty()
                ? String.join("、", overlap.subList(0, Math.min(4, overlap.size())))
                : (!resumeSkills.isEmpty() ? String.join("、", resumeSkills.subList(0, Math.min(3, resumeSkills.size()))) : "核心技术栈");

        String edu = resume != null && resume.getHighestEducation() != null ? resume.getHighestEducation() : "本科";
        String major = resume != null && resume.getMajor() != null && !resume.getMajor().isBlank() ? resume.getMajor() + "专业" : "计算机相关专业";
        String years = resume != null && resume.getWorkYears() != null ? resume.getWorkYears() + "年" : "相关";

        if (isEnterprise) {
            String candidateName = resume != null && resume.getCandidateName() != null ? resume.getCandidateName() : peerCall;
            String entName = job != null && job.getCompanyName() != null ? job.getCompanyName() : "我们公司";
            List<String> candidates = switch (style) {
                case "ENTHUSIASTIC" -> List.of(
                        String.format("%s你好呀！我是%s的招聘负责人，刚刚认真看了你的简历，非常欣赏你在%s方向的实战积累！我们正在热招「%s」，觉得你和团队氛围、技术方向都特别合拍，诚挚邀请你进一步聊聊岗位机会～",
                                candidateName, entName, skillHighlight, jobTitle),
                        String.format("Hi %s！看到你的履历眼前一亮，你拥有%s开发经验且熟练掌握%s，正好是我们「%s」岗位最看重的核心能力！团队目前业务发展很快，很希望能和你深度交流一下，看近期什么时候方便沟通？",
                                candidateName, years, skillHighlight, jobTitle),
                        String.format("%s你好！关注到你毕业于%s且在%s领域有扎实项目经验，与%s「%s」的岗位画像契合度非常高！我们团队技术氛围开放、成长空间大，非常期待能邀请你参加一场轻松的线上初面！",
                                candidateName, major, skillHighlight, entName, jobTitle)
                );
                case "CONCISE" -> List.of(
                        String.format("%s你好，%s热招「%s」。你具备%s经验且精通%s，与岗位高度匹配，方便约时间聊一下吗？",
                                candidateName, entName, jobTitle, years, skillHighlight),
                        String.format("%s你好！看到你匹配我们「%s」岗位，%s技术栈非常契合，不知近期是否考虑新机会，方便安排线上沟通吗？",
                                candidateName, jobTitle, skillHighlight),
                        String.format("Hi %s，我是%sHR。你的%s背景与「%s」要求完全吻合，诚邀进一步交流岗位细节与面试安排。",
                                candidateName, entName, skillHighlight, jobTitle)
                );
                default -> List.of(
                        String.format("%s你好！我是%s的招聘负责人，系统评估与人工复核显示你的简历高度契合「%s」岗位。你在%s方向有扎实的%s实战积累，与我们团队当前的技术规划高度一致，不知近期是否方便在线沟通岗位细节并安排技术初面？",
                                candidateName, entName, jobTitle, skillHighlight, years),
                        String.format("%s你好，查阅了你的履历，你在%s领域具备%s开发经验且拥有完整项目落地背景，非常符合%s「%s」的任职标准。现诚挚向你发出沟通邀请，方便的话我们可以先确认一下你的求职意向与面试时间。",
                                candidateName, skillHighlight, years, entName, jobTitle),
                        String.format("%s你好！%s目前正在招募「%s」，重点考察%s工程落地能力。看到你的%s背景与项目成果十分扎实，期待有机会为你详细介绍岗位职责与薪资发展路径，欢迎随时回复交流。",
                                candidateName, entName, jobTitle, skillHighlight, edu)
                );
            };
            return candidates.get(Math.floorMod(variantIdx, candidates.size()));
        } else {
            List<String> candidates = switch (style) {
                case "ENTHUSIASTIC" -> List.of(
                        String.format("%s您好！一直非常关注%s的发展，看到贵司在招「%s」特别心动！我具备%s学历和%s实战经验，熟练运用%s，过往项目也与岗位方向高度契合。特别希望能有机会加入团队一起打磨好产品，期待您的回复～",
                                peerCall, companyName, jobTitle, edu, years, skillHighlight),
                        String.format("%s您好呀！我对贵司「%s」岗位非常感兴趣！我是%s%s背景，拥有%s开发经验，核心擅长%s，对业务落地和技术深耕都很有热情。非常希望能有幸进一步交流，把我的项目成果详细介绍给您！",
                                peerCall, jobTitle, major, edu, years, skillHighlight),
                        String.format("您好%s！认真研读了贵司「%s」的岗位职责，发现我的%s技术栈与%s项目积累和岗位需求简直太契合了！我很认同%s的业务方向，也非常期待能尽快融入团队贡献力量，方便的话欢迎看看我的简历聊聊呀！",
                                peerCall, jobTitle, skillHighlight, years, companyName)
                );
                case "CONCISE" -> List.of(
                        String.format("%s您好！应聘贵司「%s」。我具备%s学历及%s相关经验，熟练掌握%s，过往项目与岗位要求高度契合，已附简历，期待您的回复！",
                                peerCall, jobTitle, edu, years, skillHighlight),
                        String.format("%s您好，自荐「%s」岗位：%s学历、%s开发经验，核心技术栈%s，具备完整项目上线经历，到岗快，盼复！",
                                peerCall, jobTitle, edu, years, skillHighlight),
                        String.format("您好%s！关注到贵司「%s」，我在%s方向有%s实战积累，与岗位必备技能完全匹配，期待进一步沟通面试！",
                                peerCall, jobTitle, skillHighlight, years)
                );
                default -> List.of(
                        String.format("%s您好！非常关注贵司的「%s」岗位。我拥有%s学历及%s实战开发经验，核心技术栈涵盖%s，与岗位必备要求高度匹配，且有完整项目落地成果。非常期待能有机会加入团队贡献价值，方便的话欢迎查看我的简历进一步交流！",
                                peerCall, jobTitle, edu, years, skillHighlight),
                        String.format("%s您好，我是应聘贵司「%s」的求职者。本人%s%s背景，具备%s研发经验，重点深耕%s，在过往项目中负责核心模块设计与性能优化。结合岗位职责来看双方匹配度很高，期待有机会参加面试进一步沟通。",
                                peerCall, jobTitle, major, edu, years, skillHighlight),
                        String.format("您好%s！看到%s正在招募「%s」，特向您自荐。我具备%s工程开发经验，熟练掌握%s等核心技术，注重代码规范与业务交付质量，能够快速承接岗位核心开发任务。简历已备好，期待您的进一步指导与回复！",
                                peerCall, companyName, jobTitle, years, skillHighlight)
                );
            };
            return candidates.get(Math.floorMod(variantIdx, candidates.size()));
        }
    }

    private List<String> parseStringList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return "";
        return s.length() <= maxLen ? s : s.substring(0, maxLen) + "...";
    }

    private String nullSafe(String s) {
        return s == null ? "" : s;
    }
}
