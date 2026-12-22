# 系统总体架构设计

## 1. 四层前后端分离架构

```mermaid
flowchart TD
    subgraph View["视图层 (Vue 3 + Vite + Element Plus + ECharts)"]
        V1["求职者端：简历上传校对 / 岗位推荐 / 投递跟踪 / 避雷社区 / AI问答"]
        V2["企业端：资质认证 / 岗位画像发布 / 候选人匹配排序 / 面试漏斗 / 人才库"]
        V3["管理员端：资质审核 / 技能标签体系 / 虚假招聘复核 / 申诉裁决 / 运营报表"]
    end

    subgraph Controller["控制层 (Spring Boot 3 RESTful Controller + JWT RBAC 拦截器)"]
        C1["Auth / Enterprise / Resume / SkillTag / Job / Match / Application / Risk / Chat / Analytics"]
    end

    subgraph Service["业务逻辑层 (Service + 智能能力封装)"]
        S1["文档解析引擎 (Apache PDFBox + Apache POI)"]
        S2["DeepSeek 大模型服务 (JSON结构化约束 + 超时重试 + 本地规则降级)"]
        S3["混合匹配引擎 (规则硬门槛/加权得分 + 语义相似度/LLM可解释推理 + 人工反馈校准)"]
        S4["虚假招聘风险识别引擎 (规则特征库 + AI话术研判)"]
    end

    subgraph DAO["数据访问层 (MyBatis 3 Mapper + MySQL 8.0)"]
        D1["12张业务核心表 (用户/企业/技能/简历/岗位/匹配/投递/人才库/风控/社区/对话)"]
    end

    View -->|"HTTPS / JSON + Bearer JWT"| Controller
    Controller --> Service
    Service --> DAO
    S2 -->|"OpenAI-Compatible REST API"| LLM["DeepSeek 大语言模型 API"]
```

## 2. 人岗混合匹配打分算法公式

为兼顾**可解释性、硬门槛刚性约束**与**语义泛化能力**，系统采用“规则打分 + 语义/大模型推理”加权融合机制：

$$\text{TotalScore} = 0.50 \times \text{RuleScore} + 0.50 \times \text{SemanticScore}$$

其中规则分 $\text{RuleScore}$ 由四个维度加权组成：
- 技能匹配度（45%）：必备技能覆盖率（加权）占 35% + 加分技能覆盖率占 10%，支持基于 `skill_tag.synonyms_json` 的同义词归一化匹配；
- 学历达标度（20%）：满足或高于岗位 `min_education` 得 100 分，低一档得 60 分，低两档及以上得 20 分；
- 工作年限匹配度（20%）：满足 `min_work_years` 得 100 分，不足时按比例折算；
- 专业与城市意向契合度（15%）：专业关键词与期望城市综合评估。

语义分 $\text{SemanticScore}$ 优先由 DeepSeek 大模型基于简历项目经历与岗位职责进行深度语义评估，同时生成结构化的**可解释推荐理由**；若处于离线/降级模式，则自动切换至基于词频-余弦相似度（TF-Cosine）的本地语义评分引擎。
