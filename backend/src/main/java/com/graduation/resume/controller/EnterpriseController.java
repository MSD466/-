package com.graduation.resume.controller;

import com.graduation.resume.common.Result;
import com.graduation.resume.entity.EnterpriseProfile;
import com.graduation.resume.mapper.EnterpriseProfileMapper;
import com.graduation.resume.security.RequireRole;
import com.graduation.resume.security.UserContext;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/enterprises")
public class EnterpriseController {
    private final EnterpriseProfileMapper enterpriseProfileMapper;

    public EnterpriseController(EnterpriseProfileMapper enterpriseProfileMapper) {
        this.enterpriseProfileMapper = enterpriseProfileMapper;
    }

    @GetMapping("/my")
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<EnterpriseProfile> myProfile() {
        return Result.ok(enterpriseProfileMapper.findByUserId(UserContext.getUserId()));
    }

    @PostMapping("/submit")
    @RequireRole({"ENTERPRISE", "ADMIN"})
    public Result<EnterpriseProfile> submit(@RequestBody EnterpriseProfile profile) {
        Long userId = UserContext.getUserId();
        EnterpriseProfile existing = enterpriseProfileMapper.findByUserId(userId);
        if (existing == null) {
            profile.setUserId(userId);
            profile.setAuditStatus("PENDING");
            enterpriseProfileMapper.insert(profile);
            return Result.ok("企业资质已提交，等待管理员审核", profile);
        } else {
            profile.setId(existing.getId());
            enterpriseProfileMapper.updateProfile(profile);
            return Result.ok("企业资质已更新并重新提交审核", enterpriseProfileMapper.findById(existing.getId()));
        }
    }

    @GetMapping
    @RequireRole({"ADMIN"})
    public Result<List<EnterpriseProfile>> list(@RequestParam(required = false) String auditStatus) {
        return Result.ok(enterpriseProfileMapper.findList(auditStatus));
    }

    @PostMapping("/{id}/audit")
    @RequireRole({"ADMIN"})
    public Result<Void> audit(@PathVariable Long id, @RequestBody Map<String, String> body) {
        enterpriseProfileMapper.audit(id, body.get("auditStatus"), body.get("auditRemark"), UserContext.getUserId());
        return Result.ok();
    }
}
