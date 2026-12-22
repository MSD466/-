package com.graduation.resume.controller;

import com.graduation.resume.common.Result;
import com.graduation.resume.entity.EnterpriseProfile;
import com.graduation.resume.entity.JobPosting;
import com.graduation.resume.entity.RiskAuditLog;
import com.graduation.resume.mapper.EnterpriseProfileMapper;
import com.graduation.resume.mapper.JobPostingMapper;
import com.graduation.resume.security.RequireRole;
import com.graduation.resume.security.UserContext;
import com.graduation.resume.service.RiskDetectionService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/jobs")
public class JobController {
    private final JobPostingMapper jobPostingMapper;
    private final EnterpriseProfileMapper enterpriseProfileMapper;
    private final RiskDetectionService riskDetectionService;

    public JobController(JobPostingMapper jobPostingMapper,
                         EnterpriseProfileMapper enterpriseProfileMapper,
                         RiskDetectionService riskDetectionService) {
        this.jobPostingMapper = jobPostingMapper;
        this.enterpriseProfileMapper = enterpriseProfileMapper;
        this.riskDetectionService = riskDetectionService;
    }

    /**
     * 发布岗位画像：自动触发虚假招聘 AI 风险预检
     */
    @PostMapping
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<JobPosting> create(@RequestBody JobPosting job) {
        Long userId = UserContext.getUserId();
        EnterpriseProfile ent = enterpriseProfileMapper.findByUserId(userId);
        job.setEnterpriseId(ent != null ? ent.getId() : 1L);
        job.setPublisherId(userId);
        if (job.getPublishStatus() == null) job.setPublishStatus("OPEN");
        if (job.getRequiredSkillsJson() == null) job.setRequiredSkillsJson("[]");
        if (job.getBonusSkillsJson() == null) job.setBonusSkillsJson("[]");

        String checkText = String.format("岗位：%s；薪资：%s-%sK；职责：%s；要求：%s",
                job.getTitle(), job.getSalaryMin(), job.getSalaryMax(),
                job.getResponsibilities(), job.getRequirements());
        RiskAuditLog risk = riskDetectionService.evaluate(checkText);
        job.setAiRiskLevel(risk.getAiRiskLevel());
        job.setAiRiskScore(risk.getAiRiskScore());
        job.setAiRiskReason(risk.getAiAnalysis());
        job.setAuditStatus("HIGH".equals(risk.getAiRiskLevel()) ? "PENDING" : "APPROVED");

        jobPostingMapper.insert(job);
        riskDetectionService.analyzeAndRecord("JOB_POSTING", job.getId(), userId, checkText);
        return Result.ok("岗位已发布（AI风控等级：" + risk.getAiRiskLevel() + "）", jobPostingMapper.findById(job.getId()));
    }

    @DeleteMapping("/{id}")
    @RequireRole({"ENTERPRISE"})
    public Result<Void> delete(@PathVariable("id") Long id) {
        if (jobPostingMapper.deleteOwned(id, UserContext.getUserId()) != 1) {
            return Result.fail("岗位已删除或无权删除");
        }
        return Result.ok();
    }

    @PutMapping("/{id}")
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<JobPosting> update(@PathVariable Long id, @RequestBody JobPosting job) {
        job.setId(id);
        jobPostingMapper.update(job);
        return Result.ok(jobPostingMapper.findById(id));
    }

    /**
     * 多条件组合检索岗位
     */
    @GetMapping
    public Result<List<JobPosting>> search(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String city,
                                           @RequestParam(required = false) String minEducation,
                                           @RequestParam(required = false) String skill,
                                           @RequestParam(required = false) String publishStatus) {
        return Result.ok(jobPostingMapper.search(keyword, city, minEducation, skill, publishStatus, null));
    }

    @GetMapping("/{id}")
    public Result<JobPosting> detail(@PathVariable Long id) {
        return Result.ok(jobPostingMapper.findById(id));
    }

    @PostMapping("/{id}/audit")
    @RequireRole({"ADMIN"})
    public Result<Void> audit(@PathVariable Long id, @RequestBody Map<String, String> body) {
        jobPostingMapper.updateAuditStatus(id, body.get("auditStatus"));
        return Result.ok();
    }
}
