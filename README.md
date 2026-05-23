# 拓业智询 - Deep Research Industry

> 基于多智能体协作的 AI 深度研究系统，专为银行金融行业对公客户打造的智能行业咨询助手。

## 项目背景

对于大部分银行而言，核心用户是为数十万家中小企业（SME）提供贷款和金融服务。这些企业在面临业务拓展和市场扩张时，普遍面临三大核心痛点：

1. **信息不对称** — 缺乏系统性的行业信息收集能力
2. **数据分析能力低下** — 难以从海量信息中提炼有价值的洞察
3. **决策成本高昂** — 委托第三方咨询费用昂贵、周期长

银行与贷款客户是"一荣俱荣、一损俱损"的生态共同体。**拓业智询** 将银行沉淀的宏观经济数据、行业洞见与前沿的人工智能技术相结合，为客户提供普惠、专业、高效的商业决策支持。

## 核心能力

| 能力 | 说明 |
|------|------|
| 多智能体协作 | 6 个专业 Agent 协同完成从规划到报告的完整研究流程 |
| 假设驱动研究 | 自动提出研究假设，在搜索中验证或反驳 |
| 全网深度搜索 | 不只看摘要，深入阅读原文，递归追踪信源 |
| 数据可视化 | ECharts 图表 + Python 代码生成 PNG 图片 |
| 对抗式审核 | CriticMaster 红队视角严格把关报告质量 |
| 断点续研 | 自动保存检查点，支持从中断处恢复研究 |

## 系统架构

```
┌─────────────────────────────────────────────────────────┐
│                    Frontend (Vue 3)                      │
│              SSE 实时流 / ECharts 图表渲染               │
└────────────────────────┬────────────────────────────────┘
                         │ REST + SSE
┌────────────────────────┴────────────────────────────────┐
│                 Backend (Spring Boot 3)                   │
│                                                          │
│  ┌──────────┐ ┌──────────┐ ┌───────────┐ ┌───────────┐ │
│  │  Auth    │ │ Research │ │ Knowledge │ │  Sandbox  │ │
│  │Controller│ │Controller│ │  (TODO)   │ │ Service   │ │
│  └──────────┘ └──────────┘ └───────────┘ └───────────┘ │
│                                                          │
│  ┌─────────────────────────────────────────────────────┐ │
│  │              Workflow Engine (状态机)                 │ │
│  │  INIT → PLANNING → RESEARCHING → ANALYZING →        │ │
│  │  WRITING → REVIEWING → COMPLETED                    │ │
│  │         ↘ REVISING ↗    ↘ RE_RESEARCHING ↗          │ │
│  └─────────────────────────────────────────────────────┘ │
│                                                          │
│  ┌──────────────┐ ┌──────────┐ ┌──────────┐ ┌────────┐ │
│  │ChiefArchitect│ │DeepScout │ │DataAnalyst│ │CodeWiz │ │
│  │  总架构师    │ │ 深度侦探 │ │ 数据分析  │ │代码极客│ │
│  └──────────────┘ └──────────┘ └──────────┘ └────────┘ │
│  ┌──────────────┐ ┌──────────┐                          │
│  │  LeadWriter  │ │CriticMast│                          │
│  │  首席笔杆    │ │ 审核大师 │                          │
│  └──────────────┘ └──────────┘                          │
└────────────────────────┬────────────────────────────────┘
                         │
          ┌──────────────┼──────────────┐
          │              │              │
    ┌─────┴─────┐ ┌─────┴─────┐ ┌─────┴─────┐
    │   MySQL   │ │   Redis   │ │  Milvus   │
    │  业务数据  │ │ 缓存/检查点│ │  向量检索  │
    └───────────┘ └───────────┘ └───────────┘
```

## 多智能体架构

| Agent 角色 | 类名 | 核心职责 | 使用模型 |
| :--------- | :--- | :------- | :------- |
| 总架构师 | `ChiefArchitect` | 问题分析、大纲规划、生成研究假设 | deepseek-v3.2 |
| 深度侦探 | `DeepScout` | 全网搜索、深度阅读、信源评级、交叉验证 | qwen-plus |
| 数据分析师 | `DataAnalyst` | 数据提取、知识图谱构建、ECharts 图表配置 | deepseek-v3.2 |
| 代码极客 | `CodeWizard` | Python 数据可视化、统计分析、自愈式代码修复 | deepseek-v3.2 |
| 首席笔杆 | `LeadWriter` | 章节撰写、报告整合、审核后修订 | deepseek-v3.2 |
| 审核大师 | `CriticMaster` | 对抗式审核、幻觉检测、质量评分、智能路由 | deepseek-v3.2 |

所有 Agent 继承 `BaseAgent`，共享 LLM 调用（含重试）、JSON 安全解析、SSE 事件推送能力。

### 工作流状态机

```
                        ┌───────────┐
                        │   INIT    │
                        └─────┬─────┘
                              │
                        ┌─────▼─────┐
                        │ PLANNING  │  ← ChiefArchitect 生成大纲+假设
                        └─────┬─────┘
                              │
                        ┌─────▼─────┐
                        │RESEARCHING│  ← DeepScout 搜索+验证假设
                        └─────┬─────┘
                              │
                        ┌─────▼─────┐
                        │ANALYZING  │  ← DataAnalyst + CodeWizard
                        └─────┬─────┘
                              │
                        ┌─────▼─────┐
                        │ WRITING   │  ← LeadWriter 撰写报告
                        └─────┬─────┘
                              │
                        ┌─────▼─────┐
               ┌────────│REVIEWING  │────────┐
               │        └─────┬─────┘        │
               │              │              │
        quality ≥ 7    仅文字修复        需要新数据
               │              │              │
        ┌──────▼──────┐ ┌────▼────┐  ┌──────▼──────┐
        │ COMPLETED   │ │REVISING │  │RE_RESEARCHING│
        └─────────────┘ └────┬────┘  └──────┬──────┘
                             │              │
                             └──────┬───────┘
                                    │
                              回到 REVIEWING
                              (最多 3 轮迭代)
```

### 全局状态 `ResearchState`

所有 Agent 共享一个全局状态对象，主要字段：

| 字段 | 类型 | 说明 |
| :--- | :--- | :--- |
| `query` | String | 用户原始问题 |
| `outline` | List\<Section\> | 动态研究大纲 |
| `hypotheses` | List\<Hypothesis\> | 研究假设（含验证状态） |
| `facts` | List\<Fact\> | 结构化事实库（带可信度评分） |
| `data_points` | List\<DataPoint\> | 数据点集合 |
| `charts` | List\<Chart\> | 可视化图表配置 |
| `knowledge_graph` | Object | 知识图谱（nodes + edges） |
| `draft_sections` | Map | 章节草稿 |
| `final_report` | String | 最终报告（Markdown） |
| `references` | List\<Reference\> | 参考文献 |
| `critic_feedback` | List\<Feedback\> | 审核反馈 |
| `quality_score` | float | 质量评分（0-10） |

## 假设驱动研究

区别于传统"关键词搜索 → 信息堆砌"模式，本项目引入**假设驱动**机制：

1. **ChiefArchitect 生成假设** — 如"假设 AI 市场将保持高增长，需验证增速"
2. **DeepScout 验证假设** — 搜索时寻找支持或反驳的证据，标注支撑程度
3. **动态调整方向** — 假设被验证则深入挖掘，被否定则调整方向

假设状态流转：`unverified` → `supported` / `refuted` / `partially_supported`

## 核心特性

### 深度搜索与信源追踪

- **Bocha Web Search API** — 国内搜索引擎，支持结果摘要
- **Jsoup 网页抓取** — 3 级策略提取正文：`<article>` 标签 → 最高文本密度 `<div>` → body 回退
- **递归搜索（最大深度 2）** — 信源追溯（如"据国家统计局数据"→ 自动搜索原始数据源）+ 线索追踪（发现新线索自动深挖）
- **Redis + 内存双重缓存** — 搜索结果 1 小时 TTL

### 信源可信度评级

| 信源类型 | 可信度评分 |
| :------- | :--------: |
| 官方来源（政府、央企） | 0.9 - 1.0 |
| 学术来源（论文、研究机构） | 0.8 - 0.95 |
| 权威媒体（央媒、财经媒体） | 0.7 - 0.85 |
| 行业报告（券商、咨询） | 0.7 - 0.9 |
| 一般新闻 | 0.5 - 0.7 |
| 自媒体 | 0.2 - 0.5 |

### 数据可视化

- **ECharts 图表** — 由 DataAnalyst 生成 JSON 配置，前端直接渲染
- **Python 绘图** — 由 CodeWizard 执行代码生成 PNG 图片（matplotlib + seaborn）
- **支持图表类型** — 折线图、柱状图、饼图、雷达图、桑基图、知识图谱

### 代码沙箱执行

CodeWizard 是系统中**唯一有权执行 Python 代码的 Agent**。

**安全机制：**
- **白名单模式** — 只允许导入 pandas、numpy、matplotlib、seaborn 等安全模块
- **禁止列表** — 禁止文件操作（`open`）、网络请求、系统调用
- **隔离环境** — 在独立全局作用域中执行
- **自愈能力** — 执行失败时自动调用 LLM 修复代码（最多 3 次重试）
- **Docker 隔离（可选）** — 支持容器化执行，限制内存/CPU/网络

### 对抗式审核

CriticMaster 充当"红队"角色，从不轻信报告内容。

**审核维度：**
- 信息完整性（缺失关键数据）
- 来源可靠性（缺少权威来源）
- 逻辑一致性（前后矛盾）
- 事实准确性（过时数据、幻觉）
- 偏见识别（片面观点）

**智能路由决策：**
- 质量评分 ≥ 7 → **COMPLETED**（通过审核）
- 需要补充数据 → **RE_RESEARCHING**（回到搜索阶段）
- 仅需文字修改 → **REVISING**（进入修订阶段）

### 断点续研

研究过程中自动保存检查点，支持从断点恢复：
- 每个阶段完成后自动保存
- 用户手动取消时保存
- 异常中断时保存
- Redis 缓存 24 小时 + MySQL 持久化存储

## 技术栈

### 后端

| 技术 | 版本 | 用途 |
| :--- | :--- | :--- |
| Java | 21 | 运行时（虚拟线程并发） |
| Spring Boot | 3.3.5 | Web 框架（WebFlux SSE） |
| LangChain4j | 1.0.0-beta3 | LLM 集成（OpenAI 兼容适配器） |
| MyBatis-Plus | 3.5.9 | ORM / 数据访问 |
| MySQL | 8.0+ | 业务数据存储 |
| Redis | - | 缓存 / 检查点 / 搜索结果 |
| Milvus | 2.4.9 | 向量数据库（知识库检索，规划中） |
| Jsoup | 1.18.3 | 网页内容抓取 |
| JJWT | 0.12.6 | JWT 认证 |

### 前端

| 技术 | 版本 | 用途 |
| :--- | :--- | :--- |
| Vue | 3.5 | 前端框架 |
| Vite | 8.0 | 构建工具 |
| TypeScript | 6.0 | 类型系统 |

### AI 模型

| 模型 | 提供方 | 用途 |
| :--- | :--- | :--- |
| doubao-seed-1-8-251228 | 火山引擎 Ark | 默认 LLM 后端 |
| deepseek-v3.2 | - | Architect / Analyst / Writer / Critic |
| qwen-plus | - | DeepScout（搜索分析） |

## 项目结构

```
deep-search-industry/
├── py版项目设计参考.md              # Python 版设计参考文档
└── deep-research-java/              # Java 主项目
    ├── pom.xml                      # Maven 父 POM
    ├── sql/
    │   └── init.sql                 # MySQL 建表脚本
    ├── docker/
    │   └── python-sandbox/          # Python 代码沙箱 Docker 镜像
    ├── deep-research-common/        # 公共模块
    │   └── src/main/java/.../common/
    │       ├── dto/                 # 请求/响应 DTO
    │       ├── enums/               # 枚举（研究阶段、问题类型等）
    │       ├── model/               # 领域模型（ResearchState, Fact, Section...）
    │       └── util/                # 工具类（JSON 解析、指纹去重）
    ├── deep-research-backend/       # 后端主应用
    │   └── src/main/
    │       ├── java/.../backend/
    │       │   ├── agent/           # 6 个 Agent 实现
    │       │   ├── config/          # 配置类（CORS, Jackson, LLM, Redis）
    │       │   ├── controller/      # REST 控制器
    │       │   ├── entity/          # 数据库实体
    │       │   ├── repository/      # MyBatis-Plus Mapper
    │       │   ├── service/         # 业务服务
    │       │   ├── util/            # 工具类（JWT, Prompt 加载）
    │       │   └── workflow/        # 工作流引擎
    │       └── resources/
    │           ├── application.yml  # 应用配置
    │           └── prompts/         # 14 个 LLM Prompt 模板
    └── deep-research-frontend/      # Vue 3 前端
        ├── src/
        └── package.json
```

## API 接口

### 研究接口 `/api/research`

| 方法 | 路径 | 说明 |
| :--- | :--- | :--- |
| POST | `/start` | 发起新的深度研究（返回 SSE 流） |
| POST | `/cancel/{sessionId}` | 取消运行中的研究会话 |
| POST | `/resume/{sessionId}` | 从检查点恢复研究（返回 SSE 流） |
| GET | `/checkpoint/{sessionId}` | 查询检查点状态 |
| GET | `/sessions` | 查询所有研究会话列表 |

### 认证接口 `/api/auth`

| 方法 | 路径 | 说明 |
| :--- | :--- | :--- |
| POST | `/login` | 用户登录（返回 JWT Token） |
| POST | `/register` | 用户注册 |
| GET | `/me` | 获取当前登录用户信息 |

### SSE 事件流

研究过程中通过 Server-Sent Events 实时推送：

| 事件类型 | 说明 |
| :------- | :--- |
| `thought` | Agent 思考过程 |
| `search_progress` | 搜索进度更新 |
| `search_results` | 搜索结果（增量推送） |
| `phase_change` | 阶段切换通知 |
| `review` | 审核结果（评分 + 问题列表） |
| `chart` | 图表配置/图片 |
| `report` | 最终报告 |
| `error` | 错误信息 |

## 快速开始

### 环境要求

- JDK 21+
- Maven 3.8+
- MySQL 8.0+
- Redis 6.0+
- Python 3.11+（用于代码沙箱执行，可选）
- Node.js 18+（前端开发）

### 1. 初始化数据库

```bash
mysql -u root -p < deep-research-java/sql/init.sql
```

### 2. 配置应用

编辑 `deep-research-java/deep-research-backend/src/main/resources/application.yml`：

```yaml
deep-research:
  llm:
    api-key: ${LLM_API_KEY:your-api-key}        # 火山引擎 Ark API Key
    base-url: ${LLM_BASE_URL:https://ark.cn-beijing.volces.com/api/v3}
    model: ${LLM_MODEL_ID:doubao-seed-1-8-251228}
  search:
    bocha:
      api-key: ${BOCHA_API_KEY:your-bocha-key}   # Bocha 搜索 API Key
```

也可以通过环境变量注入：

```bash
export LLM_API_KEY="your-api-key"
export BOCHA_API_KEY="your-bocha-key"
```

### 3. 构建并启动后端

```bash
cd deep-research-java
mvn clean package -DskipTests
java -jar deep-research-backend/target/deep-research-backend-1.0.0-SNAPSHOT.jar
```

后端默认启动在 `http://localhost:8080`。

### 4. 启动前端（可选）

```bash
cd deep-research-java/deep-research-frontend
npm install
npm run dev
```

### 5. Docker 沙箱（可选）

如需 Docker 隔离执行 Python 代码：

```bash
cd deep-research-java/docker/python-sandbox
docker build -t deepresearch/python-sandbox:latest .
```

然后在 `application.yml` 中启用：

```yaml
deep-research:
  sandbox:
    use-docker: true
```

## 数据库设计

系统包含 6 张核心表：

| 表名 | 说明 |
| :--- | :--- |
| `users` | 用户信息 |
| `sessions` | 研究会话（查询、状态、时间） |
| `knowledge_bases` | 知识库 |
| `documents` | 知识库中的文档 |
| `industry_data` | 行业数据（市场规模、增长率等） |
| `research_checkpoints` | 研究检查点（JSON 状态快照） |

## Prompt 模板

系统使用 14 个 Prompt 模板文件，位于 `deep-research-backend/src/main/resources/prompts/`：

| 文件 | 所属 Agent | 用途 |
| :--- | :--- | :--- |
| `architect_planning.txt` | ChiefArchitect | 初始研究规划 |
| `architect_revision.txt` | ChiefArchitect | 大纲动态修订 |
| `scout_search_analysis.txt` | DeepScout | 搜索结果分析 |
| `scout_deep_read.txt` | DeepScout | 长文深度阅读 |
| `scout_supplementary.txt` | DeepScout | 补充搜索分析 |
| `analyst_data_extraction.txt` | DataAnalyst | 结构化数据提取 |
| `analyst_knowledge_graph.txt` | DataAnalyst | 知识图谱构建 |
| `analyst_chart_generation.txt` | DataAnalyst | ECharts 图表配置 |
| `wizard_analysis.txt` | CodeWizard | Python 数据分析代码生成 |
| `wizard_chart.txt` | CodeWizard | Python 图表代码生成 |
| `wizard_code_fix.txt` | CodeWizard | 代码自愈修复 |
| `writer_section.txt` | LeadWriter | 单章节撰写 |
| `writer_synthesis.txt` | LeadWriter | 报告整合 |
| `writer_revision.txt` | LeadWriter | 审核后修订 |
| `critic_review.txt` | CriticMaster | 对抗式审核 |
| `critic_final_check.txt` | CriticMaster | 最终质量把关 |

## 待办与规划

- [ ] Milvus 向量检索集成（本地知识库语义搜索）
- [ ] 知识库管理接口（创建、上传、查询、删除）
- [ ] 数据库探索接口（Text2SQL）
- [ ] 新闻聚合接口
- [ ] 记忆查看接口
- [ ] 前端完整 UI 开发
- [ ] 密码哈希升级（MD5 → bcrypt/argon2）

## 许可证

本项目仅供内部使用。
