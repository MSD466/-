package com.graduation.resume.mapper;

import com.graduation.resume.entity.JobApplication;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface JobApplicationMapper {
    @org.apache.ibatis.annotations.Select("SELECT id FROM job_posting WHERE id = #{id} AND publish_status = 'OPEN' FOR UPDATE")
    Long lockOpenJob(@Param("id") Long id);

    int insert(JobApplication application);
    int updateStage(JobApplication application);
    JobApplication findById(@Param("id") Long id);
    List<JobApplication> findList(@Param("jobId") Long jobId,
                                  @Param("applicantUserId") Long applicantUserId,
                                  @Param("stage") String stage);
    List<Map<String, Object>> countByStage();
}
