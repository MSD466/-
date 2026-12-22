package com.graduation.resume.controller;

import com.graduation.resume.common.BusinessException;
import com.graduation.resume.common.Result;
import com.graduation.resume.entity.EnterpriseProfile;
import com.graduation.resume.entity.EnterpriseTalentPool;
import com.graduation.resume.entity.JobApplication;
import com.graduation.resume.entity.MatchRecord;
import com.graduation.resume.mapper.EnterpriseProfileMapper;
import com.graduation.resume.mapper.EnterpriseTalentPoolMapper;
import com.graduation.resume.mapper.JobApplicationMapper;
import com.graduation.resume.mapper.MatchRecordMapper;
import com.graduation.resume.security.RequireRole;
import com.graduation.resume.security.UserContext;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api")
public class ApplicationTalentController {
    private final JobApplicationMapper jobApplicationMapper;
    private final MatchRecordMapper matchRecordMapper;
    private final EnterpriseTalentPoolMapper talentPoolMapper;
    private final EnterpriseProfileMapper enterpriseProfileMapper;

    public ApplicationTalentController(JobApplicationMapper jobApplicationMapper,
                                       MatchRecordMapper matchRecordMapper,
                                       EnterpriseTalentPoolMapper talentPoolMapper,
                                       EnterpriseProfileMapper enterpriseProfileMapper) {
        this.jobApplicationMapper = jobApplicationMapper;
        this.matchRecordMapper = matchRecordMapper;
        this.talentPoolMapper = talentPoolMapper;
        this.enterpriseProfileMapper = enterpriseProfileMapper;
    }

    @PostMapping("/applications")
    @RequireRole({"JOB_SEEKER"})
    @org.springframework.transaction.annotation.Transactional
    public Result<JobApplication> apply(@RequestBody JobApplication app) {
        if (jobApplicationMapper.lockOpenJob(app.getJobId()) == null) {
            return Result.fail("岗位已下架，无法投递");
        }
        app.setApplicantUserId(UserContext.getUserId());
        app.setStage("APPLIED");
        MatchRecord mr = matchRecordMapper.findByResumeAndJob(app.getResumeId(), app.getJobId());
        if (mr != null) {
            app.setMatchScoreSnapshot(mr.getTotalScore());
        }
        jobApplicationMapper.insert(app);
        return Result.ok("简历投递成功", app);
    }

    @GetMapping("/applications")
    public Result<List<JobApplication>> listApplications(@RequestParam(required = false) Long jobId,
                                                         @RequestParam(required = false) String stage) {
        Long applicantFilter = "JOB_SEEKER".equals(UserContext.getRole()) ? UserContext.getUserId() : null;
        return Result.ok(jobApplicationMapper.findList(jobId, applicantFilter, stage));
    }

    private static final Set<String> VALID_STAGES = Set.of("APPLIED", "SCREENED", "INTERVIEW", "OFFER", "REJECTED");

    @PutMapping("/applications/{id}/stage")
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<JobApplication> updateStage(@PathVariable Long id, @RequestBody JobApplication app) {
        JobApplication existing = jobApplicationMapper.findById(id);
        if (existing == null) {
            throw new BusinessException("投递记录不存在");
        }
        if (app.getStage() == null || !VALID_STAGES.contains(app.getStage())) {
            throw new BusinessException("无效的漏斗阶段");
        }
        app.setId(id);
        // 保留已有面试信息，避免切换到 Offer/淘汰时把历史面试官、时间清空
        if (app.getInterviewTime() == null) app.setInterviewTime(existing.getInterviewTime());
        if (app.getInterviewLocation() == null) app.setInterviewLocation(existing.getInterviewLocation());
        if (app.getInterviewer() == null) app.setInterviewer(existing.getInterviewer());
        if (app.getInterviewNote() == null) app.setInterviewNote(existing.getInterviewNote());

        jobApplicationMapper.updateStage(app);
        return Result.ok("筛选漏斗阶段已更新，求职者端已同步", jobApplicationMapper.findById(id));
    }

    /**
     * 求职者回复面试邀请（确认参加 / 申请改期），实时同步给企业 HR
     */
    @PutMapping("/applications/{id}/candidate-reply")
    @RequireRole({"JOB_SEEKER"})
    public Result<JobApplication> candidateReply(@PathVariable Long id, @RequestBody Map<String, String> body) {
        JobApplication existing = jobApplicationMapper.findById(id);
        if (existing == null) {
            throw new BusinessException("投递记录不存在");
        }
        if (!UserContext.getUserId().equals(existing.getApplicantUserId())) {
            throw new BusinessException(403, "无权操作他人的投递记录");
        }
        String action = body.getOrDefault("action", "ACCEPT");
        String message = body.getOrDefault("message", "").trim();
        String timeStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM-dd HH:mm"));
        String tag = "RESCHEDULE".equalsIgnoreCase(action)
                ? "【求职者申请改期 " + timeStr + "】"
                : "【求职者已确认参加面试 " + timeStr + "】";
        String replyLine = message.isEmpty() ? tag : tag + " " + message;

        String oldNote = existing.getInterviewNote() == null ? "" : existing.getInterviewNote().trim();
        existing.setInterviewNote(oldNote.isEmpty() ? replyLine : oldNote + "\n" + replyLine);
        jobApplicationMapper.updateStage(existing);
        return Result.ok("RESCHEDULE".equalsIgnoreCase(action) ? "改期申请已发送给企业HR" : "已确认参加面试，企业HR将同步看到",
                jobApplicationMapper.findById(id));
    }

    @GetMapping("/talent-pool")
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<List<EnterpriseTalentPool>> listTalentPool() {
        EnterpriseProfile ent = enterpriseProfileMapper.findByUserId(UserContext.getUserId());
        Long entId = "ADMIN".equals(UserContext.getRole()) ? null : (ent != null ? ent.getId() : 1L);
        return Result.ok(talentPoolMapper.findByEnterprise(entId));
    }

    @PostMapping("/talent-pool")
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<Void> upsertTalent(@RequestBody EnterpriseTalentPool item) {
        EnterpriseProfile ent = enterpriseProfileMapper.findByUserId(UserContext.getUserId());
        item.setEnterpriseId(ent != null ? ent.getId() : 1L);
        item.setAddedBy(UserContext.getUserId());
        if (item.getCustomTagsJson() == null) item.setCustomTagsJson("[]");
        if (item.getTalentGrade() == null) item.setTalentGrade("B");
        talentPoolMapper.upsert(item);
        return Result.ok();
    }

    @DeleteMapping("/talent-pool/{id}")
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<Void> deleteTalent(@PathVariable Long id) {
        talentPoolMapper.deleteById(id);
        return Result.ok();
    }
}
