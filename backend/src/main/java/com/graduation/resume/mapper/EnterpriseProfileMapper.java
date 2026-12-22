package com.graduation.resume.mapper;

import com.graduation.resume.entity.EnterpriseProfile;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface EnterpriseProfileMapper {
    @Select("SELECT * FROM enterprise_profile WHERE user_id = #{userId} LIMIT 1")
    EnterpriseProfile findByUserId(Long userId);

    @Select("SELECT * FROM enterprise_profile WHERE id = #{id}")
    EnterpriseProfile findById(Long id);

    @Select("<script>SELECT * FROM enterprise_profile <where><if test='auditStatus != null and auditStatus != \"\"'>audit_status = #{auditStatus}</if></where> ORDER BY created_at DESC</script>")
    List<EnterpriseProfile> findList(@Param("auditStatus") String auditStatus);

    @Insert("INSERT INTO enterprise_profile(user_id, company_name, credit_code, industry, scale, city, description, license_url, audit_status) " +
            "VALUES(#{userId}, #{companyName}, #{creditCode}, #{industry}, #{scale}, #{city}, #{description}, #{licenseUrl}, #{auditStatus})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(EnterpriseProfile profile);

    @Update("UPDATE enterprise_profile SET company_name=#{companyName}, credit_code=#{creditCode}, industry=#{industry}, " +
            "scale=#{scale}, city=#{city}, description=#{description}, license_url=#{licenseUrl}, audit_status='PENDING' WHERE id=#{id}")
    int updateProfile(EnterpriseProfile profile);

    @Update("UPDATE enterprise_profile SET audit_status=#{auditStatus}, audit_remark=#{auditRemark}, auditor_id=#{auditorId}, audited_at=NOW() WHERE id=#{id}")
    int audit(@Param("id") Long id, @Param("auditStatus") String auditStatus,
              @Param("auditRemark") String auditRemark, @Param("auditorId") Long auditorId);
}
