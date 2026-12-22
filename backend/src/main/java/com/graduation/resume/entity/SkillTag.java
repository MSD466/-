package com.graduation.resume.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class SkillTag {
    private Long id;
    private String tagName;
    private String category;
    private String synonymsJson;
    private BigDecimal weight;
    private String description;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTagName() { return tagName; }
    public void setTagName(String tagName) { this.tagName = tagName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getSynonymsJson() { return synonymsJson; }
    public void setSynonymsJson(String synonymsJson) { this.synonymsJson = synonymsJson; }
    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
