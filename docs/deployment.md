# 部署与运行文档（Deployment Guide）

## 1. 环境准备

| 组件 | 推荐版本 | 说明 |
| --- | --- | --- |
| JDK | **OpenJDK 17 / Oracle JDK 17** | 后端基于 Spring Boot 3.2.5，要求 JDK 17+（注意：若本机默认 `JAVA_HOME` 为 JDK 8，请切换或使用 IDEA 内置 JBR 17） |
| Maven | 3.8.1+ | 后端依赖管理与打包 |
| MySQL | 8.0+ | 支持 JSON 字段类型与 `utf8mb4_unicode_ci` |
| Node.js | 18.x / 20.x LTS | 前端 Vue 3 + Vite 构建运行环境 |
| DeepSeek API Key | 可选（强烈建议配置） | 配置后启用完整大模型抽取、语义匹配、防骗研判与多轮问答；未配置时自动降级为本地规则+余弦相似度引擎 |

---

## 2. 数据库初始化

在 MySQL 8.0（或 Navicat）中依次执行：
1. [sql/schema.sql](file:///d:/2027毕业设计/毕设源代码/sql/schema.sql) — 自动创建 `resume_match_system` 数据库及 12 张核心表；
2. [sql/init_data.sql](file:///d:/2027毕业设计/毕设源代码/sql/init_data.sql) — 导入三类角色演示账号、技能标签体系及初始演示数据。

默认演示账号（密码均为 `123456`）：
- 平台管理员：`admin`
- 招聘企业 HR：`hr_guilin`
- 求职者：`seeker_mo`

---

## 3. 启动后端服务（Spring Boot）

### 3.1 配置环境变量（Windows PowerShell 示例）
```powershell
$env:JAVA_HOME = "D:\soft\idea_2023.3.7_all\jbr"   # 若本机未单独安装 JDK 17，可直接复用 IDEA 自带 JBR 17
$env:DB_PASSWORD = "你的MySQL密码"
$env:DEEPSEEK_API_KEY = "sk-你的DeepSeek密钥"      # 不设置则自动使用本地降级引擎
```

### 3.2 编译并启动
```powershell
cd d:\2027毕业设计\毕设源代码\backend
mvn clean spring-boot:run
```
启动成功后访问健康检查接口：`http://localhost:8080/api/health`

---

## 4. 启动前端服务（Vue 3 + Vite）

确保已安装 Node.js 18+：
```powershell
cd d:\2027毕业设计\毕设源代码\frontend
npm install
npm run dev
```
浏览器打开 `http://localhost:5173`，Vite 会自动将 `/api/*` 请求代理至 `http://localhost:8080`。

---

## 5. 生产环境打包建议
- 后端：`mvn clean package -DskipTests` 生成 `target/resume-match-backend-1.0.0.jar`，使用 `java -jar` 启动；
- 前端：`npm run build` 生成 `dist/` 静态目录，由 Nginx 托管并将 `/api/` 反向代理至后端 `8080` 端口。
