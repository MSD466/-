package com.graduation.resume.controller;

import com.graduation.resume.common.Result;
import com.graduation.resume.entity.AvoidPitfallPost;
import com.graduation.resume.entity.RiskAuditLog;
import com.graduation.resume.mapper.AvoidPitfallPostMapper;
import com.graduation.resume.mapper.RiskAuditLogMapper;
import com.graduation.resume.security.RequireRole;
import com.graduation.resume.security.UserContext;
import com.graduation.resume.service.RiskDetectionService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class RiskCommunityController {
    private final RiskDetectionService riskDetectionService;
    private final RiskAuditLogMapper riskAuditLogMapper;
    private final AvoidPitfallPostMapper postMapper;

    public RiskCommunityController(RiskDetectionService riskDetectionService,
                                   RiskAuditLogMapper riskAuditLogMapper,
                                   AvoidPitfallPostMapper postMapper) {
        this.riskDetectionService = riskDetectionService;
        this.riskAuditLogMapper = riskAuditLogMapper;
        this.postMapper = postMapper;
    }

    /**
     * 招聘话术 AI 风险检测
     */
    @PostMapping("/risk/analyze-script")
    public Result<RiskAuditLog> analyzeScript(@RequestBody Map<String, String> body) {
        RiskAuditLog log = riskDetectionService.analyzeAndRecord(
                "CHAT_SCRIPT", null, UserContext.getUserId(), body.get("contentText"));
        return Result.ok(log);
    }

    @GetMapping("/risk/logs")
    public Result<List<RiskAuditLog>> listRiskLogs(@RequestParam(required = false) String reviewStatus) {
        return Result.ok(riskAuditLogMapper.findList(reviewStatus));
    }

    @PostMapping("/risk/logs/{id}/review")
    @RequireRole({"ADMIN"})
    public Result<Void> reviewRisk(@PathVariable Long id, @RequestBody Map<String, String> body) {
        riskAuditLogMapper.review(id, body.get("reviewStatus"), UserContext.getUserId(), body.get("reviewRemark"));
        return Result.ok();
    }

    @GetMapping("/community/posts")
    public Result<List<AvoidPitfallPost>> listPosts(@RequestParam(required = false) String companyName,
                                                    @RequestParam(required = false) String appealStatus) {
        return Result.ok(postMapper.findList(companyName, appealStatus));
    }

    @PostMapping("/community/posts")
    @RequireRole({"JOB_SEEKER"})
    public Result<AvoidPitfallPost> createPost(@RequestBody AvoidPitfallPost post) {
        post.setAuthorId(UserContext.getUserId());
        if (post.getRiskTagsJson() == null) post.setRiskTagsJson("[]");
        postMapper.insert(post);
        return Result.ok("避雷帖发布成功", post);
    }

    @PostMapping("/community/posts/{id}/appeal")
    @RequireRole({"ENTERPRISE"})
    public Result<Void> submitAppeal(@PathVariable Long id, @RequestBody Map<String, String> body) {
        postMapper.submitAppeal(id, body.get("appealContent"));
        return Result.ok();
    }

    @PostMapping("/community/posts/{id}/handle-appeal")
    @RequireRole({"ADMIN"})
    public Result<Void> handleAppeal(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String appealStatus = body.get("appealStatus"); // APPROVED / REJECTED
        String postStatus = "APPROVED".equals(appealStatus) ? "HIDDEN" : "PUBLISHED";
        postMapper.handleAppeal(id, appealStatus, postStatus, body.get("adminRemark"));
        return Result.ok();
    }
}
