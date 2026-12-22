package com.graduation.resume.mapper;

import com.graduation.resume.entity.ResumeRecord;
import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface EnterpriseResumeLibraryMapper {

    @Update("CREATE TABLE IF NOT EXISTS `enterprise_resume_library` (" +
            "`id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID'," +
            "`enterprise_id` BIGINT NOT NULL COMMENT '企业ID'," +
            "`resume_id` BIGINT NOT NULL COMMENT '简历ID'," +
            "`source_job_id` BIGINT DEFAULT NULL COMMENT '来源匹配岗位ID'," +
            "`source_job_title` VARCHAR(128) DEFAULT NULL COMMENT '来源匹配岗位名称'," +
            "`match_score` DECIMAL(5,2) DEFAULT NULL COMMENT '入库时匹配得分'," +
            "`added_by` BIGINT NOT NULL COMMENT '操作HR用户ID'," +
            "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            "`updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
            "PRIMARY KEY (`id`)," +
            "UNIQUE KEY `uk_ent_lib_resume` (`enterprise_id`, `resume_id`)," +
            "KEY `idx_ent_lib_enterprise` (`enterprise_id`)" +
            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='企业候选人简历库表'")
    void createTableIfNotExists();

    @Insert("INSERT INTO enterprise_resume_library(enterprise_id, resume_id, source_job_id, source_job_title, match_score, added_by) " +
            "VALUES(#{enterpriseId}, #{resumeId}, #{sourceJobId}, #{sourceJobTitle}, #{matchScore}, #{addedBy}) " +
            "ON DUPLICATE KEY UPDATE source_job_id=VALUES(source_job_id), source_job_title=VALUES(source_job_title), " +
            "match_score=VALUES(match_score), added_by=VALUES(added_by), updated_at=NOW()")
    int upsert(@Param("enterpriseId") Long enterpriseId,
               @Param("resumeId") Long resumeId,
               @Param("sourceJobId") Long sourceJobId,
               @Param("sourceJobTitle") String sourceJobTitle,
               @Param("matchScore") BigDecimal matchScore,
               @Param("addedBy") Long addedBy);

    @Select("<script>" +
            "SELECT r.*, u.id AS candidateUserId, j.id AS sourceJobId, l.source_job_title AS sourceJobTitle, l.match_score AS matchScore, l.updated_at AS collectedAt " +
            "FROM enterprise_resume_library l " +
            "INNER JOIN resume_record r ON l.resume_id = r.id " +
            "LEFT JOIN sys_user u ON u.id = r.owner_user_id AND u.role = 'JOB_SEEKER' AND u.status = 1 " +
            "LEFT JOIN job_posting j ON j.id = l.source_job_id AND j.enterprise_id = l.enterprise_id AND j.publish_status != 'DELETED' " +
            "WHERE (#{enterpriseId} IS NULL OR l.enterprise_id = #{enterpriseId}) " +
            "<if test='keyword != null and keyword != \"\"'>" +
            "AND (r.candidate_name LIKE CONCAT('%', #{keyword}, '%') " +
            "OR r.school LIKE CONCAT('%', #{keyword}, '%') " +
            "OR r.major LIKE CONCAT('%', #{keyword}, '%') " +
            "OR r.expected_position LIKE CONCAT('%', #{keyword}, '%') " +
            "OR l.source_job_title LIKE CONCAT('%', #{keyword}, '%') " +
            "OR CAST(r.skills_json AS CHAR) LIKE CONCAT('%', #{keyword}, '%')) " +
            "</if>" +
            "ORDER BY l.updated_at DESC" +
            "</script>")
    List<ResumeRecord> findResumesByEnterprise(@Param("enterpriseId") Long enterpriseId,
                                               @Param("keyword") String keyword);

    @Select("SELECT resume_id FROM enterprise_resume_library WHERE enterprise_id = #{enterpriseId}")
    List<Long> findResumeIdsByEnterprise(@Param("enterpriseId") Long enterpriseId);

    @Delete("DELETE FROM enterprise_resume_library WHERE enterprise_id = #{enterpriseId} AND resume_id = #{resumeId}")
    int deleteByEnterpriseAndResume(@Param("enterpriseId") Long enterpriseId,
                                    @Param("resumeId") Long resumeId);
}
