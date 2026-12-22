package com.graduation.resume.mapper;

import com.graduation.resume.entity.EnterpriseTalentPool;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface EnterpriseTalentPoolMapper {
    @Select("SELECT t.*, r.candidate_name, r.highest_education, r.school, r.skills_json " +
            "FROM enterprise_talent_pool t LEFT JOIN resume_record r ON t.resume_id = r.id " +
            "WHERE (#{enterpriseId} IS NULL OR t.enterprise_id = #{enterpriseId}) ORDER BY t.updated_at DESC")
    List<EnterpriseTalentPool> findByEnterprise(@Param("enterpriseId") Long enterpriseId);

    @Insert("INSERT INTO enterprise_talent_pool(enterprise_id, resume_id, talent_grade, custom_tags_json, follow_up_note, added_by) " +
            "VALUES(#{enterpriseId}, #{resumeId}, #{talentGrade}, #{customTagsJson}, #{followUpNote}, #{addedBy}) " +
            "ON DUPLICATE KEY UPDATE talent_grade=VALUES(talent_grade), custom_tags_json=VALUES(custom_tags_json), follow_up_note=VALUES(follow_up_note)")
    int upsert(EnterpriseTalentPool item);

    @Delete("DELETE FROM enterprise_talent_pool WHERE id = #{id}")
    int deleteById(Long id);
}
