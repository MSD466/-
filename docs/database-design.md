# 数据库详细设计与 E-R 图

## 1. 数据库选型与规范
- 数据库引擎：MySQL 8.0（InnoDB 引擎，`utf8mb4_unicode_ci` 字符集）
- 持久化框架：MyBatis 3（Spring Boot Starter + XML 动态 SQL）
- 设计原则：面向三类角色与七大核心业务模块，采用关系型主表 + JSON 半结构化字段（用于存储技能列表、教育/工作/项目经历数组及分项评分），兼顾范式约束与大模型抽取结果灵活性。

## 2. 核心实体关系 E-R 图

```mermaid
erDiagram
    SYS_USER ||--o| ENTERPRISE_PROFILE : "1:1 企业资质"
    SYS_USER ||--o{ RESUME_RECORD : "上传/拥有简历"
    ENTERPRISE_PROFILE ||--o{ JOB_POSTING : "发布岗位"
    RESUME_RECORD ||--o{ MATCH_RECORD : "参与匹配"
    JOB_POSTING ||--o{ MATCH_RECORD : "匹配候选人"
    RESUME_RECORD ||--o{ JOB_APPLICATION : "投递"
    JOB_POSTING ||--o{ JOB_APPLICATION : "收到投递"
    ENTERPRISE_PROFILE ||--o{ ENTERPRISE_TALENT_POOL : "沉淀人才"
    RESUME_RECORD ||--o{ ENTERPRISE_TALENT_POOL : "入库"
    JOB_POSTING ||--o{ RISK_AUDIT_LOG : "AI预检与复核"
    SYS_USER ||--o{ AVOID_PITFALL_POST : "发布避雷帖"
    SYS_USER ||--o{ AI_CHAT_SESSION : "发起AI咨询"
    AI_CHAT_SESSION ||--o{ AI_CHAT_MESSAGE : "多轮对话消息"
```

## 3. 核心数据表清单（共 12 张表）

| 序号 | 表名 | 所属模块 | 核心职责 |
| --- | --- | --- | --- |
| 1 | `sys_user` | 权限认证 | 求职者、企业、管理员三类账号与角色状态 |
| 2 | `enterprise_profile` | 资质审核 | 企业工商信息、统一社会信用代码与管理员审核状态 |
| 3 | `skill_tag` | 技能标签体系 | 标准技能词典、分类、同义词映射与默认权重 |
| 4 | `resume_record` | 简历解析与校对 | PDF/Word 原文、大模型抽取 JSON、结构化字段及人工校对状态 |
| 5 | `job_posting` | 岗位画像与检索 | 岗位硬门槛、必备/加分技能、AI 虚假招聘风险预检结果 |
| 6 | `match_record` | 人岗双向匹配 | 规则分、语义分、综合分、分项得分、可解释理由与人工反馈校准 |
| 7 | `job_application` | 投递与筛选漏斗 | 投递阶段流转（已投递→初筛→面试→录用/淘汰）与面试安排 |
| 8 | `enterprise_talent_pool` | 企业人才库 | 候选人分级（A/B/C）、企业自定义标签与跟进备注 |
| 9 | `risk_audit_log` | 虚假招聘风控 | 岗位预检/话术风险检测日志与管理员复核结论 |
| 10 | `avoid_pitfall_post` | 求职避雷社区 | 求职者避雷帖发布、企业申诉与管理员裁决 |
| 11 | `ai_chat_session` | AI 多轮问答 | 求职者/HR 的 AI 咨询会话元数据 |
| 12 | `ai_chat_message` | AI 多轮问答 | 多轮对话上下文消息记录 |

完整 DDL 见 [schema.sql](file:///d:/2027毕业设计/毕设源代码/sql/schema.sql)，初始化演示数据见 [init_data.sql](file:///d:/2027毕业设计/毕设源代码/sql/init_data.sql)。
