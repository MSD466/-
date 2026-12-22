-- ============================================================================
-- 基于大模型的简历解析与岗位匹配推荐系统 - MySQL 8.0 数据库建表脚本
-- Charset: utf8mb4 / Collation: utf8mb4_unicode_ci
-- ============================================================================

CREATE DATABASE IF NOT EXISTS `resume_match_system`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE `resume_match_system`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 1. 系统用户表（三类角色：JOB_SEEKER 求职者 / ENTERPRISE 招聘企业 / ADMIN 平台管理员）
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户主键ID',
    `username` VARCHAR(64) NOT NULL COMMENT '登录账号',
    `password_hash` VARCHAR(128) NOT NULL COMMENT '密码哈希（BCrypt）',
    `real_name` VARCHAR(64) DEFAULT NULL COMMENT '真实姓名/昵称',
    `email` VARCHAR(128) DEFAULT NULL COMMENT '邮箱',
    `phone` VARCHAR(32) DEFAULT NULL COMMENT '手机号',
    `role` VARCHAR(20) NOT NULL DEFAULT 'JOB_SEEKER' COMMENT '角色: JOB_SEEKER/ENTERPRISE/ADMIN',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1正常 0禁用',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    KEY `idx_role` (`role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- 2. 企业资质信息与审核表
DROP TABLE IF EXISTS `enterprise_profile`;
CREATE TABLE `enterprise_profile` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '企业ID',
    `user_id` BIGINT NOT NULL COMMENT '关联企业账号ID',
    `company_name` VARCHAR(128) NOT NULL COMMENT '企业全称',
    `credit_code` VARCHAR(64) NOT NULL COMMENT '统一社会信用代码',
    `industry` VARCHAR(64) DEFAULT NULL COMMENT '所属行业',
    `scale` VARCHAR(32) DEFAULT NULL COMMENT '企业规模（如100-499人）',
    `city` VARCHAR(64) DEFAULT NULL COMMENT '所在城市',
    `description` TEXT COMMENT '企业简介',
    `license_url` VARCHAR(255) DEFAULT NULL COMMENT '营业执照附件路径',
    `audit_status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '审核状态: PENDING/APPROVED/REJECTED',
    `audit_remark` VARCHAR(255) DEFAULT NULL COMMENT '审核意见',
    `auditor_id` BIGINT DEFAULT NULL COMMENT '审核管理员ID',
    `audited_at` DATETIME DEFAULT NULL COMMENT '审核时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_id` (`user_id`),
    KEY `idx_audit_status` (`audit_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='企业资质与审核表';

-- 3. 技能标签体系表
DROP TABLE IF EXISTS `skill_tag`;
CREATE TABLE `skill_tag` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '标签ID',
    `tag_name` VARCHAR(64) NOT NULL COMMENT '标准技能名称（如 Spring Boot）',
    `category` VARCHAR(32) NOT NULL COMMENT '分类: LANGUAGE/FRAMEWORK/DATABASE/AI/DEVOPS/SOFT_SKILL',
    `synonyms_json` JSON DEFAULT NULL COMMENT '同义词/别名列表 JSON（如 ["SpringBoot","springboot"]）',
    `weight` DECIMAL(4,2) NOT NULL DEFAULT 1.00 COMMENT '默认匹配权重系数',
    `description` VARCHAR(255) DEFAULT NULL COMMENT '技能说明',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1启用 0停用',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tag_name` (`tag_name`),
    KEY `idx_category` (`category`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='技能标签体系表';

-- 4. 简历解析与结构化入库表
DROP TABLE IF EXISTS `resume_record`;
CREATE TABLE `resume_record` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '简历ID',
    `owner_user_id` BIGINT NOT NULL COMMENT '上传者用户ID（求职者本人或企业HR批量导入）',
    `batch_id` VARCHAR(64) DEFAULT NULL COMMENT '批量上传批次号',
    `file_name` VARCHAR(255) NOT NULL COMMENT '原始文件名',
    `file_type` VARCHAR(16) NOT NULL COMMENT '文件类型: PDF/DOC/DOCX/TEXT',
    `file_path` VARCHAR(512) DEFAULT NULL COMMENT '服务器存储路径',
    `raw_text` LONGTEXT COMMENT 'Apache PDFBox/POI 提取的原始纯文本',
    `candidate_name` VARCHAR(64) DEFAULT NULL COMMENT '候选人姓名',
    `gender` VARCHAR(16) DEFAULT NULL COMMENT '性别',
    `phone` VARCHAR(32) DEFAULT NULL COMMENT '联系电话',
    `email` VARCHAR(128) DEFAULT NULL COMMENT '电子邮箱',
    `highest_education` VARCHAR(32) DEFAULT NULL COMMENT '最高学历: 大专/本科/硕士/博士/其他',
    `school` VARCHAR(128) DEFAULT NULL COMMENT '毕业院校',
    `major` VARCHAR(128) DEFAULT NULL COMMENT '专业',
    `graduation_year` INT DEFAULT NULL COMMENT '毕业年份',
    `work_years` DECIMAL(4,1) NOT NULL DEFAULT 0.0 COMMENT '工作年限（年）',
    `expected_position` VARCHAR(128) DEFAULT NULL COMMENT '期望岗位',
    `expected_city` VARCHAR(64) DEFAULT NULL COMMENT '期望城市',
    `expected_salary` VARCHAR(64) DEFAULT NULL COMMENT '期望薪资',
    `skills_json` JSON DEFAULT NULL COMMENT '标准化技能标签列表 JSON',
    `education_json` JSON DEFAULT NULL COMMENT '教育经历列表 JSON',
    `work_experience_json` JSON DEFAULT NULL COMMENT '工作经历列表 JSON',
    `project_experience_json` JSON DEFAULT NULL COMMENT '项目经历列表 JSON',
    `self_evaluation` TEXT COMMENT '个人总结/亮点',
    `ai_extracted_json` JSON DEFAULT NULL COMMENT '大模型原始结构化抽取结果 JSON',
    `parse_source` VARCHAR(32) NOT NULL DEFAULT 'DEEPSEEK' COMMENT '抽取来源: DEEPSEEK/FALLBACK_RULE',
    `parse_status` VARCHAR(20) NOT NULL DEFAULT 'SUCCESS' COMMENT '解析状态: PENDING/SUCCESS/FAILED',
    `proofread_status` VARCHAR(20) NOT NULL DEFAULT 'UNVERIFIED' COMMENT '人工校对状态: UNVERIFIED/VERIFIED',
    `proofread_by` BIGINT DEFAULT NULL COMMENT '校对人ID',
    `proofread_at` DATETIME DEFAULT NULL COMMENT '校对时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_owner_user` (`owner_user_id`),
    KEY `idx_batch_id` (`batch_id`),
    KEY `idx_education_years` (`highest_education`, `work_years`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='简历结构化解析表';

-- 5. 岗位画像与发布表
DROP TABLE IF EXISTS `job_posting`;
CREATE TABLE `job_posting` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '岗位ID',
    `enterprise_id` BIGINT NOT NULL COMMENT '所属企业ID',
    `publisher_id` BIGINT NOT NULL COMMENT '发布人用户ID',
    `title` VARCHAR(128) NOT NULL COMMENT '岗位名称',
    `department` VARCHAR(64) DEFAULT NULL COMMENT '所属部门',
    `city` VARCHAR(64) NOT NULL COMMENT '工作城市',
    `salary_min` INT DEFAULT NULL COMMENT '最低月薪(K)',
    `salary_max` INT DEFAULT NULL COMMENT '最高月薪(K)',
    `min_education` VARCHAR(32) NOT NULL DEFAULT '本科' COMMENT '最低学历要求',
    `min_work_years` DECIMAL(4,1) NOT NULL DEFAULT 0.0 COMMENT '最低工作年限要求',
    `major_requirement` VARCHAR(128) DEFAULT NULL COMMENT '专业要求（如计算机相关）',
    `required_skills_json` JSON NOT NULL COMMENT '必备技能列表 JSON',
    `bonus_skills_json` JSON DEFAULT NULL COMMENT '加分技能列表 JSON',
    `responsibilities` TEXT NOT NULL COMMENT '岗位职责',
    `requirements` TEXT NOT NULL COMMENT '任职要求',
    `ai_risk_level` VARCHAR(16) NOT NULL DEFAULT 'LOW' COMMENT 'AI预检风险等级: LOW/MEDIUM/HIGH',
    `ai_risk_score` INT NOT NULL DEFAULT 0 COMMENT 'AI风险评分(0-100)',
    `ai_risk_reason` VARCHAR(512) DEFAULT NULL COMMENT 'AI预检风险说明',
    `audit_status` VARCHAR(20) NOT NULL DEFAULT 'APPROVED' COMMENT '审核状态: PENDING/APPROVED/REJECTED',
    `publish_status` VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT '发布状态: OPEN/CLOSED',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_enterprise` (`enterprise_id`),
    KEY `idx_city_edu` (`city`, `min_education`),
    KEY `idx_risk_audit` (`ai_risk_level`, `audit_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='岗位画像与发布表';

-- 6. 人岗匹配打分与人工反馈校准表
DROP TABLE IF EXISTS `match_record`;
CREATE TABLE `match_record` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '匹配记录ID',
    `resume_id` BIGINT NOT NULL COMMENT '简历ID',
    `job_id` BIGINT NOT NULL COMMENT '岗位ID',
    `rule_score` DECIMAL(5,2) NOT NULL COMMENT '规则匹配分(0-100)',
    `semantic_score` DECIMAL(5,2) NOT NULL COMMENT '语义相似度/大模型评分(0-100)',
    `total_score` DECIMAL(5,2) NOT NULL COMMENT '综合匹配分(0-100)',
    `dimension_scores_json` JSON DEFAULT NULL COMMENT '分项得分 JSON（education/experience/skill/project）',
    `matched_skills_json` JSON DEFAULT NULL COMMENT '命中的必备/加分技能 JSON',
    `missing_skills_json` JSON DEFAULT NULL COMMENT '缺失的关键技能 JSON',
    `explanation` TEXT COMMENT '可解释推荐理由与优劣势分析',
    `match_engine` VARCHAR(32) NOT NULL DEFAULT 'HYBRID_DEEPSEEK' COMMENT '引擎: HYBRID_DEEPSEEK/HYBRID_FALLBACK',
    `human_feedback` VARCHAR(20) NOT NULL DEFAULT 'UNRATED' COMMENT '人工反馈: UNRATED/ACCURATE/OVERESTIMATED/UNDERESTIMATED',
    `calibrated_score` DECIMAL(5,2) DEFAULT NULL COMMENT '人工校准后评分(0-100)',
    `feedback_comment` VARCHAR(512) DEFAULT NULL COMMENT '人工反馈说明',
    `feedback_by` BIGINT DEFAULT NULL COMMENT '反馈人ID',
    `feedback_at` DATETIME DEFAULT NULL COMMENT '反馈时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_resume_job` (`resume_id`, `job_id`),
    KEY `idx_job_score` (`job_id`, `total_score` DESC),
    KEY `idx_feedback` (`human_feedback`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='人岗双向匹配与人工反馈校准表';

-- 7. 投递与面试筛选漏斗表
DROP TABLE IF EXISTS `job_application`;
CREATE TABLE `job_application` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '投递ID',
    `job_id` BIGINT NOT NULL COMMENT '岗位ID',
    `resume_id` BIGINT NOT NULL COMMENT '简历ID',
    `applicant_user_id` BIGINT NOT NULL COMMENT '求职者用户ID',
    `match_score_snapshot` DECIMAL(5,2) DEFAULT NULL COMMENT '投递时匹配分快照',
    `stage` VARCHAR(20) NOT NULL DEFAULT 'APPLIED' COMMENT '漏斗阶段: APPLIED/SCREENED/INTERVIEW/OFFER/REJECTED',
    `interview_time` DATETIME DEFAULT NULL COMMENT '面试时间',
    `interview_location` VARCHAR(128) DEFAULT NULL COMMENT '面试地点/线上链接',
    `interviewer` VARCHAR(64) DEFAULT NULL COMMENT '面试官',
    `interview_note` TEXT COMMENT '面试评价/淘汰原因',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_job_resume` (`job_id`, `resume_id`),
    KEY `idx_stage` (`stage`),
    KEY `idx_applicant` (`applicant_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='简历投递与面试管理表';

-- 8. 标签化企业人才库表
DROP TABLE IF EXISTS `enterprise_talent_pool`;
CREATE TABLE `enterprise_talent_pool` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '人才库记录ID',
    `enterprise_id` BIGINT NOT NULL COMMENT '企业ID',
    `resume_id` BIGINT NOT NULL COMMENT '简历ID',
    `talent_grade` VARCHAR(8) NOT NULL DEFAULT 'B' COMMENT '人才评级: A/B/C',
    `custom_tags_json` JSON DEFAULT NULL COMMENT '企业自定义标签 JSON（如 ["高潜","Java后端","急招储备"]）',
    `follow_up_note` VARCHAR(512) DEFAULT NULL COMMENT 'HR跟进备注',
    `added_by` BIGINT NOT NULL COMMENT '录入人ID',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ent_resume` (`enterprise_id`, `resume_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='标签化企业人才库表';

-- 9. 虚假招聘风险检测与管理员复核表
DROP TABLE IF EXISTS `risk_audit_log`;
CREATE TABLE `risk_audit_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '风控记录ID',
    `target_type` VARCHAR(20) NOT NULL COMMENT '对象类型: JOB_POSTING/CHAT_SCRIPT',
    `target_id` BIGINT DEFAULT NULL COMMENT '关联岗位ID（话术分析可为空）',
    `submitted_by` BIGINT NOT NULL COMMENT '提交人ID',
    `content_text` TEXT NOT NULL COMMENT '待检测文本（岗位描述或招聘话术）',
    `ai_risk_level` VARCHAR(16) NOT NULL COMMENT '风险等级: LOW/MEDIUM/HIGH',
    `ai_risk_score` INT NOT NULL COMMENT '风险分(0-100)',
    `risk_flags_json` JSON DEFAULT NULL COMMENT '命中风险特征列表 JSON',
    `ai_analysis` TEXT COMMENT '大模型风险分析建议',
    `review_status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '管理员复核状态: PENDING/CONFIRMED_FRAUD/CLEARED',
    `reviewer_id` BIGINT DEFAULT NULL COMMENT '复核管理员ID',
    `review_remark` VARCHAR(255) DEFAULT NULL COMMENT '复核结论说明',
    `reviewed_at` DATETIME DEFAULT NULL COMMENT '复核时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_review_status` (`review_status`),
    KEY `idx_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='虚假招聘AI预检与复核日志表';

-- 10. 求职避雷社区与企业申诉表
DROP TABLE IF EXISTS `avoid_pitfall_post`;
CREATE TABLE `avoid_pitfall_post` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '帖子ID',
    `author_id` BIGINT NOT NULL COMMENT '发帖用户ID',
    `company_name` VARCHAR(128) NOT NULL COMMENT '涉及企业名称',
    `title` VARCHAR(128) NOT NULL COMMENT '帖子标题',
    `content` TEXT NOT NULL COMMENT '避雷经历详情',
    `risk_tags_json` JSON DEFAULT NULL COMMENT '避雷标签 JSON（如 ["培训贷","押金","薪资虚假"]）',
    `post_status` VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' COMMENT '状态: PUBLISHED/APPEALING/HIDDEN',
    `appeal_content` TEXT COMMENT '企业申诉说明',
    `appeal_status` VARCHAR(20) DEFAULT 'NONE' COMMENT '申诉状态: NONE/PENDING/APPROVED/REJECTED',
    `admin_remark` VARCHAR(255) DEFAULT NULL COMMENT '管理员裁决备注',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_company_name` (`company_name`),
    KEY `idx_appeal_status` (`appeal_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='求职避雷社区与申诉表';

-- 11. AI 多轮求职问答会话表
DROP TABLE IF EXISTS `ai_chat_session`;
CREATE TABLE `ai_chat_session` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '会话ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `title` VARCHAR(128) NOT NULL DEFAULT '新求职咨询会话' COMMENT '会话标题',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI求职问答会话表';

-- 12. AI 多轮求职问答消息表
DROP TABLE IF EXISTS `ai_chat_message`;
CREATE TABLE `ai_chat_message` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    `session_id` BIGINT NOT NULL COMMENT '会话ID',
    `role` VARCHAR(16) NOT NULL COMMENT '角色: user/assistant',
    `content` TEXT NOT NULL COMMENT '消息内容',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_session_id` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI求职问答消息表';

-- 13. 人企直聊站内消息表
DROP TABLE IF EXISTS `direct_message`;
CREATE TABLE `direct_message` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    `sender_id` BIGINT NOT NULL COMMENT '发送方用户ID',
    `receiver_id` BIGINT NOT NULL COMMENT '接收方用户ID',
    `job_id` BIGINT DEFAULT NULL COMMENT '关联岗位ID',
    `resume_id` BIGINT DEFAULT NULL COMMENT '关联简历ID',
    `content` TEXT NOT NULL COMMENT '消息内容',
    `msg_type` VARCHAR(20) NOT NULL DEFAULT 'TEXT' COMMENT '消息类型: TEXT/AI_GREETING/RECALLED',
    `is_read` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已读: 0未读 1已读',
    `read_at` DATETIME DEFAULT NULL COMMENT '已读时间',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
    PRIMARY KEY (`id`),
    KEY `idx_pair_job` (`sender_id`, `receiver_id`, `job_id`),
    KEY `idx_receiver_read` (`receiver_id`, `is_read`),
    KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='人企直聊站内消息表';

-- 14. 企业候选人简历库表（HR 从智能匹配中筛选加入）
DROP TABLE IF EXISTS `enterprise_resume_library`;
CREATE TABLE `enterprise_resume_library` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    `enterprise_id` BIGINT NOT NULL COMMENT '企业ID',
    `resume_id` BIGINT NOT NULL COMMENT '简历ID',
    `source_job_id` BIGINT DEFAULT NULL COMMENT '来源匹配岗位ID',
    `source_job_title` VARCHAR(128) DEFAULT NULL COMMENT '来源匹配岗位名称',
    `match_score` DECIMAL(5,2) DEFAULT NULL COMMENT '入库时匹配得分',
    `added_by` BIGINT NOT NULL COMMENT '操作HR用户ID',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_ent_lib_resume` (`enterprise_id`, `resume_id`),
    KEY `idx_ent_lib_enterprise` (`enterprise_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='企业候选人简历库表';

SET FOREIGN_KEY_CHECKS = 1;
