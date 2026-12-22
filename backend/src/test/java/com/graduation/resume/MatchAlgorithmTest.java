package com.graduation.resume;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.graduation.resume.config.AppProperties;
import com.graduation.resume.entity.JobPosting;
import com.graduation.resume.entity.MatchRecord;
import com.graduation.resume.entity.ResumeRecord;
import com.graduation.resume.entity.SkillTag;
import com.graduation.resume.service.DeepSeekClient;
import com.graduation.resume.service.MatchEngineService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MatchAlgorithmTest {

    @Test
    void testHybridMatchRankingOrder() {
        ObjectMapper mapper = new ObjectMapper();
        AppProperties props = new AppProperties(); // apiKey 为空 -> 自动使用离线语义降级模式
        DeepSeekClient client = new DeepSeekClient(props, mapper);
        MatchEngineService engine = new MatchEngineService(null, null, null, null, client, mapper);

        JobPosting job = new JobPosting();
        job.setId(1L);
        job.setTitle("Java后端开发工程师");
        job.setCity("桂林");
        job.setMinEducation("本科");
        job.setMinWorkYears(new BigDecimal("1.0"));
        job.setMajorRequirement("计算机、软件工程相关");
        job.setRequiredSkillsJson("[\"Java\",\"Spring Boot\",\"MyBatis\",\"MySQL\"]");
        job.setBonusSkillsJson("[\"Redis\",\"Vue 3\"]");
        job.setResponsibilities("负责Spring Boot与MyBatis后端服务及MySQL数据库开发");
        job.setRequirements("熟悉Java、Spring Boot、MySQL");

        ResumeRecord strongCandidate = new ResumeRecord();
        strongCandidate.setId(1L);
        strongCandidate.setCandidateName("张伟");
        strongCandidate.setHighestEducation("本科");
        strongCandidate.setMajor("软件工程");
        strongCandidate.setWorkYears(new BigDecimal("2.0"));
        strongCandidate.setExpectedCity("桂林");
        strongCandidate.setSkillsJson("[\"Java\",\"Spring Boot\",\"MyBatis\",\"MySQL\",\"Redis\"]");
        strongCandidate.setRawText("2年Java后端开发经验，熟练Spring Boot、MyBatis、MySQL、Redis后端架构开发");

        ResumeRecord weakCandidate = new ResumeRecord();
        weakCandidate.setId(2L);
        weakCandidate.setCandidateName("王五");
        weakCandidate.setHighestEducation("大专");
        weakCandidate.setMajor("市场营销");
        weakCandidate.setWorkYears(new BigDecimal("0.0"));
        weakCandidate.setExpectedCity("北京");
        weakCandidate.setSkillsJson("[\"Excel\"]");
        weakCandidate.setRawText("市场营销实习经历，熟悉活动策划与客户沟通");

        SkillTag javaTag = new SkillTag();
        javaTag.setTagName("Java");
        javaTag.setWeight(new BigDecimal("1.50"));

        MatchRecord highMatch = engine.computeMatch(strongCandidate, job, List.of(javaTag));
        MatchRecord lowMatch = engine.computeMatch(weakCandidate, job, List.of(javaTag));

        assertTrue(highMatch.getTotalScore().compareTo(lowMatch.getTotalScore()) > 0,
                "高契合度候选人综合匹配分应显著高于低契合度候选人");
        assertTrue(highMatch.getTotalScore().doubleValue() >= 75.0);
        assertNotNull(highMatch.getExplanation());
        assertTrue(highMatch.getMatchedSkillsJson().contains("Spring Boot"));
    }
}
