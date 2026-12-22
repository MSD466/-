package com.graduation.resume.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class MatchRecord {
    private Long id;
    private Long resumeId;
    private Long jobId;
    private BigDecimal ruleScore;
    private BigDecimal semanticScore;
    private BigDecimal totalScore;
    private String dimensionScoresJson;
    private String matchedSkillsJson;
    private String missingSkillsJson;
    private String explanation;
    private String matchEngine;
    private String humanFeedback;
    private BigDecimal calibratedScore;
    private String feedbackComment;
    private Long feedbackBy;
    private LocalDateTime feedbackAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    // 关联展示字段
    private String candidateName;
    private Long candidateUserId;
    private String highestEducation;
    private BigDecimal workYears;
    private String jobTitle;
    private String jobCity;
    private Long publisherId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getResumeId() { return resumeId; }
    public void setResumeId(Long resumeId) { this.resumeId = resumeId; }
    public Long getJobId() { return jobId; }
    public void setJobId(Long jobId) { this.jobId = jobId; }
    public BigDecimal getRuleScore() { return ruleScore; }
    public void setRuleScore(BigDecimal ruleScore) { this.ruleScore = ruleScore; }
    public BigDecimal getSemanticScore() { return semanticScore; }
    public void setSemanticScore(BigDecimal semanticScore) { this.semanticScore = semanticScore; }
    public BigDecimal getTotalScore() { return totalScore; }
    public void setTotalScore(BigDecimal totalScore) { this.totalScore = totalScore; }
    public String getDimensionScoresJson() { return dimensionScoresJson; }
    public void setDimensionScoresJson(String dimensionScoresJson) { this.dimensionScoresJson = dimensionScoresJson; }
    public String getMatchedSkillsJson() { return matchedSkillsJson; }
    public void setMatchedSkillsJson(String matchedSkillsJson) { this.matchedSkillsJson = matchedSkillsJson; }
    public String getMissingSkillsJson() { return missingSkillsJson; }
    public void setMissingSkillsJson(String missingSkillsJson) { this.missingSkillsJson = missingSkillsJson; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public String getMatchEngine() { return matchEngine; }
    public void setMatchEngine(String matchEngine) { this.matchEngine = matchEngine; }
    public String getHumanFeedback() { return humanFeedback; }
    public void setHumanFeedback(String humanFeedback) { this.humanFeedback = humanFeedback; }
    public BigDecimal getCalibratedScore() { return calibratedScore; }
    public void setCalibratedScore(BigDecimal calibratedScore) { this.calibratedScore = calibratedScore; }
    public String getFeedbackComment() { return feedbackComment; }
    public void setFeedbackComment(String feedbackComment) { this.feedbackComment = feedbackComment; }
    public Long getFeedbackBy() { return feedbackBy; }
    public void setFeedbackBy(Long feedbackBy) { this.feedbackBy = feedbackBy; }
    public LocalDateTime getFeedbackAt() { return feedbackAt; }
    public void setFeedbackAt(LocalDateTime feedbackAt) { this.feedbackAt = feedbackAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public String getCandidateName() { return candidateName; }
    public void setCandidateName(String candidateName) { this.candidateName = candidateName; }
    public Long getCandidateUserId() { return candidateUserId; }
    public void setCandidateUserId(Long candidateUserId) { this.candidateUserId = candidateUserId; }
    public String getHighestEducation() { return highestEducation; }
    public void setHighestEducation(String highestEducation) { this.highestEducation = highestEducation; }
    public BigDecimal getWorkYears() { return workYears; }
    public void setWorkYears(BigDecimal workYears) { this.workYears = workYears; }
    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public String getJobCity() { return jobCity; }
    public void setJobCity(String jobCity) { this.jobCity = jobCity; }
    public Long getPublisherId() { return publisherId; }
    public void setPublisherId(Long publisherId) { this.publisherId = publisherId; }
}
