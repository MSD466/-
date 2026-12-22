package com.graduation.resume.mapper;

import com.graduation.resume.entity.JobPosting;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface JobPostingMapper {
    int insert(JobPosting job);
    int update(JobPosting job);
    int deleteOwned(@Param("id") Long id, @Param("publisherId") Long publisherId);
    JobPosting findById(@Param("id") Long id);
    List<JobPosting> search(@Param("keyword") String keyword,
                            @Param("city") String city,
                            @Param("minEducation") String minEducation,
                            @Param("skill") String skill,
                            @Param("publishStatus") String publishStatus,
                            @Param("enterpriseId") Long enterpriseId);
    int updateAuditStatus(@Param("id") Long id, @Param("auditStatus") String auditStatus);
    long countOpen();
}
