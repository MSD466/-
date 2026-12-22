# 系统评测方案与量化指标说明

## 1. 简历结构化抽取评测（Extraction Evaluation）

使用 [evaluation-samples.json](file:///d:/2027毕业设计/毕设源代码/docs/evaluation-samples.json) 中的 `extractionSamples` 作为基准标注集（后续在开发与测试阶段可扩展至 50~100 份真实/脱敏简历）：

- **单值字段准确率（Exact Match Accuracy）**：针对 `candidateName`、`highestEducation`、`school`、`major`、`workYears` 计算完全一致率。
- **技能标签抽取 F1 值**：将归一化后的预测技能集合 $P$ 与人工标准标注集合 $G$ 比对：
  $$\text{Precision} = \frac{|P \cap G|}{|P|}, \quad \text{Recall} = \frac{|P \cap G|}{|G|}, \quad F_1 = \frac{2 \cdot \text{Precision} \cdot \text{Recall}}{\text{Precision} + \text{Recall}}$$
- **人工校对闭环率**：通过数据库 `resume_record.proofread_status = 'VERIFIED'` 统计校对覆盖率与人工修正频次，定位 Prompt 易错字段。

## 2. 人岗匹配与排序评测（Matching & Ranking Evaluation）

针对 `matchingSamples` 与系统线上积累的人工反馈记录（`match_record` 表）：

- **人工反馈准确率（Accuracy Rate）**：
  $$\text{AccuracyRate} = \frac{\text{反馈为 ACCURATE 的记录数}}{\text{已人工反馈总记录数}} \times 100\%$$
- **评分平均绝对误差（MAE）**：对比系统原始综合分 `total_score` 与 HR 人工校准分 `calibrated_score`：
  $$\text{MAE} = \frac{1}{N} \sum_{i=1}^{N} |y_i - \hat{y}_i|$$
- **排序质量（NDCG@K）**：验证高契合度候选人（`expertGrade = 3`）是否稳定排在低契合度候选人（`expertGrade = 0`）之前。

## 3. 自动化单元测试验证

项目已内置 [MatchAlgorithmTest.java](file:///d:/2027毕业设计/毕设源代码/backend/src/test/java/com/graduation/resume/MatchAlgorithmTest.java)，验证在混合引擎与离线降级模式下：
1. 高契合度候选人综合得分显著高于低契合度候选人；
2. 命中技能列表与可解释推荐理由非空且符合逻辑。
