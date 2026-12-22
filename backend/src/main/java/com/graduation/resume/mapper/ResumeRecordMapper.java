package com.graduation.resume.mapper;

import com.graduation.resume.entity.ResumeRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ResumeRecordMapper {
    int insert(ResumeRecord record);
    ResumeRecord findById(@Param("id") Long id);
    List<ResumeRecord> findList(@Param("ownerUserId") Long ownerUserId,
                                @Param("proofreadStatus") String proofreadStatus,
                                @Param("keyword") String keyword);
    int updateProofread(ResumeRecord record);
    int deleteById(@Param("id") Long id);
    long countAll();
    long countVerified();
}
