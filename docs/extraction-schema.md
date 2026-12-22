# 简历信息抽取字段规范（Extraction Schema Specification）

> 课题：《基于大模型的简历解析与岗位匹配推荐系统的设计与实现》  
> 版本：v1.0  
> 适用范围：Apache PDFBox / Apache POI 文本提取后的 DeepSeek 大模型结构化抽取、人工校对工作台及 MySQL 持久化入库。

---

## 1. 抽取目标与工程原则

1. **严格 JSON 输出**：调用 DeepSeek API 时通过 `response_format: { "type": "json_object" }` 与结构化 System Prompt 约束输出格式，杜绝 Markdown 代码块包裹或自由文本。
2. **禁止幻觉补全**：简历原文未提及的字段必须返回 `null` 或空数组 `[]`，严禁模型自行编造学校、年限或技能。
3. **技能标签归一化**：抽取出的技能词汇需与 `skill_tag` 表中的 `tag_name` 及 `synonyms_json` 对齐（例如 `"SpringBoot"` / `"springboot"` 统一归一化为 `"Spring Boot"`）。
4. **人机协同闭环**：自动抽取完成后默认状态为 `UNVERIFIED`（待校对），支持在前端“原文-结构化字段”左右对照界面进行人工修正并标记为 `VERIFIED`（已校对）。

---

## 2. 标准结构化字段定义

| 一级字段 | 类型 | 必填 | 格式/枚举规范 | 说明 |
| --- | --- | --- | --- | --- |
| `candidateName` | `string` | 是 | 2~32字符 | 候选人姓名 |
| `gender` | `string \| null` | 否 | `男` / `女` / `null` | 性别 |
| `phone` | `string \| null` | 否 | 11位手机号或固话 | 联系电话 |
| `email` | `string \| null` | 否 | 标准 Email 格式 | 电子邮箱 |
| `highestEducation` | `string` | 是 | `大专` / `本科` / `硕士` / `博士` / `其他` | 最高学历（用于规则匹配硬门槛） |
| `school` | `string \| null` | 否 | 院校全称 | 最高学历毕业院校 |
| `major` | `string \| null` | 否 | 专业全称 | 最高学历所学专业 |
| `graduationYear` | `integer \| null` | 否 | 4位年份（如 `2024`） | 毕业年份 |
| `workYears` | `number` | 是 | 非负小数，保留1位（如 `2.5`） | 累计全职工作年限（应届生为 `0.0`） |
| `expectedPosition` | `string \| null` | 否 | 岗位名称 | 求职意向/期望岗位 |
| `expectedCity` | `string \| null` | 否 | 城市名（如 `桂林`、`深圳`） | 期望工作城市 |
| `expectedSalary` | `string \| null` | 否 | 如 `10K-14K` | 期望薪资范围 |
| `skills` | `string[]` | 是 | 归一化技能标签数组 | 专业技能列表（去重） |
| `educationList` | `EducationItem[]` | 是 | 对象数组 | 教育经历列表 |
| `workExperienceList` | `WorkItem[]` | 是 | 对象数组 | 工作/实习经历列表 |
| `projectExperienceList` | `ProjectItem[]` | 是 | 对象数组 | 项目经历列表 |
| `selfEvaluation` | `string \| null` | 否 | <= 500字 | 个人总结与核心亮点 |

### 2.1 子对象结构定义

#### `EducationItem`（教育经历）
```json
{
  "school": "桂林航天工业学院",
  "major": "软件工程",
  "degree": "本科",
  "startDate": "2023-09",
  "endDate": "2027-06"
}
```

#### `WorkItem`（工作/实习经历）
```json
{
  "company": "桂林智航软件科技有限公司",
  "title": "Java后端开发实习生",
  "startDate": "2026-07",
  "endDate": "2026-10",
  "summary": "参与Spring Boot微服务接口开发与MySQL查询优化"
}
```

#### `ProjectItem`（项目经历）
```json
{
  "name": "基于大模型的简历解析与岗位匹配推荐系统",
  "role": "核心开发者",
  "techStack": ["Spring Boot", "MyBatis", "Vue 3", "MySQL", "DeepSeek"],
  "highlights": "使用Apache PDFBox/POI提取文档，设计结构化Prompt完成要素抽取与可解释人岗匹配"
}
```

---

## 3. 字段校验与降级规则

1. **学历归一化映射**：`"本科/学士/全日制本科"` → `"本科"`；`"硕士/研究生"` → `"硕士"`；`"专科/高职"` → `"大专"`。
2. **工作年限推算**：若简历未显式写出工作年限，优先由 `workExperienceList` 的起止时间累计折算；若均为在校实习或无全职经历，置为 `0.0`。
3. **超时/无 Key 降级**：当 DeepSeek API 超时（> 25s）、返回异常或未配置 `DEEPSEEK_API_KEY` 时，自动触发 `FALLBACK_RULE` 本地正则与技能词典抽取器，保证系统演示与核心流程可用，并在 `parse_source` 字段如实记录来源。
