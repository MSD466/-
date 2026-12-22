package com.graduation.resume.mapper;

import com.graduation.resume.entity.SkillTag;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface SkillTagMapper {
    @Select("<script>SELECT * FROM skill_tag <where><if test='category != null and category != \"\"'>category = #{category}</if></where> ORDER BY category, weight DESC</script>")
    List<SkillTag> findList(@Param("category") String category);

    @Select("SELECT * FROM skill_tag WHERE status = 1")
    List<SkillTag> findAllActive();

    @Insert("INSERT INTO skill_tag(tag_name, category, synonyms_json, weight, description, status) " +
            "VALUES(#{tagName}, #{category}, #{synonymsJson}, #{weight}, #{description}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SkillTag tag);

    @Update("UPDATE skill_tag SET tag_name=#{tagName}, category=#{category}, synonyms_json=#{synonymsJson}, " +
            "weight=#{weight}, description=#{description}, status=#{status} WHERE id=#{id}")
    int update(SkillTag tag);

    @Delete("DELETE FROM skill_tag WHERE id = #{id}")
    int deleteById(Long id);
}
