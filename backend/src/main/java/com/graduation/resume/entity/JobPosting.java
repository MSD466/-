package com.graduation.resume.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class JobPosting {
    private Long id;
    private Long enterpriseId;
    private Long publisherId;
    private String title;
    private String department;
    private String city;
    private Integer salaryMin;
    private Integer salaryMax;
    private String minEducation;
    private BigDecimal minWorkYears;
    private String majorRequirement;
    private String requiredSkillsJson;
    private String bonusSkillsJson;
    private String responsibilities;
    private String requirements;
    private String aiRiskLevel;
    private Integer aiRiskScore;
    private String aiRiskReason;
    private String auditStatus;
    private String publishStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    // 关联展示字段（非表列）
    private String companyName;
    private String companyIndustry;
    public String getCompanyIndustry() { return companyIndustry; }
    public void setCompanyIndustry(String value) { companyIndustry = value; }
    private String companyScale;
    public String getCompanyScale() { return companyScale; }
    public void setCompanyScale(String value) { companyScale = value; }
    private String companyCity;
    public String getCompanyCity() { return companyCity; }
    public void setCompanyCity(String value) { companyCity = value; }
    private String companyDescription;
    public String getCompanyDescription() { return companyDescription; }
    public void setCompanyDescription(String value) { companyDescription = value; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEnterpriseId() { return enterpriseId; }
    public void setEnterpriseId(Long enterpriseId) { this.enterpriseId = enterpriseId; }
    public Long getPublisherId() { return publisherId; }
    public void setPublisherId(Long publisherId) { this.publisherId = publisherId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public Integer getSalaryMin() { return salaryMin; }
    public void setSalaryMin(Integer salaryMin) { this.salaryMin = salaryMin; }
    public Integer getSalaryMax() { return salaryMax; }
    public void setSalaryMax(Integer salaryMax) { this.salaryMax = salaryMax; }
    public String getMinEducation() { return minEducation; }
    public void setMinEducation(String minEducation) { this.minEducation = minEducation; }
    public BigDecimal getMinWorkYears() { return minWorkYears; }
    public void setMinWorkYears(BigDecimal minWorkYears) { this.minWorkYears = minWorkYears; }
    public String getMajorRequirement() { return majorRequirement; }
    public void setMajorRequirement(String majorRequirement) { this.majorRequirement = majorRequirement; }
    public String getRequiredSkillsJson() { return requiredSkillsJson; }
    public void setRequiredSkillsJson(String requiredSkillsJson) { this.requiredSkillsJson = requiredSkillsJson; }
    public String getBonusSkillsJson() { return bonusSkillsJson; }
    public void setBonusSkillsJson(String bonusSkillsJson) { this.bonusSkillsJson = bonusSkillsJson; }
    public String getResponsibilities() { return responsibilities; }
    public void setResponsibilities(String responsibilities) { this.responsibilities = responsibilities; }
    public String getRequirements() { return requirements; }
    public void setRequirements(String requirements) { this.requirements = requirements; }
    public String getAiRiskLevel() { return aiRiskLevel; }
    public void setAiRiskLevel(String aiRiskLevel) { this.aiRiskLevel = aiRiskLevel; }
    public Integer getAiRiskScore() { return aiRiskScore; }
    public void setAiRiskScore(Integer aiRiskScore) { this.aiRiskScore = aiRiskScore; }
    public String getAiRiskReason() { return aiRiskReason; }
    public void setAiRiskReason(String aiRiskReason) { this.aiRiskReason = aiRiskReason; }
    public String getAuditStatus() { return auditStatus; }
    public void setAuditStatus(String auditStatus) { this.auditStatus = auditStatus; }
    public String getPublishStatus() { return publishStatus; }
    public void setPublishStatus(String publishStatus) { this.publishStatus = publishStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
}
