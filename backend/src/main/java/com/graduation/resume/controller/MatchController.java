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
        MatchRecord record = matchRecordMapper.findById(id);
        if (record == null) return Result.fail("匹配记录不存在");
        if ("ENTERPRISE".equals(UserContext.getRole()) && !UserContext.getUserId().equals(record.getPublisherId())) {
            return Result.fail(403, "只能复核本人发布岗位的匹配记录");
        }
        BigDecimal calibratedScore;
        try {
            calibratedScore = new BigDecimal(String.valueOf(body.get("calibratedScore")));
        } catch (NumberFormatException e) {
            return Result.fail("请填写人工评分");
        }
        if (calibratedScore.signum() < 0 || calibratedScore.compareTo(BigDecimal.valueOf(100)) > 0
                || calibratedScore.scale() > 2) return Result.fail("评分应在 0 到 100 之间，最多两位小数");
        int change = calibratedScore.compareTo(record.getTotalScore());
        String feedback = change == 0 ? "ACCURATE" : change < 0 ? "OVERESTIMATED" : "UNDERESTIMATED";
        if (!feedback.equals(body.get("humanFeedback"))) return Result.fail("评分与复核结论不一致，请刷新后核对");
        String comment = body.get("feedbackComment") instanceof String text ? text.strip() : "";
        if (change != 0 && comment.isBlank()) return Result.fail("调整分数时请填写复核意见");
        if (comment.length() > 512) return Result.fail("复核意见不能超过 512 字");
        matchRecordMapper.updateFeedback(id, feedback, calibratedScore, comment, UserContext.getUserId());
        return Result.ok("复核结果已保存", matchRecordMapper.findById(id));
    }
}
