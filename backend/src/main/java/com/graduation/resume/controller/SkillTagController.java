package com.graduation.resume.controller;

import com.graduation.resume.common.Result;
import com.graduation.resume.entity.SkillTag;
import com.graduation.resume.mapper.SkillTagMapper;
import com.graduation.resume.security.RequireRole;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/skills")
public class SkillTagController {
    private final SkillTagMapper skillTagMapper;

    public SkillTagController(SkillTagMapper skillTagMapper) {
        this.skillTagMapper = skillTagMapper;
    }

    @GetMapping
    public Result<List<SkillTag>> list(@RequestParam(required = false) String category) {
        return Result.ok(skillTagMapper.findList(category));
    }

    @PostMapping
    @RequireRole({"ADMIN", "ENTERPRISE"})
    public Result<SkillTag> create(@RequestBody SkillTag tag) {
        if (tag.getWeight() == null) tag.setWeight(BigDecimal.ONE);
        if (tag.getStatus() == null) tag.setStatus(1);
        if (tag.getSynonymsJson() == null || tag.getSynonymsJson().isBlank()) tag.setSynonymsJson("[]");
        skillTagMapper.insert(tag);
        return Result.ok(tag);
    }

    @PutMapping("/{id}")
    @RequireRole({"ADMIN", "ENTERPRISE"})
    public Result<SkillTag> update(@PathVariable Long id, @RequestBody SkillTag tag) {
        tag.setId(id);
        skillTagMapper.update(tag);
        return Result.ok(tag);
    }

    @DeleteMapping("/{id}")
    @RequireRole({"ADMIN"})
    public Result<Void> delete(@PathVariable Long id) {
        skillTagMapper.deleteById(id);
        return Result.ok();
    }
}
