package com.graduation.resume.mapper;

import com.graduation.resume.entity.MatchRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface MatchRecordMapper {
    int upsert(MatchRecord record);
    MatchRecord findById(@Param("id") Long id);
    MatchRecord findByResumeAndJob(@Param("resumeId") Long resumeId, @Param("jobId") Long jobId);
    List<MatchRecord> findByJobOrderByScore(@Param("jobId") Long jobId);
    List<MatchRecord> findByResumeOrderByScore(@Param("resumeId") Long resumeId);
    List<MatchRecord> findAllRecent();
    int updateFeedback(@Param("id") Long id,
                       @Param("humanFeedback") String humanFeedback,
                       @Param("calibratedScore") BigDecimal calibratedScore,
                       @Param("feedbackComment") String feedbackComment,
                       @Param("feedbackBy") Long feedbackBy);
    Map<String, Object> getAccuracySummary();
}
