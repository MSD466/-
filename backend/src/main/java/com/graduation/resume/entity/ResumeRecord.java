package com.graduation.resume.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ResumeRecord {
    private Long id;
    private Long ownerUserId;
    private String batchId;
    private String fileName;
    private String fileType;
    private String filePath;
    private String rawText;
    private String candidateName;
    private String gender;
    private String phone;
    private String email;
    private String highestEducation;
    private String school;
    private String major;
    private Integer graduationYear;
    private BigDecimal workYears;
    private String expectedPosition;
    private String expectedCity;
    private String expectedSalary;
    private String skillsJson;
    private String educationJson;
    private String workExperienceJson;
    private String projectExperienceJson;
    private String selfEvaluation;
    private String aiExtractedJson;
    private String parseSource;
    private String parseStatus;
    private String proofreadStatus;
    private Long proofreadBy;
    private LocalDateTime proofreadAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 联表扩展字段（企业候选人简历库展示用）
    private Long sourceJobId;
    private Long candidateUserId;
    public Long getSourceJobId() { return sourceJobId; }
    public void setSourceJobId(Long id) { sourceJobId = id; }
    public Long getCandidateUserId() { return candidateUserId; }
    public void setCandidateUserId(Long id) { candidateUserId = id; }
    private String sourceJobTitle;
    private BigDecimal matchScore;
    private LocalDateTime collectedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(Long ownerUserId) { this.ownerUserId = ownerUserId; }
    public String getBatchId() { return batchId; }
    public void setBatchId(String batchId) { this.batchId = batchId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getRawText() { return rawText; }
    public void setRawText(String rawText) { this.rawText = rawText; }
    public String getCandidateName() { return candidateName; }
    public void setCandidateName(String candidateName) { this.candidateName = candidateName; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getHighestEducation() { return highestEducation; }
    public void setHighestEducation(String highestEducation) { this.highestEducation = highestEducation; }
    public String getSchool() { return school; }
    public void setSchool(String school) { this.school = school; }
    public String getMajor() { return major; }
    public void setMajor(String major) { this.major = major; }
    public Integer getGraduationYear() { return graduationYear; }
    public void setGraduationYear(Integer graduationYear) { this.graduationYear = graduationYear; }
    public BigDecimal getWorkYears() { return workYears; }
    public void setWorkYears(BigDecimal workYears) { this.workYears = workYears; }
    public String getExpectedPosition() { return expectedPosition; }
    public void setExpectedPosition(String expectedPosition) { this.expectedPosition = expectedPosition; }
    public String getExpectedCity() { return expectedCity; }
    public void setExpectedCity(String expectedCity) { this.expectedCity = expectedCity; }
    public String getExpectedSalary() { return expectedSalary; }
    public void setExpectedSalary(String expectedSalary) { this.expectedSalary = expectedSalary; }
    public String getSkillsJson() { return skillsJson; }
    public void setSkillsJson(String skillsJson) { this.skillsJson = skillsJson; }
    public String getEducationJson() { return educationJson; }
    public void setEducationJson(String educationJson) { this.educationJson = educationJson; }
    public String getWorkExperienceJson() { return workExperienceJson; }
    public void setWorkExperienceJson(String workExperienceJson) { this.workExperienceJson = workExperienceJson; }
    public String getProjectExperienceJson() { return projectExperienceJson; }
    public void setProjectExperienceJson(String projectExperienceJson) { this.projectExperienceJson = projectExperienceJson; }
    public String getSelfEvaluation() { return selfEvaluation; }
    public void setSelfEvaluation(String selfEvaluation) { this.selfEvaluation = selfEvaluation; }
    public String getAiExtractedJson() { return aiExtractedJson; }
    public void setAiExtractedJson(String aiExtractedJson) { this.aiExtractedJson = aiExtractedJson; }
    public String getParseSource() { return parseSource; }
    public void setParseSource(String parseSource) { this.parseSource = parseSource; }
    public String getParseStatus() { return parseStatus; }
    public void setParseStatus(String parseStatus) { this.parseStatus = parseStatus; }
    public String getProofreadStatus() { return proofreadStatus; }
    public void setProofreadStatus(String proofreadStatus) { this.proofreadStatus = proofreadStatus; }
    public Long getProofreadBy() { return proofreadBy; }
    public void setProofreadBy(Long proofreadBy) { this.proofreadBy = proofreadBy; }
    public LocalDateTime getProofreadAt() { return proofreadAt; }
    public void setProofreadAt(LocalDateTime proofreadAt) { this.proofreadAt = proofreadAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getSourceJobTitle() { return sourceJobTitle; }
    public void setSourceJobTitle(String sourceJobTitle) { this.sourceJobTitle = sourceJobTitle; }
    public BigDecimal getMatchScore() { return matchScore; }
    public void setMatchScore(BigDecimal matchScore) { this.matchScore = matchScore; }
    public LocalDateTime getCollectedAt() { return collectedAt; }
    public void setCollectedAt(LocalDateTime collectedAt) { this.collectedAt = collectedAt; }
}
