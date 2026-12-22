package com.graduation.resume.mapper;

import com.graduation.resume.entity.RiskAuditLog;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface RiskAuditLogMapper {
    @Insert("INSERT INTO risk_audit_log(target_type, target_id, submitted_by, content_text, ai_risk_level, ai_risk_score, risk_flags_json, ai_analysis, review_status) " +
            "VALUES(#{targetType}, #{targetId}, #{submittedBy}, #{contentText}, #{aiRiskLevel}, #{aiRiskScore}, #{riskFlagsJson}, #{aiAnalysis}, #{reviewStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(RiskAuditLog log);

    @Select("<script>SELECT * FROM risk_audit_log <where><if test='reviewStatus != null and reviewStatus != \"\"'>review_status = #{reviewStatus}</if></where> ORDER BY created_at DESC</script>")
    List<RiskAuditLog> findList(@Param("reviewStatus") String reviewStatus);

    @Update("UPDATE risk_audit_log SET review_status=#{reviewStatus}, reviewer_id=#{reviewerId}, review_remark=#{reviewRemark}, reviewed_at=NOW() WHERE id=#{id}")
    int review(@Param("id") Long id, @Param("reviewStatus") String reviewStatus,
               @Param("reviewerId") Long reviewerId, @Param("reviewRemark") String reviewRemark);
}
