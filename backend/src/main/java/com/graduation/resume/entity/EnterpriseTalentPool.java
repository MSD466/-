package com.graduation.resume.entity;

import java.time.LocalDateTime;

public class EnterpriseTalentPool {
    private Long id;
    private Long enterpriseId;
    private Long resumeId;
    private String talentGrade;
    private String customTagsJson;
    private String followUpNote;
    private Long addedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    // 关联展示
    private String candidateName;
    private String highestEducation;
    private String school;
    private String skillsJson;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEnterpriseId() { return enterpriseId; }
    public void setEnterpriseId(Long enterpriseId) { this.enterpriseId = enterpriseId; }
    public Long getResumeId() { return resumeId; }
    public void setResumeId(Long resumeId) { this.resumeId = resumeId; }
    public String getTalentGrade() { return talentGrade; }
    public void setTalentGrade(String talentGrade) { this.talentGrade = talentGrade; }
    public String getCustomTagsJson() { return customTagsJson; }
    public void setCustomTagsJson(String customTagsJson) { this.customTagsJson = customTagsJson; }
    public String getFollowUpNote() { return followUpNote; }
    public void setFollowUpNote(String followUpNote) { this.followUpNote = followUpNote; }
    public Long getAddedBy() { return addedBy; }
    public void setAddedBy(Long addedBy) { this.addedBy = addedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getCandidateName() { return candidateName; }
    public void setCandidateName(String candidateName) { this.candidateName = candidateName; }
    public String getHighestEducation() { return highestEducation; }
    public void setHighestEducation(String highestEducation) { this.highestEducation = highestEducation; }
    public String getSchool() { return school; }
    public void setSchool(String school) { this.school = school; }
    public String getSkillsJson() { return skillsJson; }
    public void setSkillsJson(String skillsJson) { this.skillsJson = skillsJson; }
}
