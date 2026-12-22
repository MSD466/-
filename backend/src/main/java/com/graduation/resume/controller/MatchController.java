package com.graduation.resume.controller;

import com.graduation.resume.common.Result;
import com.graduation.resume.entity.MatchRecord;
import com.graduation.resume.mapper.MatchRecordMapper;
import com.graduation.resume.security.RequireRole;
import com.graduation.resume.security.UserContext;
import com.graduation.resume.service.MatchEngineService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class MatchController {
    private final MatchEngineService matchEngineService;
    private final MatchRecordMapper matchRecordMapper;

    public MatchController(MatchEngineService matchEngineService,
                           MatchRecordMapper matchRecordMapper) {
        this.matchEngineService = matchEngineService;
        this.matchRecordMapper = matchRecordMapper;
    }

    /**
     * 单对人岗即时匹配计算
     */
    @PostMapping("/compute")
    public Result<MatchRecord> compute(@RequestBody Map<String, Long> body) {
        return Result.ok(matchEngineService.matchSingle(body.get("resumeId"), body.get("jobId")));
    }

    /**
     * 企业端：按岗位对所有候选人匹配打分并排序
     */
    @PostMapping("/rank-candidates/{jobId}")
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<List<MatchRecord>> rankCandidates(@PathVariable Long jobId) {
        return Result.ok(matchEngineService.rankCandidatesForJob(jobId));
    }

    /**
     * 求职者端：按简历双向推荐契合岗位并排序
     */
    @PostMapping("/recommend-jobs/{resumeId}")
    @RequireRole({"JOB_SEEKER", "ADMIN"})
    public Result<List<MatchRecord>> recommendJobs(@PathVariable Long resumeId) {
        return Result.ok(matchEngineService.recommendJobsForResume(resumeId));
    }

    @GetMapping("/by-job/{jobId}")
    public Result<List<MatchRecord>> listByJob(@PathVariable Long jobId) {
        return Result.ok(matchRecordMapper.findByJobOrderByScore(jobId));
    }

    @GetMapping("/by-resume/{resumeId}")
    public Result<List<MatchRecord>> listByResume(@PathVariable Long resumeId) {
        return Result.ok(matchRecordMapper.findByResumeOrderByScore(resumeId));
    }

    @GetMapping("/recent")
    public Result<List<MatchRecord>> recent() {
        return Result.ok(matchRecordMapper.findAllRecent());
    }

    /**
     * 人工反馈与评分校准接口
     */
    @PostMapping("/{id}/feedback")
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<MatchRecord> submitFeedback(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String feedback = String.valueOf(body.getOrDefault("humanFeedback", "ACCURATE"));
        BigDecimal calibratedScore = body.get("calibratedScore") != null && !body.get("calibratedScore").toString().isBlank()
                ? new BigDecimal(body.get("calibratedScore").toString()) : null;
        String comment = body.get("feedbackComment") != null ? body.get("feedbackComment").toString() : "";
        matchRecordMapper.updateFeedback(id, feedback, calibratedScore, comment, UserContext.getUserId());
        return Result.ok("人工校准反馈已保存", matchRecordMapper.findById(id));
    }
}
