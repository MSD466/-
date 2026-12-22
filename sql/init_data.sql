-- ============================================================================
-- 初始化演示数据脚本
-- 默认演示账号密码均为: 123456 (系统启动时亦会在开发模式下兼容校验演示密码)
-- ============================================================================
USE `resume_match_system`;
SET NAMES utf8mb4;

-- 1. 三类角色演示账号（密码均为 123456 的 BCrypt 哈希）
INSERT INTO `sys_user` (`id`, `username`, `password_hash`, `real_name`, `email`, `phone`, `role`, `status`) VALUES
(1, 'admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '系统管理员', 'admin@resumematch.edu.cn', '13800000001', 'ADMIN', 1),
(2, 'hr_guilin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '李经理(航天科技HR)', 'hr@aerotech.cn', '13800000002', 'ENTERPRISE', 1),
(3, 'seeker_mo', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '莫同学', 'mo@guat.edu.cn', '13800000003', 'JOB_SEEKER', 1)
ON DUPLICATE KEY UPDATE `real_name` = VALUES(`real_name`);

-- 2. 企业资质信息
INSERT INTO `enterprise_profile` (`id`, `user_id`, `company_name`, `credit_code`, `industry`, `scale`, `city`, `description`, `audit_status`, `audit_remark`, `auditor_id`, `audited_at`) VALUES
(1, 2, '桂林智航软件科技有限公司', '91450300MA5K88888X', '互联网/人工智能', '100-499人', '桂林', '专注智能制造软件、企业级Web应用与大模型行业解决方案的高新技术企业。', 'APPROVED', '营业执照与信用代码核验通过', 1, NOW())
ON DUPLICATE KEY UPDATE `company_name` = VALUES(`company_name`);

-- 3. 技能标签体系（覆盖后端、前端、数据库、AI、运维、软技能）
INSERT INTO `skill_tag` (`tag_name`, `category`, `synonyms_json`, `weight`, `description`) VALUES
('Java', 'LANGUAGE', '["JDK","JDK17","Java8","Java17","J2EE"]', 1.50, '主流企业级后端开发语言'),
('Spring Boot', 'FRAMEWORK', '["SpringBoot","Spring-Boot","SB3"]', 1.50, 'Java微服务与Web开发核心框架'),
('MyBatis', 'FRAMEWORK', '["MyBatis-Plus","MyBatisPlus","iBatis"]', 1.20, 'Java持久层ORM框架'),
('Vue 3', 'FRAMEWORK', '["Vue","Vue3","Vue.js","Vuejs"]', 1.40, '现代前端渐进式框架'),
('MySQL', 'DATABASE', '["MySQL8","InnoDB","SQL"]', 1.30, '关系型数据库'),
('Redis', 'DATABASE', '["Redis缓存","分布式缓存"]', 1.10, '高性能内存键值数据库'),
('Python', 'LANGUAGE', '["Python3","Py"]', 1.30, '数据分析与AI开发语言'),
('LLM应用开发', 'AI', '["大模型","DeepSeek","Prompt Engineering","提示词工程","RAG","LangChain"]', 1.60, '大语言模型提示词工程与API集成'),
('Docker', 'DEVOPS', '["容器化","Docker Compose","K8s"]', 1.00, '容器化部署工具'),
('Git', 'DEVOPS', '["GitHub","GitLab","Gitee"]', 0.80, '版本控制系统')
ON DUPLICATE KEY UPDATE `weight` = VALUES(`weight`);

-- 4. 示例结构化简历
INSERT INTO `resume_record` (
    `id`, `owner_user_id`, `batch_id`, `file_name`, `file_type`, `raw_text`,
    `candidate_name`, `gender`, `phone`, `email`, `highest_education`, `school`, `major`, `graduation_year`,
    `work_years`, `expected_position`, `expected_city`, `expected_salary`,
    `skills_json`, `education_json`, `work_experience_json`, `project_experience_json`,
    `self_evaluation`, `parse_source`, `parse_status`, `proofread_status`
) VALUES
(1, 3, 'BATCH-INIT-001', '张伟_Java后端开发简历.pdf', 'PDF',
 '张伟，男，本科，桂林航天工业学院软件工程专业2024届毕业生，2年Java后端开发经验。熟练掌握Java、Spring Boot、MyBatis、MySQL、Redis，了解Vue 3与DeepSeek大模型API集成。项目经历：1.智能招聘与简历解析平台，负责Spring Boot后端架构、PDFBox文档解析和DeepSeek提示词抽取。2.电商订单中心重构，使用Redis缓存将查询RT降低45%。',
 '张伟', '男', '13912345678', 'zhangwei@example.com', '本科', '桂林航天工业学院', '软件工程', 2024,
 2.0, 'Java后端开发工程师', '桂林', '10K-14K',
 '["Java","Spring Boot","MyBatis","MySQL","Redis","Vue 3","LLM应用开发"]',
 '[{"school":"桂林航天工业学院","major":"软件工程","degree":"本科","startDate":"2020-09","endDate":"2024-06"}]',
 '[{"company":"南宁某信息科技有限公司","title":"Java开发工程师","startDate":"2024-07","endDate":"至今","summary":"负责企业级业务系统后端API研发与MySQL慢查询优化"}]',
 '[{"name":"基于大模型的简历解析与岗位匹配系统","role":"核心开发","techStack":["Spring Boot","MyBatis","Vue 3","DeepSeek"],"highlights":"实现PDF/Word文本抽取、结构化JSON解析与规则+语义混合匹配打分"}]',
 '具备扎实的Java全栈开发基础与大模型工程落地经验，代码规范严谨。',
 'DEEPSEEK', 'SUCCESS', 'VERIFIED'),

(2, 2, 'BATCH-INIT-001', '李娜_前端开发工程师.docx', 'DOCX',
 '李娜，女，本科，计算机科学与技术专业，3年前端开发经验。精通Vue 3、TypeScript、Element Plus、ECharts数据可视化，熟悉Node.js与Git协作流程。主导过招聘数据漏斗大屏与表单校对工作台研发。',
 '李娜', '女', '13987654321', 'lina@example.com', '本科', '桂林电子科技大学', '计算机科学与技术', 2023,
 3.0, 'Vue 3前端开发工程师', '深圳', '14K-18K',
 '["Vue 3","Git"]',
 '[{"school":"桂林电子科技大学","major":"计算机科学与技术","degree":"本科","startDate":"2019-09","endDate":"2023-06"}]',
 '[{"company":"深圳某SaaS科技公司","title":"前端工程师","startDate":"2023-07","endDate":"至今","summary":"负责B端中后台系统、可视化报表及富交互校对界面研发"}]',
 '[{"name":"企业智能招聘中台前端","role":"前端负责人","techStack":["Vue 3","Vite","Pinia","Element Plus","ECharts"],"highlights":"封装简历原文对照校对组件与筛选漏斗可视化看板"}]',
 '注重用户体验与前端工程化质量，具备良好的跨团队沟通能力。',
 'DEEPSEEK', 'SUCCESS', 'UNVERIFIED')
ON DUPLICATE KEY UPDATE `candidate_name` = VALUES(`candidate_name`);

-- 5. 示例岗位画像
INSERT INTO `job_posting` (
    `id`, `enterprise_id`, `publisher_id`, `title`, `department`, `city`,
    `salary_min`, `salary_max`, `min_education`, `min_work_years`, `major_requirement`,
    `required_skills_json`, `bonus_skills_json`, `responsibilities`, `requirements`,
    `ai_risk_level`, `ai_risk_score`, `ai_risk_reason`, `audit_status`, `publish_status`
) VALUES
(1, 1, 2, 'Java后端开发工程师（AI应用方向）', '智能平台研发部', '桂林',
 10, 16, '本科', 1.0, '计算机、软件工程相关专业',
 '["Java","Spring Boot","MyBatis","MySQL"]',
 '["Redis","LLM应用开发","Vue 3","Docker"]',
 '1. 负责公司智能招聘与文档解析系统的Spring Boot后端架构设计与开发；2. 集成DeepSeek等大语言模型API，优化Prompt结构化输出稳定性；3. 参与MySQL数据库设计与性能调优。',
 '1. 本科及以上学历，计算机或软件工程相关专业，1年以上Java开发经验；2. 熟练掌握Spring Boot、MyBatis、MySQL；3. 有大模型API接入或Vue 3前后端联调经验者优先。',
 'LOW', 8, '岗位描述清晰规范，薪资与任职要求合理，未检测到虚假招聘或收费风险特征。', 'APPROVED', 'OPEN'),

(2, 1, 2, '高级Vue 3前端开发工程师', '产品体验部', '桂林',
 12, 18, '本科', 2.0, '计算机相关专业',
 '["Vue 3","Git"]',
 '["Docker","LLM应用开发"]',
 '1. 负责企业级B端智能招聘平台的前端架构与页面实现；2. 使用ECharts构建漏斗分析与数据报表大屏。',
 '1. 本科及以上学历，2年以上Vue 3项目实战经验；2. 熟悉Element Plus、Pinia及前后端RESTful联调。',
 'LOW', 10, '岗位职责明确，无异常引流或押金话术。', 'APPROVED', 'OPEN')
ON DUPLICATE KEY UPDATE `title` = VALUES(`title`);

-- 6. 示例匹配记录与人工反馈
INSERT INTO `match_record` (
    `id`, `resume_id`, `job_id`, `rule_score`, `semantic_score`, `total_score`,
    `dimension_scores_json`, `matched_skills_json`, `missing_skills_json`, `explanation`,
    `match_engine`, `human_feedback`, `calibrated_score`, `feedback_comment`, `feedback_by`, `feedback_at`
) VALUES
(1, 1, 1, 93.50, 91.00, 92.25,
 '{"education":100,"experience":100,"skill":95,"project":88}',
 '["Java","Spring Boot","MyBatis","MySQL","Redis","LLM应用开发","Vue 3"]',
 '["Docker"]',
 '【综合匹配度 92.25 分（高度推荐）】1. 学历与年限完全达标：软件工程本科+2年工作经验，满足岗位“本科+1年”硬性门槛；2. 技能高度契合：命中全部4项必备技能（Java/Spring Boot/MyBatis/MySQL）及3项加分技能（Redis/LLM应用开发/Vue 3）；3. 项目语义相关性极高：具备简历解析与DeepSeek大模型工程落地经验；4. 唯一短板：缺少Docker容器化实战描述，建议面试考察部署经验。',
 'HYBRID_DEEPSEEK', 'ACCURATE', 92.00, '候选人背景与岗位高度吻合，系统评分准确。', 2, NOW()),
(2, 2, 2, 86.00, 88.50, 87.25,
 '{"education":100,"experience":100,"skill":80,"project":85}',
 '["Vue 3","Git"]',
 '["Docker","LLM应用开发"]',
 '【综合匹配度 87.25 分（推荐面试）】候选人具备3年Vue 3及ECharts中后台开发经验，与岗位职责高度匹配，必备技能全部命中，建议安排技术初面。',
 'HYBRID_DEEPSEEK', 'UNRATED', NULL, NULL, NULL, NULL)
ON DUPLICATE KEY UPDATE `total_score` = VALUES(`total_score`);

-- 7. 示例投递漏斗数据
INSERT INTO `job_application` (`id`, `job_id`, `resume_id`, `applicant_user_id`, `match_score_snapshot`, `stage`, `interview_time`, `interview_location`, `interviewer`, `interview_note`) VALUES
(1, 1, 1, 3, 92.25, 'INTERVIEW', DATE_ADD(NOW(), INTERVAL 2 DAY), '腾讯会议 888-666-2027', '王技术总监', '简历匹配度高，已安排一面技术评估'),
(2, 2, 2, 3, 87.25, 'SCREENED', NULL, NULL, NULL, '初筛通过，待约面')
ON DUPLICATE KEY UPDATE `stage` = VALUES(`stage`);

-- 8. 示例企业人才库
INSERT INTO `enterprise_talent_pool` (`id`, `enterprise_id`, `resume_id`, `talent_grade`, `custom_tags_json`, `follow_up_note`, `added_by`) VALUES
(1, 1, 1, 'A', '["Java后端","大模型经验","高匹配度"]', '重点跟进候选人，技术栈与研发部高度契合', 2)
ON DUPLICATE KEY UPDATE `talent_grade` = VALUES(`talent_grade`);

-- 9. 示例虚假招聘风控日志与避雷社区帖子
INSERT INTO `risk_audit_log` (`id`, `target_type`, `target_id`, `submitted_by`, `content_text`, `ai_risk_level`, `ai_risk_score`, `risk_flags_json`, `ai_analysis`, `review_status`, `reviewer_id`, `review_remark`, `reviewed_at`) VALUES
(1, 'CHAT_SCRIPT', NULL, 3, '您好，零基础包就业月薪2万，入职前需先参加岗前实训并办理19800元分期贷款，签保底协议。', 'HIGH', 94, '["零基础高薪诱饵","岗前收费/培训贷","分期贷款话术"]', '检测到典型“培训贷/转招培”虚假招聘高危特征：以零基础高薪为诱饵要求求职者办理高额分期贷款，强烈建议求职者提高警惕并远离。', 'CONFIRMED_FRAUD', 1, '确认为典型培训贷违规话术，已加入平台风险案例库', NOW())
ON DUPLICATE KEY UPDATE `ai_risk_score` = VALUES(`ai_risk_score`);

INSERT INTO `avoid_pitfall_post` (`id`, `author_id`, `company_name`, `title`, `content`, `risk_tags_json`, `post_status`, `appeal_status`) VALUES
(1, 3, '某虚假实训外包公司（示例）', '警惕“先培训后入职”办理分期贷款套路', '面试过程几乎不问技术问题，直接推销19800元Java岗前培训班并引导签署分期协议，请同学们求职时务必核验企业资质，拒绝任何形式的入职前收费。', '["培训贷","入职前收费","虚假招聘"]', 'PUBLISHED', 'NONE')
ON DUPLICATE KEY UPDATE `title` = VALUES(`title`);

-- 10. 示例人企直聊站内消息
INSERT INTO `direct_message` (`id`, `sender_id`, `receiver_id`, `job_id`, `resume_id`, `content`, `msg_type`, `is_read`, `read_at`, `created_at`) VALUES
(1, 3, 2, 1, 1, '李经理您好！看到贵司在招「Java后端开发工程师（AI应用方向）」，我有2年Spring Boot+MyBatis+MySQL后端研发经验，且主导过基于DeepSeek大模型的简历解析与岗位匹配平台开发，与贵司技术栈高度契合，期待有机会进一步沟通！', 'AI_GREETING', 1, NOW(), DATE_SUB(NOW(), INTERVAL 25 MINUTE)),
(2, 2, 3, 1, 1, '莫同学你好，已看到你的简历和匹配评分（92.25分），你在Spring Boot与DeepSeek API集成方面的项目经历非常亮眼！方便明天下午安排一场线上技术一面吗？', 'TEXT', 0, NULL, DATE_SUB(NOW(), INTERVAL 10 MINUTE))
ON DUPLICATE KEY UPDATE `content` = VALUES(`content`);
