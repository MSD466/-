package com.graduation.resume.mapper;

import com.graduation.resume.entity.JobApplication;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface JobApplicationMapper {
    int insert(JobApplication application);
    int updateStage(JobApplication application);
    JobApplication findById(@Param("id") Long id);
    List<JobApplication> findList(@Param("jobId") Long jobId,
                                  @Param("applicantUserId") Long applicantUserId,
                                  @Param("stage") String stage);
    List<Map<String, Object>> countByStage();
}
