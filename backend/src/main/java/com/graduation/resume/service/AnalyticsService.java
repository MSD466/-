package com.graduation.resume.service;

import com.graduation.resume.entity.MatchRecord;
import com.graduation.resume.mapper.JobApplicationMapper;
import com.graduation.resume.mapper.JobPostingMapper;
import com.graduation.resume.mapper.MatchRecordMapper;
import com.graduation.resume.mapper.ResumeRecordMapper;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 运营报表统计与导出服务：筛选漏斗、匹配准确率、人工反馈校准指标与 CSV 导出
 */
@Service
public class AnalyticsService {
    private final ResumeRecordMapper resumeRecordMapper;
    private final JobPostingMapper jobPostingMapper;
    private final MatchRecordMapper matchRecordMapper;
    private final JobApplicationMapper jobApplicationMapper;

    public AnalyticsService(ResumeRecordMapper resumeRecordMapper,
                            JobPostingMapper jobPostingMapper,
                            MatchRecordMapper matchRecordMapper,
                            JobApplicationMapper jobApplicationMapper) {
        this.resumeRecordMapper = resumeRecordMapper;
        this.jobPostingMapper = jobPostingMapper;
        this.matchRecordMapper = matchRecordMapper;
        this.jobApplicationMapper = jobApplicationMapper;
    }

    public Map<String, Object> getDashboardOverview() {
        Map<String, Object> result = new LinkedHashMap<>();
        long totalResumes = resumeRecordMapper.countAll();
        long verifiedResumes = resumeRecordMapper.countVerified();
        long openJobs = jobPostingMapper.countOpen();

        result.put("totalResumes", totalResumes);
        result.put("verifiedResumes", verifiedResumes);
        result.put("proofreadRate", totalResumes > 0 ? Math.round(verifiedResumes * 10000.0 / totalResumes) / 100.0 : 0.0);
        result.put("openJobs", openJobs);

        // 筛选漏斗统计
        Map<String, Long> stageCounts = new LinkedHashMap<>();
        stageCounts.put("APPLIED", 0L);
        stageCounts.put("SCREENED", 0L);
        stageCounts.put("INTERVIEW", 0L);
        stageCounts.put("OFFER", 0L);
        stageCounts.put("REJECTED", 0L);
        for (Map<String, Object> row : jobApplicationMapper.countByStage()) {
            String stage = String.valueOf(row.get("stage"));
            long cnt = ((Number) row.get("cnt")).longValue();
            stageCounts.put(stage, cnt);
        }
        result.put("funnel", stageCounts);

        // 匹配准确率与人工校准指标
        Map<String, Object> acc = matchRecordMapper.getAccuracySummary();
        long rated = acc != null && acc.get("ratedMatches") != null ? ((Number) acc.get("ratedMatches")).longValue() : 0L;
        long accurate = acc != null && acc.get("accurateMatches") != null ? ((Number) acc.get("accurateMatches")).longValue() : 0L;
        double accuracyRate = rated > 0 ? Math.round(accurate * 10000.0 / rated) / 100.0 : 0.0;

        Map<String, Object> matchMetrics = new LinkedHashMap<>();
        if (acc != null) {
            matchMetrics.putAll(acc);
        }
        matchMetrics.put("accuracyRate", accuracyRate);
        result.put("matchMetrics", matchMetrics);
        return result;
    }

    public String exportMatchReportCsv() {
        List<MatchRecord> records = matchRecordMapper.findAllRecent();
        StringBuilder sb = new StringBuilder("\uFEFF"); // UTF-8 BOM 防止 Excel 中文乱码
        sb.append("匹配ID,候选人,学历,年限,岗位名称,城市,规则分,语义分,综合分,人工反馈,校准分,匹配引擎\n");
        for (MatchRecord r : records) {
            sb.append(r.getId()).append(',')
              .append(csvEscape(r.getCandidateName())).append(',')
              .append(csvEscape(r.getHighestEducation())).append(',')
              .append(r.getWorkYears()).append(',')
              .append(csvEscape(r.getJobTitle())).append(',')
              .append(csvEscape(r.getJobCity())).append(',')
              .append(r.getRuleScore()).append(',')
              .append(r.getSemanticScore()).append(',')
              .append(r.getTotalScore()).append(',')
              .append(csvEscape(r.getHumanFeedback())).append(',')
              .append(r.getCalibratedScore() != null ? r.getCalibratedScore() : "").append(',')
              .append(csvEscape(r.getMatchEngine())).append('\n');
        }
        return sb.toString();
    }

    private String csvEscape(String val) {
        if (val == null) return "";
        String escaped = val.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
