package com.graduation.resume.mapper;

import com.graduation.resume.entity.AvoidPitfallPost;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface AvoidPitfallPostMapper {
    @Select("<script>SELECT p.*, u.real_name AS author_name FROM avoid_pitfall_post p LEFT JOIN sys_user u ON p.author_id = u.id " +
            "<where><if test='companyName != null and companyName != \"\"'>p.company_name LIKE CONCAT('%', #{companyName}, '%')</if>" +
            "<if test='appealStatus != null and appealStatus != \"\"'>AND p.appeal_status = #{appealStatus}</if></where> " +
            "ORDER BY p.created_at DESC</script>")
    List<AvoidPitfallPost> findList(@Param("companyName") String companyName, @Param("appealStatus") String appealStatus);

    @Insert("INSERT INTO avoid_pitfall_post(author_id, company_name, title, content, risk_tags_json, post_status, appeal_status) " +
            "VALUES(#{authorId}, #{companyName}, #{title}, #{content}, #{riskTagsJson}, 'PUBLISHED', 'NONE')")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AvoidPitfallPost post);

    @Update("UPDATE avoid_pitfall_post SET appeal_content=#{appealContent}, appeal_status='PENDING', post_status='APPEALING' WHERE id=#{id}")
    int submitAppeal(@Param("id") Long id, @Param("appealContent") String appealContent);

    @Update("UPDATE avoid_pitfall_post SET appeal_status=#{appealStatus}, post_status=#{postStatus}, admin_remark=#{adminRemark} WHERE id=#{id}")
    int handleAppeal(@Param("id") Long id, @Param("appealStatus") String appealStatus,
                     @Param("postStatus") String postStatus, @Param("adminRemark") String adminRemark);
}
