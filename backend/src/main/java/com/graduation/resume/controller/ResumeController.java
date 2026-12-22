package com.graduation.resume.controller;

import com.graduation.resume.common.BusinessException;
import com.graduation.resume.common.Result;
import com.graduation.resume.entity.EnterpriseProfile;
import com.graduation.resume.entity.ResumeRecord;
import com.graduation.resume.mapper.EnterpriseProfileMapper;
import com.graduation.resume.mapper.EnterpriseResumeLibraryMapper;
import com.graduation.resume.mapper.ResumeRecordMapper;
import com.graduation.resume.security.RequireRole;
import com.graduation.resume.security.UserContext;
import com.graduation.resume.service.ResumeExtractionService;
import jakarta.annotation.PostConstruct;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {
    private final ResumeExtractionService resumeExtractionService;
    private final ResumeRecordMapper resumeRecordMapper;
    private final EnterpriseResumeLibraryMapper libraryMapper;
    private final EnterpriseProfileMapper enterpriseProfileMapper;

    public ResumeController(ResumeExtractionService resumeExtractionService,
                            ResumeRecordMapper resumeRecordMapper,
                            EnterpriseResumeLibraryMapper libraryMapper,
                            EnterpriseProfileMapper enterpriseProfileMapper) {
        this.resumeExtractionService = resumeExtractionService;
        this.resumeRecordMapper = resumeRecordMapper;
        this.libraryMapper = libraryMapper;
        this.enterpriseProfileMapper = enterpriseProfileMapper;
    }

    @PostConstruct
    public void initLibraryTable() {
        try {
            libraryMapper.createTableIfNotExists();
        } catch (Exception ignored) {
            // 忽略初始化异常（例如部分单元测试未连接真实数据库）
        }
    }

    private Long resolveEnterpriseId() {
        EnterpriseProfile ent = enterpriseProfileMapper.findByUserId(UserContext.getUserId());
        return ent != null ? ent.getId() : 1L;
    }

    /**
     * 简历上传（仅求职者本人或管理员可用，企业 HR 不可上传简历）
     */
    @PostMapping("/batch-upload")
    @RequireRole({"JOB_SEEKER", "ADMIN"})
    public Result<List<ResumeRecord>> batchUpload(@RequestParam("files") MultipartFile[] files) {
        List<ResumeRecord> parsed = resumeExtractionService.batchUploadAndParse(files, UserContext.getUserId());
        return Result.ok("成功解析 " + parsed.size() + " 份简历", parsed);
    }

    /**
     * 在线文本粘贴快速解析（仅求职者本人或管理员可用）
     */
    @PostMapping("/parse-text")
    @RequireRole({"JOB_SEEKER", "ADMIN"})
    public Result<ResumeRecord> parseText(@RequestBody Map<String, String> body) {
        ResumeRecord record = resumeExtractionService.parsePlainText(
                body.get("fileName"), body.get("rawText"), UserContext.getUserId());
        return Result.ok("文本简历解析完成", record);
    }

    @GetMapping
    public Result<List<ResumeRecord>> list(@RequestParam(required = false) String proofreadStatus,
                                           @RequestParam(required = false) String keyword) {
        Long ownerFilter = "JOB_SEEKER".equals(UserContext.getRole()) ? UserContext.getUserId() : null;
        return Result.ok(resumeRecordMapper.findList(ownerFilter, proofreadStatus, keyword));
    }

    /**
     * 企业端：查询当前企业候选人简历库（从智能匹配中挑选加入的候选人）
     */
    @GetMapping("/library")
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<List<ResumeRecord>> listLibrary(@RequestParam(required = false) String keyword) {
        Long entId = "ADMIN".equals(UserContext.getRole()) ? null : resolveEnterpriseId();
        return Result.ok(libraryMapper.findResumesByEnterprise(entId, keyword));
    }

    /**
     * 企业端：获取当前企业已收入简历库的 resumeId 列表，用于智能匹配页状态回显
     */
    @GetMapping("/library/ids")
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<List<Long>> listLibraryIds() {
        return Result.ok(libraryMapper.findResumeIdsByEnterprise(resolveEnterpriseId()));
    }

    /**
     * 企业端：将智能匹配中选中的合适候选人加入候选人简历库
     */
    @PostMapping("/library")
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<Void> addToLibrary(@RequestBody Map<String, Object> body) {
        if (body.get("resumeId") == null) {
            throw new BusinessException("请选择要加入简历库的候选人");
        }
        Long resumeId = Long.valueOf(body.get("resumeId").toString());
        ResumeRecord existing = resumeRecordMapper.findById(resumeId);
        if (existing == null) {
            throw new BusinessException("候选人简历不存在");
        }
        Long sourceJobId = body.get("sourceJobId") != null && !body.get("sourceJobId").toString().isBlank()
                ? Long.valueOf(body.get("sourceJobId").toString()) : null;
        String sourceJobTitle = body.get("sourceJobTitle") != null ? body.get("sourceJobTitle").toString() : null;
        BigDecimal matchScore = body.get("matchScore") != null && !body.get("matchScore").toString().isBlank()
                ? new BigDecimal(body.get("matchScore").toString()) : null;

        libraryMapper.upsert(resolveEnterpriseId(), resumeId, sourceJobId, sourceJobTitle, matchScore, UserContext.getUserId());
        return Result.ok("已加入候选人简历库", null);
    }

    /**
     * 企业端：从企业候选人简历库移出（不影响求职者原始简历）
     */
    @DeleteMapping("/library/{resumeId}")
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<Void> removeFromLibrary(@PathVariable Long resumeId) {
        libraryMapper.deleteByEnterpriseAndResume(resolveEnterpriseId(), resumeId);
        return Result.ok("已移出候选人简历库", null);
    }

    @GetMapping("/{id}")
    public Result<ResumeRecord> detail(@PathVariable Long id) {
        return Result.ok(resumeRecordMapper.findById(id));
    }

    /**
     * 人工校对保存接口：仅求职者本人或管理员可修改简历内容
     */
    @PutMapping("/{id}/proofread")
    @RequireRole({"JOB_SEEKER", "ADMIN"})
    public Result<ResumeRecord> proofread(@PathVariable Long id, @RequestBody ResumeRecord record) {
        record.setId(id);
        record.setProofreadBy(UserContext.getUserId());
        resumeRecordMapper.updateProofread(record);
        return Result.ok("简历人工校对已保存", resumeRecordMapper.findById(id));
    }

    @DeleteMapping("/{id}")
    @RequireRole({"JOB_SEEKER", "ADMIN"})
    public Result<Void> delete(@PathVariable Long id) {
        resumeRecordMapper.deleteById(id);
        return Result.ok();
    }
}
