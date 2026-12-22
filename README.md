# 基于大模型的简历解析与岗位匹配推荐系统

> 桂林航天工业学院 2027 届软件工程本科毕业设计框架代码与全套交付文档  
> 技术栈：**Spring Boot 3.2 + JDK 17 + MyBatis 3 + MySQL 8.0 + Apache PDFBox/POI + DeepSeek LLM + Vue 3 + Vite + Element Plus + ECharts**

---

## 核心功能覆盖

1. **三类角色权限与企业资质审核**：求职者（`JOB_SEEKER`）、招聘企业（`ENTERPRISE`）、平台管理员（`ADMIN`），JWT 认证 + `@RequireRole` RBAC 拦截器。
2. **简历批量上传（PDF/Word）与结构化解析 + 人工校对**：Apache PDFBox / Apache POI 提取原文，DeepSeek 结构化 JSON 抽取（含超时重试与本地规则降级），前端提供“原文-结构化字段”左右对照校对工作台。
3. **岗位画像、技能标签体系维护与多条件检索**：支持必备/加分技能、同义词归一化映射及 MyBatis 动态 SQL 多条件筛选。
4. **人岗双向混合匹配打分与人工反馈校准**：`0.5 × 规则分 + 0.5 × 语义/LLM分`，输出分项得分、命中/缺失技能、可解释推荐理由，支持候选人排序、双向推荐与人工反馈校准。
5. **投递面试流转、筛选漏斗与企业人才库**：完整跟踪 `APPLIED → SCREENED → INTERVIEW → OFFER/REJECTED` 漏斗及企业自定义标签人才库。
6. **虚假招聘 AI 预检、话术检测与求职避雷社区**：岗位发布自动 AI 风控预检、话术风险分析、管理员复核及避雷社区申诉裁决。
7. **AI 多轮求职问答与运营报表导出**：DeepSeek 多轮对话助手、ECharts 筛选漏斗与匹配准确率/MAE 看板、UTF-8 CSV 报表一键导出。

---

## 交付文档导航

- [系统总体架构与匹配算法说明](file:///d:/2027毕业设计/毕设源代码/docs/architecture.md)
- [简历抽取字段规范（Extraction Schema）](file:///d:/2027毕业设计/毕设源代码/docs/extraction-schema.md)
- [数据库详细设计与 E-R 图](file:///d:/2027毕业设计/毕设源代码/docs/database-design.md)
- [MySQL 8.0 建表脚本](file:///d:/2027毕业设计/毕设源代码/sql/schema.sql) 与 [初始化演示数据](file:///d:/2027毕业设计/毕设源代码/sql/init_data.sql)
- [标注样例数据集](file:///d:/2027毕业设计/毕设源代码/docs/evaluation-samples.json) 与 [评测方案说明](file:///d:/2027毕业设计/毕设源代码/docs/evaluation-report.md)
- [部署与运行文档](file:///d:/2027毕业设计/毕设源代码/docs/deployment.md)
