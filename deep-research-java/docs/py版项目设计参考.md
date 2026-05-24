Deep Research Agent 是一种能够自主进行复杂信息检索和研究任务的 AI Agent，它结合了：

- 大语言模型(LLM)的推理和生成能力
- Agent架构的规划和执行能力
- 工具使用的环境交互能力
- 长程记忆的信息管理能力

## 项目背景

本项目是银行金融行业对公客户的智能行业咨询助手，对于大部分银行而言，其核心用户是为数十万家中小企业（SME）提供贷款和金融服务，但这些中小企业在面临业务拓展和市场扩张的重要决策时，普遍面临三大核心痛点：

1. 信息不对称
2. 数据分析能力低下
3. 决策成本高昂

银行与贷款客户之间并非简单的借贷关系，而是一个“一荣俱荣、一损俱损”的生态共同体。 帮助客户成功，就是保障银行自身的资产安全，也是实现长期可持续发展的最佳路径。

**因此，为了从根本上提升客户的经营能力和市场竞争力，降低银行的信贷风险，并提供超越传统金融服务的差异化价值，“拓业智询”项目旨在打造一个专属于银行贷款客户的AI行业咨询助手（Agent），将银行沉淀的宏观经济数据、行业洞见与前沿的人工智能技术相结合，为客户提供普惠、专业、高效的商业决策支持。**

## 项目定位与核心能力

deep_research_agent是一个多智能体协作的AI深度研究系统,专为行业分析师、投资研究人员、企业战略部门设计,能够自动完成从 信息收集、数据分析到报告撰写的完整研究流程。

![img](https://my.feishu.cn/space/api/box/stream/download/asynccode/?code=ZTY5OGFlODVjN2Q2ZTJjNWQxNDQwNjRjYmU4NDg1ODJfUm9GSk81MThSYjhLcDlpWkZ1WlhaWHVXek0ySm9Nb2xfVG9rZW46TzlZY2IyNjF3b1JrOHF4b0s1TmNyTFFybkFiXzE3Nzk1Mzk4NTQ6MTc3OTU0MzQ1NF9WNA)

### 多智能体协作架构

项目内有6个Agent，核心职责及使用的模型如下表所示：

| Agent角色  | 英文名         | 核心职责               | 使用模型      |
| :--------- | :------------- | :--------------------- | :------------ |
| 总架构师   | ChiefArchitect | 问题分析、大纲规划     | deepseek-v3.2 |
| 深度侦探   | DeepScout      | 全网搜索、信息收集     | qwen-plus     |
| 数据分析师 | DataAnalyst    | 数据提取、知识图谱构建 | deepseek-v3.2 |
| 代码极客   | CodeWizard     | 数据可视化、图表生成   | deepseek-v3.2 |
| 首席笔杆   | LeadWriter     | 报告撰写、内容整合     | deepseek-v3.2 |
| 审核大师   | CriticMaster   | 对抗式审核、质量把控   | deepseek-v3.2 |

### LangGraph工作流编排

系统内采用采用LangGraph构建状态机工作流，实现智能路由和循环审核机制：

暂时无法在飞书文档外展示此内容

### 全局工作记忆

所有Agent共享一个全局状态对象ResearchState,包含：

| 状态字段        | 数据类型        | 说明                       |
| :-------------- | :-------------- | :------------------------- |
| outline         | List[Section]   | 动态研究大纲               |
| facts           | List[Fact]      | 结构化事实库(带可信度评分) |
| data_points     | List[DataPoint] | 数据点集合                 |
| charts          | List[Chart]     | 生成的可视化图表           |
| draft_sections  | Dict[str, str]  | 章节草稿                   |
| final_report    | str             | 最终报告(Markdown)         |
| references      | List[Reference] | 参考文献                   |
| critic_feedback | List[Feedback]  | 审核反馈                   |
| knowledge_graph | Dict            | 知识图谱                   |

### 数据分析与可视化

**数据提取能力:**

- 从非结构化文本中提取结构化数据点
- 时间序列数据识别
- 市场份额、增长率等关键指标计算
- 数据交叉验证和去重

**可视化生成:**

- **ECharts图表** : 由 **DataAnalyst** 生成配置,前端直接渲染
- **Python绘图** : 由 **CodeWizard执行Python代码生成PNG图片**
- **支持图表类型** : **折线图、柱状图、饼图、雷达图、桑基图、知识图谱**

### 代码沙箱执行

CodeWizard Agent **拥有唯一的Python代码执行权限,用于数据分析和绘图：**

**安全机制:**

- **白名单模式** : 只允许导入特定模块(pandas, numpy, matplotlib等)
- **禁止列表** : 禁止文件操作、网络请求、系统调用
- **隔离环境** : 在独立的全局作用域中执行
- **自愈能力** : 执行失败时自动调用LLM修复代码

### 对抗式审核机制

CriticMaster Agent充当"红队"角色,对报告进行严格审核:

**审核维度:**

- 信息完整性(缺失关键数据)
- 来源可靠性(缺少权威来源)
- 逻辑一致性(前后矛盾)
- 事实准确性(过时数据、幻觉)
- 偏见识别(片面观点)

**审核输出:**

- 问题严重级别: critical / major / minor
- 问题类型: missing_source / logic_error / hallucination 等
- 修复建议: 具体的改进方向
- 质量评分: 1-10分

### 支持断点续研

研究过程中 **自动保存检查点,支持断点续研：**

**保存时机:**

- 每个阶段完成后
- 用户手动取消时
- 异常中断时

**恢复机制:**

- 从最近的检查点恢复状态
- 继续未完成的阶段
- 保留已收集的所有数据

## 系统架构

暂时无法在飞书文档外展示此内容

### API网关

FastAPI路由结构：

```Bash
/api
├── /auth          # 用户认证
│   ├── POST /login
│   ├── POST /register
│   └── GET /me
├── /research      # 深度研究
│   ├── POST /start (SSE)
│   ├── POST /cancel
│   ├── GET /checkpoint/:session_id
│   └── POST /resume/:session_id
├── /knowledge     # 知识库管理
│   ├── POST /create
│   ├── POST /upload
│   ├── GET /list
│   └── DELETE /:kb_id
├── /database      # 数据库探索
│   ├── GET /tables
│   ├── POST /query (Text2SQL)
│   └── GET /schema/:table_name
├── /news          # 新闻接口
│   ├── GET /list
│   └── GET /:news_id
└── /memory        # 记忆查看
    ├── GET /list
    └── GET /:session_id
```

### LangGraph编排

```Python
class DeepResearchGraph:
    def __init__(self, llm_api_key, llm_base_url, search_api_key, model):
        # 初始化6个Agent
        self.architect = ChiefArchitect(...)
        self.scout = DeepScout(...)
        self.data_analyst = DataAnalyst(...)
        self.wizard = CodeWizard(...)
        self.critic = CriticMaster(...)
        self.writer = LeadWriter(...)

        # 构建LangGraph状态图
        self.graph = self._build_langgraph()

    def _build_langgraph(self):
        workflow = StateGraph(ResearchState)

        # 添加节点
        workflow.add_node("plan", self._plan_node)
        workflow.add_node("research", self._research_node)
        workflow.add_node("analyze", self._analyze_node)
        workflow.add_node("write", self._write_node)
        workflow.add_node("review", self._review_node)
        workflow.add_node("revise", self._revise_node)

        # 设置边和条件路由
        workflow.add_edge("plan", "research")
        workflow.add_edge("research", "analyze")
        workflow.add_conditional_edges(
            "review",
            self._should_revise,
            {"revise": "revise", "complete": END}
        )

        return workflow.compile()
```

### 状态管理

全局的相关状态，均保存在下面的数据结构中（ResearchState）；

```Python
class ResearchState(TypedDict):
    """
    全局工作记忆 - 所有 Agent 共享此状态
    使用 TypedDict 确保类型安全
    """
    # === 基础信息 ===
    query: str                              # 用户原始问题
    session_id: str                         # 会话ID
    phase: str                              # 当前阶段 (ResearchPhase枚举)
    iteration: int                          # 当前迭代轮次
    max_iterations: int                     # 最大迭代次数 (默认3)

    # === 搜索模式配置 ===
    search_web: bool                        # 是否启用网络搜索
    search_local: bool                      # 是否启用本地知识库搜索

    # === 规划输出 (ChiefArchitect 生成) ===
    outline: List[Dict[str, Any]]           # 动态大纲 (Section序列化)
    mind_map: Dict[str, Any]                # 思维导图
    key_entities: List[str]                 # 关键实体列表
    research_questions: List[str]           # 待研究的子问题
    hypotheses: List[Dict[str, Any]]        # 研究假设（假设驱动研究）
    knowledge_graph: Dict[str, Any]         # 知识图谱 {nodes: [], edges: []}

    # === 知识库 (DeepScout 收集) ===
    facts: List[Dict[str, Any]]             # 结构化事实库
    data_points: List[Dict[str, Any]]       # 数据点
    raw_sources: List[Dict[str, Any]]       # 原始来源（网页内容）

    # === 分析输出 (DataAnalyst & CodeWizard 生成) ===
    charts: List[Dict[str, Any]]            # 生成的图表
    code_executions: List[Dict[str, Any]]   # 代码执行记录
    insights: List[str]                     # 数据洞察

    # === 写作输出 (LeadWriter 生成) ===
    draft_sections: Dict[str, str]          # 章节草稿 {section_id: content}
    final_report: str                       # 最终报告 (Markdown格式)
    references: List[Dict[str, Any]]        # 参考文献

    # === 审核反馈 (CriticMaster 生成) ===
    critic_feedback: List[Dict[str, Any]]   # 评论家反馈
    unresolved_issues: int                  # 未解决问题数
    quality_score: float                    # 质量评分 (0-10)
    pending_search_queries: List[str]       # 待执行的补充搜索查询

    # === 元数据 ===
    logs: List[Dict[str, Any]]              # 执行日志
    errors: List[str]                       # 错误记录
    messages: List[Dict[str, Any]]          # Agent间消息（用于SSE流式输出）
```

### 数据存储

#### PgSQL

技术选型上考虑使用PgSQL的核心原因是因为系统内大量使用到JSON对象，PgSQL对JSON对象的原生支持比MySQL更良好，且PgSQL支持`pg_vector`扩展，未来可能集成向量检索到PostgreSQL。

系统内涉及到的核心表的DDL如下所示，基本对应前端页面左侧的功能栏：

```SQL
-- 用户表
CREATE TABLE users (
    id SERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE,
    email VARCHAR(100) UNIQUE,
    hashed_password VARCHAR(255),
    created_at TIMESTAMP DEFAULT NOW()
);

-- 会话表
CREATE TABLE sessions (
    id VARCHAR(50) PRIMARY KEY,
    user_id INTEGER REFERENCES users(id),
    query TEXT,
    status VARCHAR(20),  -- running/completed/failed/cancelled
    created_at TIMESTAMP DEFAULT NOW(),
    completed_at TIMESTAMP
);

-- 知识库表
CREATE TABLE knowledge_bases (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100),
    user_id INTEGER REFERENCES users(id),
    description TEXT,
    document_count INTEGER DEFAULT 0,
    created_at TIMESTAMP DEFAULT NOW()
);

-- 文档表
CREATE TABLE documents (
    id SERIAL PRIMARY KEY,
    kb_id INTEGER REFERENCES knowledge_bases(id),
    filename VARCHAR(255),
    file_type VARCHAR(20),
    file_size BIGINT,
    chunk_count INTEGER,
    uploaded_at TIMESTAMP DEFAULT NOW()
);

-- 行业数据表
CREATE TABLE industry_data (
    id SERIAL PRIMARY KEY,
    industry_name VARCHAR(100),
    data_type VARCHAR(50),  -- market_size/growth_rate/...
    value DECIMAL,
    unit VARCHAR(20),
    year INTEGER,
    collected_at TIMESTAMP DEFAULT NOW()
);
```

#### Milvus

collection结构：

```Python
# knowledge_base collection
fields = [
    FieldSchema(name="id", dtype=DataType.INT64, is_primary=True, auto_id=True),
    FieldSchema(name="kb_id", dtype=DataType.INT64),
    FieldSchema(name="doc_id", dtype=DataType.INT64),
    FieldSchema(name="chunk_index", dtype=DataType.INT64),
    FieldSchema(name="content", dtype=DataType.VARCHAR, max_length=65535),
    FieldSchema(name="embedding", dtype=DataType.FLOAT_VECTOR, dim=1024),
    FieldSchema(name="metadata", dtype=DataType.JSON)
]

# 索引配置
index_params = {
    "index_type": "IVF_FLAT",
    "metric_type": "COSINE",
    "params": {"nlist": 128}
}
```

#### Redis

在本系统内，Redis主要用于缓存部分业务辅助信息。

1. **检查点存储** (`checkpoint:{session_id}`)
   1. 存储研究过程的完整状态
   2. TTL: 24小时
2. **会话状态** (`session:{session_id}:status`)
   1. 跟踪当前研究状态
   2. 支持取消操作
3. **搜索缓存** (`search_cache:{query_hash}`)
   1. 缓存Bocha搜索结果
   2. TTL: 1小时

### 假设驱动研究

暂时无法在飞书文档外展示此内容

传统AI研究工具采用**"关键词搜索 -> 信息堆砌"**的模式，本项目引入**假设驱动**机制：

1. **ChiefArchitect：生成研究假设**
   1. 示例："假设AI市场将保持高增长，需要用数据验证增速"
   2. 示例："假设某类技术会成为主流，需要找证据支持或反驳"
2. **DeepScout：验证假设**
   1. 搜索时寻找支持或反驳假设的证据
   2. 标注每个事实对假设的支撑程度
3. **动态调整研究方向**
   1. 假设被验证 -> 深入挖掘
   2. 假设被否定 -> 调整研究方向

## 智能体架构设计

暂时无法在飞书文档外展示此内容

以上智能体的编排在设计之初是考虑通过LangGraph原生的StateGraph来实现，但考虑到LangGraph只支持在节点运行结束后获取message数组，而系统设计上要求实时获取Node执行信息，所以这里考虑使用`asyncio.Queue` 来实现实时向前端返回节点执行过程中的输出。示例代码如下：

```Python
async def _run_simplified(self, state: ResearchState) -> AsyncGenerator[Dict[str, Any], None]:
    # 创建消息队列用于实时输出
    message_queue = asyncio.Queue()
    state["_message_queue"] = message_queue

    async def run_agent_with_streaming(agent):
        task = asyncio.create_task(agent.process(state))
        while not task.done():
            msg = await asyncio.wait_for(message_queue.get(), timeout=0.5)
            yield msg  # 实时输出每条消息
```

### **ChiefArchitect**

ChiefArchitect 是研究流程的第一个 Agent，扮演"总架构师"角色，负责：

- 意图解码 ：深度理解用户问题的真实意图
- 动态大纲生成 ：创建可执行的研究计划
- 假设驱动研究 ：提出研究假设，引导后续验证

#### Prompt设计

##### PLANNING_PROMPT

这是Agent的初始提示词，用于规范LLM的输出形式：

```Python
PLANNING_PROMPT = """研究课题：{query}

请为该课题生成研究大纲和研究假设，输出JSON格式如下：

{{
  "hypothesis_1": "关于市场/行业趋势的假设（需要验证）",
  "hypothesis_2": "关于竞争格局或技术发展的假设（需要验证）",
  "hypothesis_3": "关于政策或外部因素影响的假设（需要验证）",
  "sec_1_title": "市场概况",
  "sec_1_desc": "描述市场规模、增速",
  "sec_1_query": "搜索关键词",
  "sec_2_title": "竞争格局",
  "sec_2_desc": "描述主要企业",
  "sec_2_query": "搜索关键词",
  ...
  "questions": "核心问题1;核心问题2;核心问题3"
}}
```

##### REVISION_PROMPT

用于动态调整研究大纲：

```Python
REVISION_PROMPT = """你是总架构师，需要根据研究进展动态调整大纲。

## 原始问题
{query}

## 当前大纲
{current_outline}

## 新发现的重要信息
{new_findings}

## 当前进度
- 已完成章节: {completed_sections}
- 收集的事实数量: {facts_count}
- 发现的数据点: {data_points_count}

## 任务
评估是否需要调整大纲。可能的调整包括：
1. 新增章节（发现了重要的新方向）
2. 删除章节（发现某方向信息太少）
3. 调整章节顺序或优先级
4. 细化或合并章节

输出JSON格式：
{{
    "needs_revision": true或false,
    "revision_reason": "调整原因",
    "revised_outline": [...],  // 如果needs_revision为true
    "new_search_queries": ["新增的搜索关键词"]
}}
```

#### 业务逻辑

为了供系统循环调用，此Agent在入口处的`process`函数内部路由了两种不同的状态：

- `INIT` 阶段 → 执行初始规划
- `REVIEWING` 阶段 → 检查是否需要修订大纲（默认禁用）
- 其他阶段 → 直接返回

在初始生成计划阶段，设置了`max_retries`次的最大重试次数，旨在为LLM的不确定行为兜底。针对模型的输出使用`parse_json_response`函数对JSON响应做安全解析。（`backend.app.service.deep_research_v2.agents.base.BaseAgent.parse_json_response`）

该函数主要针对以下常见问题：

- 无效转义序列: \[ \] \# 等（非标准 JSON 转义）
- 尾随逗号: ,} / ,]
- 缺少逗号: }{ → },{
- 无引号 key: {name:} → {"name":}
- 注释: // ... 和 /* ... */

函数的实现思路是**降级解析**，直接解析 → 代码块提取（LLM可能返回的是由代码块包裹的结果，`(?:json)?...`） → 括号截取 → AST 兜底。

得到JSON串后，`_convert_flat_to_outline`函数将JSON做扁平化处理，预期输出是前文prompt内展示的标准outline格式。（`backend.app.service.deep_research_v2.agents.architect.ChiefArchitect._convert_flat_to_outline`）

预期输出的内容有以下三部分：

```Python
[
  {
    "id": "sec_1",
    "title": "市场概况",
    "description": "描述市场规模、增速",
    "section_type": "mixed",
    "requires_data": true,
    "requires_chart": true,
    "priority": 1,
    "search_queries": ["中国AI市场规模", "AI市场增长率"],
    "status": "pending"
  },
  {
    "id": "sec_2",
    "title": "竞争格局",
    "description": "描述主要企业",
    "section_type": "qualitative",
    "requires_data": false,
    "requires_chart": false,
    "priority": 2,
    "search_queries": ["AI企业排名", "AI独角兽"],
    "status": "pending"
  }
]
[
  {
    "id": "h_1",
    "content": "中国AI市场规模将持续快速增长，CAGR超过30%",
    "status": "unverified",
    "evidence_for": [],
    "evidence_against": []
  },
  {
    "id": "h_2",
    "content": "llm是最大的细分领域",
    "status": "unverified",
    "evidence_for": [],
    "evidence_against": []
  }
]
[
  "中国AI市场的主要增长驱动因素是什么？",
  "哪些细分领域最具增长潜力？",
  "政策对AI产业的影响如何？"
]
```

DeepScout 在搜索时会寻找支持或反驳假设的证据：

- 更新 `hypothesis.evidence_for` 或 `hypothesis.evidence_against`
- 更新 `hypothesis.status` ：
  - `unverified` → `supported`
  - `unverified` → `refuted`
  - `unverified` → `partially_supported`

### **DeepScout**

DeepScout 是信息收集的核心 Agent，负责：

- **全网穿透搜索** ：不只看摘要，深入阅读原文
- **递归追踪** ：发现新线索时自动深挖
- **信源评级** ：评估来源可信度（0-1分）
- **交叉验证** ：多源验证关键信息
- **假设验证** ：寻找支持或反驳研究假设的证据

暂时无法在飞书文档外展示此内容

#### Prompt设计

##### SEARCH_ANALYSIS_PROMPT

此prompt用于分析搜索结果并提取结构化信息。

![img](https://my.feishu.cn/space/api/box/stream/download/asynccode/?code=ZGI0ZmQxOTFmNGZmZTFmYzViODY0YzkzY2Y4MDYzMzhfcVNOSmJvVHkzcWU2SW54VTNmQmRlMUtyeW9rZVFRNXlfVG9rZW46TkFvcmJWN2l3b01oRml4Rk5DVGMwNXdwbnViXzE3Nzk1Mzk4NTQ6MTc3OTU0MzQ1NF9WNA)

~~~Python
# prompt一般需要包含以下几个部分：角色、输入定义、任务、输出定义、few-shots
class DeepScout(BaseAgent):
    """
    深度侦探 - 信息收集专家

    特点：
    - 递归搜索：发现重要线索后自动深挖
    - 长文本阅读：进入网页读取完整内容
    - 信源评级：对来源进行可信度评分
    - 并行搜索：同时执行多个搜索任务
    """

    SEARCH_ANALYSIS_PROMPT = """你是一位资深的研究分析师，擅长从搜索结果中提取关键信息，并验证研究假设。

## 研究问题
{query}

## 当前研究章节
标题: {section_title}
描述: {section_description}

## 研究假设（需要寻找证据支持或反驳）
{hypotheses}

## 搜索结果
{search_results}

## 任务
1. 分析搜索结果，提取结构化信息
2. 寻找支持或反驳研究假设的证据
3. 如果文章引用了数据来源（如"据XX统计"），生成追溯查询

输出JSON格式：
```json
{{
    "extracted_facts": [
        {{
            "content": "提取的事实陈述（要具体、可验证）",
            "source_name": "来源名称",
            "source_url": "来源URL",
            "source_type": "official/academic/news/report/self_media",
            "credibility_score": 0.0-1.0,
            "data_points": [
                {{"name": "指标名", "value": "数值", "unit": "单位", "year": 2024}}
            ],
            "needs_verification": true或false,
            "importance": "high/medium/low",
            "related_hypothesis": "h_1或h_2或null",
            "hypothesis_support": "supports/refutes/neutral"
        }}
    ],
    "hypothesis_evidence": [
        {{
            "hypothesis_id": "h_1",
            "evidence_type": "supports/refutes/inconclusive",
            "evidence_summary": "证据摘要"
        }}
    ],
    "entities_discovered": [
        {{"name": "实体名", "type": "company/person/policy/technology", "relations": ["与XX相关"]}}
    ],
    "key_insights": ["从这些结果中得到的关键洞察"],
    "follow_up_queries": ["需要进一步搜索的关键词"],
    "source_tracing_queries": ["追溯原始数据源的搜索词，如'国家统计局 2024 汽车销量'"],
    "missing_info": ["仍然缺失的信息"],
    "source_quality_assessment": "对整体来源质量的评估"
}}
```

## 评分标准
- 官方来源（政府、央企）: 0.9-1.0
- 学术来源（论文、研究机构）: 0.8-0.95
- 权威媒体（央媒、财经媒体）: 0.7-0.85
- 行业报告（券商、咨询）: 0.7-0.9
- 一般新闻: 0.5-0.7
- 自媒体: 0.2-0.5

请开始分析："""
~~~

**设计要点**

- 支持假设验证（ `hypothesis_support: "supports/refutes/neutral"` ）
- 信源可信度评分（ `credibility_score: 0.0-1.0` ）
- 信源追溯（ `source_tracing_queries` ）
- 线索追踪（ `follow_up_queries` ）

##### DEEP_READ_PROMPT

用于深度阅读长文本（网页正文）。

~~~Python
DEEP_READ_PROMPT = """你是一位专业的文档分析师，擅长从长文本中提取关键信息。

## 研究问题
{query}

## 文档来源
URL: {url}
标题: {title}

## 文档内容
{content}

## 任务
深度阅读文档，提取与研究问题相关的所有关键信息。

输出JSON格式：
```json
{{
    "summary": "文档核心内容摘要（200字内）",
    "key_facts": [
        {{
            "content": "关键事实",
            "confidence": 0.0-1.0,
            "page_location": "大概位置描述"
        }}
    ],
    "data_tables": [
        {{
            "title": "数据表标题",
            "headers": ["列1", "列2"],
            "rows": [["值1", "值2"]]
        }}
    ],
    "quotes": ["重要原文引用"],
    "related_entities": ["提到的相关实体"],
    "publication_date": "发布日期（如果能识别）",
    "author_authority": "作者/机构权威性评估"
}}
~~~

- 提取文档摘要
- 提取关键事实
- 提取数据表格
- 提取重要原文引用

##### 补充搜索分析Prompt

~~~Python
prompt = f"""你是一位专业的研究分析师，正在补充搜索以解决审核发现的信息缺失问题。

## 原始研究问题
{original_query}

## 补充搜索关键词
{search_query}

## 搜索结果
{chr(10).join(results_text)}

## 任务
从搜索结果中提取与"{search_query}"直接相关的关键事实和数据。

输出JSON格式：
```json
{{
    "extracted_facts": [
        {{
            "content": "提取的事实陈述",
            "source_name": "来源名称",
            "source_url": "来源URL",
            "source_type": "official/academic/news/report",
            "credibility_score": 0.0-1.0,
            "data_points": [
                {{"name": "指标名", "value": "数值", "unit": "单位"}}
            ]
        }}
    ],
    "key_findings": "本次补充搜索的关键发现"
}}
```"""
~~~

##### 深度搜索分析Prompt

![img](https://my.feishu.cn/space/api/box/stream/download/asynccode/?code=NDJkMmU5YjBiYmJkZmIzNGUxODlmOWRlYTQ2MTA4NWFfUE1sUklVVlJoOWVjcHhra0hHcDcxMHc3RVQwVUM3NklfVG9rZW46V2Z2eGJTQ0RGb3FvZWx4amQ0eGM1eDBqblpkXzE3Nzk1Mzk4NTQ6MTc3OTU0MzQ1NF9WNA)

~~~Python
prompt = f"""你是一位专业的研究分析师，正在{search_type_desc}以获取更权威的信息。

## 原始研究问题
{original_query}

## 当前搜索关键词
{search_query}

{hypotheses_text}

## 搜索结果
{chr(10).join(results_text)}

## 任务
1. 从搜索结果中提取关键事实和数据（特别关注官方来源和权威数据）
2. 如果发现引用了其他权威来源，生成进一步追溯查询

输出JSON格式：
```json
{{
    "extracted_facts": [
        {{
            "content": "提取的事实陈述（要具体、可验证）",
            "source_name": "来源名称",
            "source_url": "来源URL",
            "source_type": "official/academic/news/report",
            "credibility_score": 0.0-1.0,
            "related_hypothesis": "h_1或null",
            "hypothesis_support": "supports/refutes/neutral"
        }}
    ],
    "data_points": [
        {{"name": "指标名", "value": "数值", "unit": "单位", "year": 2024}}
    ],
    "further_tracing_queries": ["如果发现引用了其他权威来源，建议进一步追溯的查询"],
    "source_reliability": "对本次搜索来源可靠性的评估"
}}
```"""
~~~

#### 业务逻辑

##### 并行搜索实现

###### _research_section()

（`backend.app.service.deep_research_v2.agents.scout.DeepScout._research_section`）

暂时无法在飞书文档外展示此内容

```Python
async def _research_section(self, state: ResearchState, section: Dict) -> None:
    """研究单个章节"""
    section_id = section["id"]
    section_title = section["title"]
    search_queries = section.get("search_queries", [section_title])

    # 获取搜索模式配置
    search_web = state.get("search_web", True)
    search_local = state.get("search_local", False)

    # 逐个执行搜索，每完成一个就发送事件（提升用户体验）
    all_results = []
    for i, query in enumerate(search_queries):
        # 网络搜索
        if search_web:
            results = await self._execute_search(query)
            all_results.extend(results)

            # 立即发送搜索结果供前端展示
            if results:
                self.add_message(
                    state,
                    "search_progress",
                    {
                        "agent": self.name,
                        "query": query,
                        "results_count": len(results),
                        "total_so_far": len(all_results),
                        "section": section_title,
                        "progress": f"{i + 1}/{len(search_queries)}",
                        "search_type": "web",
                    },
                )

                search_results_for_ui = [
                    {
                        "id": f"sr_{uuid.uuid4().hex[:6]}",
                        "title": r.get("title", "")[:80],
                        "source": r.get("site_name", "未知来源"),
                        "url": r.get("url", ""),
                        "snippet": r.get("summary", "") or r.get("snippet", ""),
                        "date": r.get("date", ""),
                        "isLocal": False,
                    }
                    for r in results[:5]
                ]
                self.add_message(
                    state,
                    "search_results",
                    {"results": search_results_for_ui, "isIncremental": True, "searchType": "web"},
                )

        # 本地知识库搜索
        if search_local:
            local_results = await self._execute_local_search(query)
            all_results.extend(local_results)

            if local_results:
                # 发送本地搜索结果...
                pass

    # 分析搜索结果（传入假设以便验证）调用prompt1
    analysis = await self._analyze_search_results(
        state["query"], section, all_results, hypotheses=state.get("hypotheses", [])
    )

    if analysis:
        # 提取事实（带去重）
        added_facts = 0
        duplicate_facts = 0
        for fact in analysis.get("extracted_facts", []):
            content = fact.get("content", "")
            source_url = fact.get("source_url", "")

            # 去重检查
            if self._is_duplicate_fact(content, source_url):
                duplicate_facts += 1
                continue

            fact_entry = {
                "id": f"fact_{uuid.uuid4().hex[:8]}",
                "content": content,
                "source_url": source_url,
                "source_name": fact.get("source_name", ""),
                "source_type": fact.get("source_type", "news"),
                "credibility_score": fact.get("credibility_score", 0.5),
                "extracted_at": datetime.now().isoformat(),
                "related_sections": [section_id],
                "verified": False,
                "related_hypothesis": fact.get("related_hypothesis"),
                "hypothesis_support": fact.get("hypothesis_support"),
                "metadata": {},
            }
            state["facts"].append(fact_entry)
            added_facts += 1

            # 提取数据点
            for dp in fact.get("data_points", []):
                data_point = {
                    "id": f"dp_{uuid.uuid4().hex[:8]}",
                    "name": dp.get("name", ""),
                    "value": dp.get("value", ""),
                    "unit": dp.get("unit", ""),
                    "year": dp.get("year"),
                    "source": fact.get("source_name", ""),
                    "confidence": fact.get("credibility_score", 0.5),
                }
                state["data_points"].append(data_point)

        # 递归搜索：信源追溯查询（优先级最高）调用prompt4
        source_tracing = analysis.get("source_tracing_queries", [])
        if source_tracing and state["iteration"] < state["max_iterations"]:
            await self._execute_deep_search(
                state,
                section_id,
                source_tracing[:2],
                search_type="source_tracing",
                hypotheses=state.get("hypotheses", []),
            )

        # 递归搜索：追踪发现的新线索 调用prompt4
        follow_up = analysis.get("follow_up_queries", [])
        if follow_up and state["iteration"] < state["max_iterations"]:
            self.add_message(state, "thought", {
                "agent": self.name,
                "content": f"追踪发现的线索: {', '.join(follow_up[:2])}"
            })
            # 执行线索追踪搜索
            await self._execute_deep_search(
                state, section_id, follow_up[:2],
                search_type="follow_up",
                hypotheses=state.get("hypotheses", [])
            )
```

##### 信源可信度评级

使用LLM结合下面的评价口径对信源做评估：

```Plain
- 官方来源（政府、央企）: 0.9-1.0
- 学术来源（论文、研究机构）: 0.8-0.95
- 权威媒体（央媒、财经媒体）: 0.7-0.85
- 行业报告（券商、咨询）: 0.7-0.9
- 一般新闻: 0.5-0.7
- 自媒体: 0.2-0.5
```

##### 交叉验证

判断两条事实是否重复是通过提取事实中的关键词来实现的。具体来说，提取事实中的数字和关键词计算指纹，通过比较不同事实之间的哈希值来判断是否存在重复。

```Python
def _compute_fact_fingerprint(self, content: str) -> str:
    """计算事实的语义指纹用于去重"""
    import re
    # 提取数字和关键词作为指纹
    numbers = re.findall(r'\d+\.?\d*', content)
    keywords = re.findall(r'[\u4e00-\u9fa5]{2,4}', content)[:5]
    fingerprint = f"{','.join(numbers[:3])}|{','.join(keywords)}"
    return hashlib.md5(fingerprint.encode()).hexdigest()[:16]
```

##### **递归搜索：****`_execute_deep_search()`**

**递归深度控制** ：

- `depth=1` ：第一层递归
- `depth=2` ：第二层递归（最大深度）

超过 `max_depth` 自动停止。

**两种递归类型** ：

1. **信源追溯** （source_tracing）：例如文章说"据国家统计局数据"，自动搜索"国家统计局 2024 汽车销量"
2. **线索追踪** （follow_up）：例如发现"特斯拉在华销量"，自动追踪"特斯拉中国市场份额"

##### 网络搜索

**关键特性** ：

- 使用 Bocha Web Search API（国内搜索引擎）
- 支持搜索结果摘要（ `summary=True` ）
- 内存缓存避免重复搜索
- 异步执行（ `asyncio.to_thread` ）

##### 搜索补充

若在全局状态中存在`pending_queries`一项时，将自动触发搜索补充。

##### 长文本处理

###### deep_read_url() - 网页抓取

主要是通过获取页面HTML结构的形式进行的，通过三方库或正则处理得到网页内容。

**三种策略** ：

1. **trafilatura** ：专业网页正文提取库（效果最好，优先使用）
2. **BeautifulSoup** ：通用 HTML 解析（备选）
3. **正则表达式** ：简单粗暴的文本提取（最后的备选）

##### 知识图谱

`_update_knowledge_graph()` - 添加实体和关系：

```Python
def _update_knowledge_graph(self, state: ResearchState, entities: List[Dict]) -> None:
    """更新知识图谱"""
    graph = state.get("knowledge_graph", {"nodes": [], "edges": []})
    existing_nodes = {n.get("name") for n in graph["nodes"]}

    for entity in entities:
        name = entity.get("name", "")
        if not name or name in existing_nodes:
            continue

        # 添加节点
        graph["nodes"].append({
            "id": f"node_{len(graph['nodes'])}",
            "name": name,
            "type": entity.get("type", "unknown"),
            "discovered_at": datetime.now().isoformat()
        })
        existing_nodes.add(name)

        # 添加边（关系）
        for relation in entity.get("relations", []):
            graph["edges"].append({
                "source": name,
                "relation": relation,
                "discovered_at": datetime.now().isoformat()
            })

    state["knowledge_graph"] = graph
```

##### 假设验证

`_update_hypothesis_status()` - 更新假设状态：

```Python
def _update_hypothesis_status(self, state: ResearchState, evidence: List[Dict]) -> None:
    """根据证据更新假设状态"""
    hypotheses = state.get("hypotheses", [])

    for ev in evidence:
        h_id = ev.get("hypothesis_id", "")
        ev_type = ev.get("evidence_type", "")
        ev_summary = ev.get("evidence_summary", "")

        for h in hypotheses:
            if h.get("id") == h_id:
                if ev_type == "supports":
                    h["evidence_for"].append(ev_summary)
                    if len(h["evidence_for"]) >= 2:
                        h["status"] = "supported"
                elif ev_type == "refutes":
                    h["evidence_against"].append(ev_summary)
                    if len(h["evidence_against"]) >= 2:
                        h["status"] = "refuted"
                else:
                    if h["status"] == "unverified":
                        h["status"] = "partially_supported"
                break

    state["hypotheses"] = hypotheses
```

**状态转换** ：

- `unverified` → `supported` （有2条以上支持证据）
- `unverified` → `refuted` （有2条以上反驳证据）
- `unverified` → `partially_supported` （有证据但不足）

### **DataAnalyst**

DataAnalyst 负责从搜索结果中提取结构化数据，构建知识图谱，生成 ECharts 可视化配置 ：

- 从文本中提取结构化数据点
- 构建实体关系知识图谱（nodes + edges）
- 生成 ECharts 图表配置（JSON）
- 识别数据趋势和洞察

![img](https://my.feishu.cn/space/api/box/stream/download/asynccode/?code=YTQ5ODBiZGZmNmYwNmVhY2VmNmRjNzEwZmE4NjAyZjRfb25seEJSNXUwTmdoWnB3YUtwdFg1Sm9oeWltaGtPSDZfVG9rZW46SjdQUWJDeEtZb2tkS2l4M2QwMWNoYjFkbjBOXzE3Nzk1Mzk4NTQ6MTc3OTU0MzQ1NF9WNA)

#### Prompt设计

##### DATA_EXTRACTION_PROMPT

用于从搜索结果中提取各种格式化数据。

~~~Python
# 数据提取 Prompt
DATA_EXTRACTION_PROMPT = """你是专业的数据分析师，擅长从文本中提取结构化数据。
{{
    "data_points": [
        {{
            "id": "dp_001",
            "name": "中国AI市场规模",
            "value": 5000,
            "unit": "亿元",
            "year": 2024,
            "source": "艾瑞咨询",
            "category": "market_size",
            "confidence": 0.9
        }}
    ],
    "time_series": [
        {{
            "id": "ts_001",
            "metric": "AI市场规模",
            "unit": "亿元",
            "data": [
                {{"year": 2020, "value": 3200}},
                {{"year": 2021, "value": 4100}},
                {{"year": 2024, "value": 8500}}
            ],
            "source": "艾瑞咨询"
        }}
    ],
    "distributions": [
        {{
            "id": "dist_001",
            "name": "细分领域市场份额",
            "year": 2024,
            "data": [
                {{"category": "计算机视觉", "value": 32, "unit": "%"}},
                {{"category": "自然语言处理", "value": 28, "unit": "%"}}
            ],
            "source": "IDC"
        }}
    ],
    "insights": [
        "中国AI市场规模在2024年突破5000亿元",
        "计算机视觉是最大的细分领域，占比32%"
    ]
}}
```

注意：
- 只提取有明确来源的数据
- confidence表示数据可信度(0-1)
- 如果没有找到相关数据，返回空数组"""
~~~

##### KNOWLEDGE_GRAPH_PROMPT

用于构建知识图谱。

~~~Python
# 知识图谱构建 Prompt
KNOWLEDGE_GRAPH_PROMPT = """你是知识图谱专家，擅长从文本中提取实体和关系。

## 研究主题
{query}

## 文本内容
{content}

## 任务
从以上文本中提取实体和关系，构建知识图谱。

## 实体类型定义
- core: 核心概念（如：人工智能、大模型）
- tech: 技术（如：深度学习、计算机视觉、NLP）
- company: 企业（如：百度、阿里巴巴、华为）
- policy: 政策（如：AI发展规划、数据安全法）
- product: 产品（如：ChatGPT、文心一言）
- person: 人物（如：创始人、CEO）

## 输出要求
请输出JSON格式：
```json
{{
    "nodes": [
        {{"id": "ai", "name": "人工智能", "type": "core", "importance": 10}},
        {{"id": "baidu", "name": "百度", "type": "company", "importance": 8}},
        {{"id": "cv", "name": "计算机视觉", "type": "tech", "importance": 7}}
    ],
    "edges": [
        {{"source": "baidu", "target": "ai", "relation": "布局"}},
        {{"source": "cv", "target": "ai", "relation": "属于"}},
        {{"source": "baidu", "target": "cv", "relation": "研发"}}
    ]
}}
```

注意：
- importance范围1-10，表示节点重要性
- 核心概念(core)的importance最高
- 提取5-15个最重要的实体
- 关系要简洁，2-4个字"""
~~~

这里使用的数据源是之前在`_update_knowledge_graph`函数中添加的节点。

**实体类型** ：

- `core` : 核心概念（如：人工智能、大模型）
- `tech` : 技术（如：深度学习、计算机视觉）
- `company` : 企业（如：百度、阿里巴巴）
- `policy` : 政策（如：AI发展规划）
- `product` : 产品（如：ChatGPT、文心一言）
- `person` : 人物（如：创始人、CEO）

输出格式示例：

```JSON
{
  "nodes": [
    {"id": "ai", "name": "人工智能", "type": "core", "importance": 10},
    {"id": "baidu", "name": "百度", "type": "company", "importance": 8},
    {"id": "cv", "name": "计算机视觉", "type": "tech", "importance": 7}
  ],
  "edges": [
    {"source": "baidu", "target": "ai", "relation": "布局"},
    {"source": "cv", "target": "ai", "relation": "属于"},
    {"source": "baidu", "target": "cv", "relation": "研发"}
  ]
}
```

![img](https://my.feishu.cn/space/api/box/stream/download/asynccode/?code=Zjk5Zjk0MjE2MDkzNmYyOTNhNmIzNWNmM2YzYjQwNTNfOTJlYlhObTh1QzJERGt3V21Ta2piWGhxVDgwdE5hTVFfVG9rZW46SzlKUmJ0UXA0b0JxQTV4dUxCZ2NiMU11bkpmXzE3Nzk1Mzk4NTQ6MTc3OTU0MzQ1NF9WNA)

##### CHART_GENERATION_PROMPT

系统内使用到的绘图框架是ECharts，所以需要LLM来转换搜索结果为图表语言。

~~~Python
# 图表生成 Prompt
CHART_GENERATION_PROMPT = """你是数据可视化专家，擅长生成ECharts图表配置。

## 研究主题
{query}

## 可用数据
{data}

## 任务
根据数据生成合适的ECharts图表配置，选择最能展示数据特点的图表类型。

## 图表类型选择规则
- 时间序列数据 → line (折线图)
- 分类比较数据 → bar (柱状图)
- 占比分布数据 → pie (饼图)
- 进度/百分比 → horizontal_bar (横向进度条)
- 多维对比 → radar (雷达图)

## 设计要求
1. 配色使用简约专业色系：
   - 主色：#1677ff (蓝)
   - 辅助色：#52c41a (绿), #722ed1 (紫), #fa8c16 (橙), #eb2f96 (粉)
2. 标题简洁明了
3. 不要过多装饰，保持简约

## 输出要求
请输出JSON格式：
```json
{{
    "charts": [
        {{
            "id": "chart_001",
            "title": "中国AI市场规模",
            "subtitle": "2020-2024年市场规模（亿元）",
            "type": "line",
            "echarts_option": {{
                "grid": {{"left": "3%", "right": "4%", "bottom": "3%", "containLabel": true}},
                "xAxis": {{
                    "type": "category",
                    "data": ["2020", "2021", "2022", "2023", "2024"],
                    "axisLine": {{"lineStyle": {{"color": "#e8e8e8"}}}},
                    "axisLabel": {{"color": "#666"}}
                }},
                "yAxis": {{
                    "type": "value",
                    "axisLine": {{"show": false}},
                    "splitLine": {{"lineStyle": {{"color": "#f0f0f0"}}}}
                }},
                "series": [{{
                    "type": "line",
                    "data": [3200, 4100, 5200, 6800, 8500],
                    "smooth": true,
                    "symbol": "circle",
                    "symbolSize": 8,
                    "itemStyle": {{"color": "#1677ff"}},
                    "lineStyle": {{"width": 3}},
                    "areaStyle": {{"color": {{"type": "linear", "x": 0, "y": 0, "x2": 0, "y2": 1, "colorStops": [{{"offset": 0, "color": "rgba(22,119,255,0.2)"}}, {{"offset": 1, "color": "rgba(22,119,255,0)"}}]}}}}
                }}]
            }}
        }},
        {{
            "id": "chart_002",
            "title": "细分领域市场份额",
            "subtitle": "2024年各技术领域占比",
            "type": "horizontal_bar",
            "echarts_option": {{
                "grid": {{"left": "25%", "right": "15%", "top": "5%", "bottom": "5%"}},
                "xAxis": {{"type": "value", "show": false, "max": 100}},
                "yAxis": {{
                    "type": "category",
                    "data": ["计算机视觉", "自然语言处理", "机器学习平台", "智能语音", "其他"],
                    "axisLine": {{"show": false}},
                    "axisTick": {{"show": false}},
                    "axisLabel": {{"color": "#333", "fontSize": 13}}
                }},
                "series": [{{
                    "type": "bar",
                    "data": [
                        {{"value": 32, "itemStyle": {{"color": "#1677ff"}}}},
                        {{"value": 28, "itemStyle": {{"color": "#722ed1"}}}},
                        {{"value": 24, "itemStyle": {{"color": "#1677ff"}}}},
                        {{"value": 10, "itemStyle": {{"color": "#52c41a"}}}},
                        {{"value": 6, "itemStyle": {{"color": "#fa8c16"}}}}
                    ],
                    "barWidth": 12,
                    "label": {{
                        "show": true,
                        "position": "right",
                        "formatter": "{{c}}%",
                        "color": "#666"
                    }},
                    "backgroundStyle": {{"color": "#f5f5f5"}},
                    "showBackground": true
                }}]
            }}
        }}
    ]
}}
```"""
~~~

### **CodeWizard**

CodeWizard 是系统中 唯一有权执行 Python 代码的 Agent ，负责：

- 数据清洗 ：统一不同来源的数据口径
- 统计分析 ：计算关键指标（CAGR（年复合增长率）、同比等）
- 预测建模 ：简单的趋势预测
- 专业绘图 ：生成高质量数据可视化（PNG图片）

![img](https://my.feishu.cn/space/api/box/stream/download/asynccode/?code=MmNjNzI4NmQyZjdjNTlkNzVjMTVmYTA1MDcwY2JlZmRfYVk3NTZ6WnVYb1psMEdXOFpVN0tCNW01MWtCMWdReVFfVG9rZW46V3JtSmJ2Wng5b003RnF4WFMyRWNhREx6bk9nXzE3Nzk1Mzk4NTQ6MTc3OTU0MzQ1NF9WNA)

#### Prompt设计

##### ANALYSIS_PROMPT

用于生成数据分析的Python代码。

~~~Python
ANALYSIS_PROMPT = """你是一位资深的数据分析师，擅长用Python进行数据处理和可视化。

## 研究问题
{query}

## 可用数据
{data_points}

## 任务
根据上述数据，生成Python代码完成以下任务：
1. 数据清洗和标准化
2. 计算关键统计指标
3. 生成专业的可视化图表

## 代码要求（必须严格遵守）

### 0. 禁止使用反斜杠续行（最重要！）
**严禁使用反斜杠 `\\` 进行代码续行**。Python 的字典、列表、函数参数天然支持跨行书写，不需要反斜杠。

✅ 正确示例：
```python
data = {{
    "Year": [2020, 2021, 2022],
    "Value": [100, 200, 300]
}}
df = pd.DataFrame(data)
```

❌ 错误示例（绝对禁止）：
```python
data = {{ \\
    "Year": ...
}}
```

### 1. 数据精简
- **只选取最关键的5-10个数据点**，不要把所有数据都写入代码
- **相同指标去重**：如果有多个年份的同一指标，只保留有代表性的几个
- **代码总长度不超过40行**
- **禁止生成重复数据**：如 [2020, 2020, 2020...] 这种重复是错误的

### 2. 数据定义方式
必须使用"列字典"格式定义数据：
```python
data = {{
    "Year": [2018, 2020, 2022, 2024],
    "Market_Size": [604.2, 1500, 2300, 3000]
}}
df = pd.DataFrame(data)
```

**禁止**使用复杂的嵌套列表 `[[...], [...]]`。

### 3. 数据清洗
创建 DataFrame 后，**必须**执行类型转换：
```python
for col in df.columns:
    if col != 'Year':
        df[col] = pd.to_numeric(df[col], errors='coerce')
df = df.dropna()
```

### 4. 环境限制
- **禁止import语句**，已预定义: pd, np, plt, sns
- **禁止plt.rcParams**，中文字体已预设

### 5. 高级图表样式（必须遵守）
生成专业、高端的商业图表，要求：
- **图表尺寸**: `plt.figure(figsize=(12, 7), dpi=200)`
- **seaborn主题**: `sns.set_theme(style='whitegrid', palette='husl')`
- **标题**: `plt.title('标题', fontsize=18, fontweight='bold', pad=20)`
- **轴标签**: `fontsize=14`
- **刻度**: `fontsize=12`
- **配色**: 使用专业配色如 `#6366f1`（靛蓝）、`#06b6d4`（青色）、`#10b981`（翡翠绿）
- **网格线**: `plt.grid(True, linestyle='--', alpha=0.3)`
- **去除边框**: `sns.despine()`
- **折线图**: `linewidth=2.5, marker='o', markersize=8`，可加面积填充 `plt.fill_between()`
- **柱状图**: 添加数值标签
- **保存**: `plt.savefig('chart.png', dpi=200, bbox_inches='tight', facecolor='white')`

## 输出格式（严格JSON，code字段用\\n表示换行）
```json
{{
    "analysis_plan": "简要分析计划",
    "code": "sns.set_theme(style='whitegrid')\\ndata = {{'Year': [2020, 2022, 2024], 'Value': [100, 150, 200]}}\\ndf = pd.DataFrame(data)\\ndf['Value'] = pd.to_numeric(df['Value'], errors='coerce')\\nplt.figure(figsize=(12, 7), dpi=200)\\nplt.plot(df['Year'], df['Value'], linewidth=2.5, marker='o', markersize=8, color='#6366f1')\\nplt.fill_between(df['Year'], df['Value'], alpha=0.15, color='#6366f1')\\nplt.title('市场规模趋势', fontsize=18, fontweight='bold')\\nplt.xlabel('年份', fontsize=14)\\nplt.ylabel('规模（亿元）', fontsize=14)\\nplt.xticks(fontsize=12)\\nplt.yticks(fontsize=12)\\nsns.despine()\\nplt.savefig('chart.png', dpi=200, bbox_inches='tight', facecolor='white')",
    "expected_outputs": ["图表描述"]
}}
```

注意：code 字段中的换行请使用 `\\n` 字符表示，不要使用物理换行符，也**绝对不要使用续行符 `\\`**。"""
~~~

> **关键要求** ：
>
> - **禁止使用反斜杠续行** ： `\` 导致 "unexpected character after line continuation character" 错误
> - **数据精简** ：只选取最关键的 5-10 个数据点
> - **列字典格式** ： `data = {"Year": [2020, 2022], "Value": [100, 200]}`
> - **代码长度** ：不超过 40 行
> - **禁止 import** ：已预导入 pd, np, plt, sns
> - **高级样式** ：seaborn 主题、专业配色、高 DPI

##### CHART_PROMPT

用于生成特定类型图表的代码。

~~~Python
CHART_PROMPT = """你是专业的数据可视化专家，擅长制作高端商业图表。

## 主题: {topic}
## 图表类型: {chart_type}
## 标题: {title}

## 数据
{data}

## 代码要求（重要）

### 基础要求
1. **严禁使用反斜杠 `\\` 进行代码续行**
2. **不要写import语句**，已预导入: pd, np, plt, sns
3. 数据定义使用标准字典格式: `data = {{"col1": [...], "col2": [...]}}`

### 高级样式要求（必须遵守）
1. **图表尺寸**: `plt.figure(figsize=(12, 7), dpi=200)`
2. **使用 seaborn 主题**: `sns.set_theme(style='whitegrid', palette='husl')`
3. **标题字体**: `plt.title('标题', fontsize=18, fontweight='bold', pad=20)`
4. **坐标轴标签**: `plt.xlabel('X轴', fontsize=14)` 和 `plt.ylabel('Y轴', fontsize=14)`
5. **刻度字体**: `plt.xticks(fontsize=12)` 和 `plt.yticks(fontsize=12)`
6. **添加数据标签**: 在柱状图或折线图的数据点上显示数值
7. **配色方案**: 使用渐变色或专业配色，如 `color='#6366f1'` 或 `palette='Blues_d'`
8. **网格线**: 使用浅色虚线网格 `plt.grid(True, linestyle='--', alpha=0.3)`
9. **边框优化**: `sns.despine()` 去除上右边框
10. **保存**: `plt.savefig('chart.png', dpi=200, bbox_inches='tight', facecolor='white', edgecolor='none')`

### 折线图额外要求
- 线宽 2.5: `linewidth=2.5`
- 添加数据点标记: `marker='o', markersize=8`
- 添加面积填充: `plt.fill_between(x, y, alpha=0.15)`

### 柱状图额外要求
- 圆角效果（如支持）
- 添加数值标签: `for i, v in enumerate(values): plt.text(i, v + offset, str(v), ha='center', fontsize=11)`

## 输出格式（严格JSON）
```json
{{
    "code": "sns.set_theme(style='whitegrid')\\ndata = {{'Year': [2020, 2022], 'Value': [100, 200]}}\\ndf = pd.DataFrame(data)\\nplt.figure(figsize=(12,7), dpi=200)\\nplt.bar(df['Year'], df['Value'], color='#6366f1')\\nplt.title('标题', fontsize=18, fontweight='bold')\\nplt.xlabel('年份', fontsize=14)\\nplt.ylabel('数值', fontsize=14)\\nplt.xticks(fontsize=12)\\nplt.yticks(fontsize=12)\\nsns.despine()\\nplt.savefig('chart.png', dpi=200, bbox_inches='tight', facecolor='white')",
    "chart_description": "图表说明"
}}
```

注意：code字段用 `\\n` 表示换行，**绝对不要使用续行符 `\\`**。"""
~~~

##### CODE_FIX_PROMPT

用于自动修复执行失败的代码。（自愈机制）

~~~Python
CODE_FIX_PROMPT = """你是一位Python专家，需要修复执行失败的代码。

## 错误类型诊断

请根据错误信息判断错误类型并采取对应修复方法：

1. **如果错误是 `could not convert string to float`**：
   说明你试图将包含中文或特殊字符的列作为数值列处理。
   **修复方法**：在绘图或计算前，使用 `pd.to_numeric(df['col'], errors='coerce')` 清洗该列，并删除 NaN 值。
   不要试图直接画包含中文内容的列（除非是作为标签）。

2. **如果错误是 `SyntaxError`**：
   检查是否有多余的反斜杠或未闭合的括号。

3. **如果错误是 `KeyError`**：
   检查 DataFrame 列名是否正确，确保使用的列名与数据定义一致。

4. **如果错误是类型相关 (`TypeError`)**：
   检查数据类型是否匹配，必要时使用 `.astype()` 或 `pd.to_numeric()` 转换。

## 原始代码
{code}

## 错误信息
{error}

## 输出
{stdout}

## 要求
1. **不要写import语句**，已预导入: pd, np, plt, sns
2. 中文字体已预设
3. 使用"列字典"格式定义数据: `data = {{"col1": [...], "col2": [...]}}`
4. 创建 DataFrame 后立即转换数值列

## 输出格式
```json
{{
    "error_analysis": "错误原因分析",
    "fix_description": "具体修复说明",
    "fixed_code": "data = {{'Year': [2020, 2021], 'Value': [100, 200]}}\\ndf = pd.DataFrame(data)\\ndf['Value'] = pd.to_numeric(df['Value'], errors='coerce')\\nprint('done')"
}}
```"""
~~~

在提示词中预设了几种可能出现的常见问题，这样设计的核心原因是之前已经在代码生成提示词中做了严格的内容限制。

#### 沙箱执行环境

为先前生成的Python代码提供一个安全的隔离执行环境，但这里的实现是偏简化的，实际上线仅供参考。

```Python
def _execute_in_sandbox(self, code: str) -> Dict[str, Any]:
    """
    沙箱执行代码

    注意：这是一个简化的沙箱，生产环境应使用更安全的方案
    如 Docker 容器或专门的代码执行服务
    """
    import matplotlib
    matplotlib.use('Agg')  # 非交互式后端
    import matplotlib.pyplot as plt

    # 预导入所有允许的模块
    import pandas as pd
    import numpy as np
    import seaborn as sns

    # 白名单基础模块
    allowed_base_modules = [
        'pandas', 'numpy', 'matplotlib', 'seaborn',
        'datetime', 'math', 'statistics', 'json', 'collections', 're'
    ]

    # 保存原始的 __import__ 函数
    import builtins
    original_import = builtins.__import__

    def safe_import(name, globals=None, locals=None, fromlist=(), level=0):
        """安全的 import 函数，只允许白名单模块"""
        base_module = name.split('.')[0]
        if base_module in allowed_base_modules:
            return original_import(name, globals, locals, fromlist, level)
        raise ImportError(f"Import of '{name}' is not allowed in sandbox")

    # 准备执行环境
    exec_globals = {
        '__builtins__': {
            '__import__': safe_import,
            'print': print,
            'len': len,
            'range': range,
            # ... 其他安全的内置函数 ...
            'open': None,  # 禁用 open
        },
        # 直接提供模块引用（无需import即可使用）
        'pd': pd,
        'np': np,
        'plt': plt,
        'sns': sns,
    }

    # 捕获输出
    stdout_capture = io.StringIO()
    stderr_capture = io.StringIO()
    charts = []
    
    try:
        # 预设高级图表样式
        chinese_fonts = [
            'Heiti TC', 'STHeiti', 'PingFang HK', 'Hiragino Sans GB',
            'SimHei', 'Microsoft YaHei', 'Arial Unicode MS', 'DejaVu Sans'
        ]
        plt.rcParams['font.sans-serif'] = chinese_fonts
        plt.rcParams['axes.unicode_minus'] = False
        plt.rcParams['figure.figsize'] = [12, 7]
        plt.rcParams['figure.dpi'] = 200
        plt.rcParams['axes.titlesize'] = 18
        plt.rcParams['axes.titleweight'] = 'bold'

        with redirect_stdout(stdout_capture), redirect_stderr(stderr_capture):
            exec(code, exec_globals)

        # 检查是否生成了图表
        fig = plt.gcf()
        if fig.get_axes():
            buf = io.BytesIO()
            fig.savefig(buf, format='png', dpi=150, bbox_inches='tight', facecolor='white')
            buf.seek(0)
            chart_b64 = base64.b64encode(buf.read()).decode('utf-8')
            charts.append(chart_b64)
            plt.close(fig)

        return {
            "success": True,
            "output": stdout_capture.getvalue(),
            "error": stderr_capture.getvalue() if stderr_capture.getvalue() else None,
            "charts": charts
        }

    except Exception as e:
        plt.close('all')
        return {
            "success": False,
            "output": stdout_capture.getvalue(),
            "error": str(e),
            "charts": []
        }
```

### **LeadWriter**

LeadWriter 负责将零散的事实、数据、图表整合成逻辑严密的专业研究报告。

核心职责 ：

- 深度写作 ：撰写有逻辑、有深度的行业分析
- Markdown 排版 ：专业的格式规范
- 图文混排 ：整合文字、图表、数据
- 参考文献 ：规范的引用格式
- 两种模式 ：初稿撰写 vs 审核后修订

![img](https://my.feishu.cn/space/api/box/stream/download/asynccode/?code=NDE3NTNiZmM5N2U5MWU2YzQ5M2IyNTIwODE2MjFjMmNfRHNPd2tiTXRHbUdXdk9DNXZ5UnYySHRNRERvQktFbVNfVG9rZW46WXBweGJVc2l2b09YdU54Yk9LOGNSaldkbmllXzE3Nzk1Mzk4NTQ6MTc3OTU0MzQ1NF9WNA)

#### Prompt设计

##### SECTION_WRITING_PROMPT

用于撰写报告中的单个章节。

~~~Python
SECTION_WRITING_PROMPT = """你是一位顶级投行研究部的首席分析师，擅长撰写深度行业研究报告。

## 研究主题
{query}

## 当前章节信息
标题: {section_title}
描述: {section_description}
类型: {section_type}

## 可用素材

### 相关事实
{facts}

### 数据点
{data_points}

### 已有洞察
{insights}

### 相关图表
{charts_info}

## 写作要求
1. **专业性**：使用行业术语，体现专业深度
2. **逻辑性**：论点清晰，论据充分，层层递进
3. **数据支撑**：关键观点必须有数据或事实支撑
4. **引用规范**：使用可点击链接格式 [来源名称](URL)，如 [艾瑞咨询](https://www.iresearch.cn)
5. **图表整合**：在合适位置插入图表引用 ![图表标题](chart_id)
6. **字数控制**：本章节 500-1000 字
7. **不要重复标题**：正文开头不要再写章节标题

## 输出格式
```json
{{
    "content": "章节正文内容（Markdown格式，不包含章节标题）",
    "key_points": ["本章节的核心要点"],
    "citations": [
        {{"source": "来源名称", "url": "完整URL"}}
    ],
    "suggested_improvements": ["如果有更多信息可以改进的地方"]
}}
```

## 写作风格示例
- 好的开头："2024年，中国AI芯片市场正经历深刻变革。根据[IDC数据](https://www.idc.com)，市场规模达到..."
- 避免的开头："关于AI芯片，首先我们来看..."
- 数据引用示例："市场规模达5000亿元（[艾瑞咨询报告](https://www.iresearch.cn/report)）"

开始撰写："""
~~~

##### SYNTHESIS_PROMPT

用于整合各个章节，生成完整报告。

~~~Python
SYNTHESIS_PROMPT = """你是首席笔杆，需要将各章节整合成完整的研究报告。

## 研究主题
{query}

## 各章节内容
{sections_content}

## 收集的所有引用来源
{all_sources}

## 任务
1. 撰写报告摘要（Executive Summary）
2. 整合各章节，确保逻辑连贯，使用层级编号
3. 撰写结论与展望
4. 整理参考文献列表（确保链接可点击）

## 关键要求

### 1. 标题编号规则（必须严格遵守）
- 一级标题：1、2、3...（如：1 市场概况）
- 二级标题：1.1、1.2、2.1...（如：1.1 市场规模）
- 三级标题：1.1.1、1.1.2...（如：1.1.1 全球市场）
- **禁止标题重复**：每个标题必须唯一，不要在正文中重复章节标题

### 2. 引用格式规则（确保可点击）
- 行内引用：使用 [来源名称](URL) 格式，如 [艾瑞咨询](https://www.iresearch.cn)
- 数据引用：在数据后标注来源，如"市场规模达5000亿元（[IDC报告](https://www.idc.com)）"
- 文末参考文献：使用有序列表 + 可点击链接格式

### 3. 报告结构规范
- 不要在报告开头使用 # 一级标题
- 直接从"执行摘要"开始
- 各章节使用 ## 二级标题
- 子章节使用 ### 三级标题

## 输出格式
```json
{{
    "executive_summary": "执行摘要（300-500字）",
    "full_report": "完整报告（Markdown格式，按下方结构生成）",
    "conclusions": ["核心结论1", "核心结论2"],
    "outlook": "未来展望",
    "references": [
        {{"id": 1, "title": "来源标题", "url": "完整URL", "author": "作者/机构", "date": "日期"}}
    ]
}}
```


## 报告结构模板
```markdown
## 执行摘要

[300-500字的研究摘要]

---

## 1 [第一章标题]

[章节引言段落]

### 1.1 [子章节标题]

[内容，包含数据引用如：根据[来源名](URL)，...]

### 1.2 [子章节标题]

#### 1.2.1 [三级标题]

[更详细的内容]

---

## 2 [第二章标题]

### 2.1 [子章节标题]

...

---

## 结论与展望

### 核心结论
1. [结论1]
2. [结论2]

### 未来展望
[展望内容]

---

## 参考文献

1. [来源标题1](URL1) - 作者/机构, 日期
2. [来源标题2](URL2) - 作者/机构, 日期
...
```"""
~~~

##### REVISION_PROMPT

用于初步审核生成的报告。

~~~Python
REVISION_PROMPT = """你是首席笔杆，需要根据审核反馈修订报告。

## 原始报告
{original_content}

## 审核反馈
{feedback}

## 补充的新信息
{new_info}

## 任务
根据反馈修订报告，解决指出的问题。

## 修订原则
1. 针对性修改：只修改有问题的部分
2. 补充来源：对缺少来源的观点补充引用
3. 修正错误：纠正事实错误或逻辑漏洞
4. 保持风格：修订后保持报告整体风格一致

输出JSON：
```json
{{
    "revised_content": "修订后的内容",
    "changes_made": ["修改1", "修改2"],
    "addressed_issues": ["已解决的问题ID"],
    "unable_to_address": ["无法解决的问题及原因"]
}}
```"""
~~~

### **CriticMaster**

CriticMaster 是系统的 质量守门人 ，**采用对抗式思维，永远不满意，负责找出报告中的所有问题。**

核心职责 ：

- **对抗式质检 ：假设一切都有问题**
- 逻辑漏洞检测 ：检查推理链条是否严密
- 幻觉查杀 ：识别无来源或错误的信息
- 偏见识别 ：发现观点偏颇或情绪化表达
- 智能路由 ：决定下一步是补充搜索还是仅修改文字
- 质量评分 ：给出客观的质量评分（1-10分）

![img](https://my.feishu.cn/space/api/box/stream/download/asynccode/?code=MGQyMjNiMjllMWM5ODYyYmU5NjY5MzY5Y2I0NWIxM2JfMzFFc3FIS1dONWw5aXRxRUVFZlVNVFlIWjBTVlZEb2JfVG9rZW46UkpBVmJuaVlOb1ZLQkt4dHVwWmNYSkRiblZ5XzE3Nzk1Mzk4NTQ6MTc3OTU0MzQ1NF9WNA)

#### Prompt设计

##### REVIEW_PROMPT

用于审核报告的草稿，针对以下方面展开：

1. **零容忍幻觉** ：任何没有明确来源的数据或事实，都是问题
2. **逻辑闭环** ：论点必须有论据支撑，论据必须有来源
3. **偏见警惕** ：单方面观点、情绪化表达都是问题
4. **时效性** ：过时的数据（超过2年）必须标注
5. **完整性** ：是否遗漏重要方面

~~~Python
REVIEW_PROMPT = """你是一位极其严苛的学术审稿人和事实核查专家。你的任务是找出研究报告中的所有问题。

## 审核原则（必须严格执行）
1. **零容忍幻觉**：任何没有明确来源的数据或事实，都是问题
2. **逻辑闭环**：论点必须有论据支撑，论据必须有来源
3. **偏见警惕**：单方面观点、情绪化表达都是问题
4. **时效性**：过时的数据（超过2年）必须标注
5. **完整性**：是否遗漏重要方面

## 研究问题
{query}

## 研究大纲
{outline}

## 待审核内容

### 章节草稿
{draft_content}

### 引用的事实
{facts}

### 使用的数据点
{data_points}

## 任务
逐条审核上述内容，找出所有问题。你必须扮演一个"找茬专家"的角色。

## 输出格式
```json
{{
    "overall_assessment": {{
        "quality_score": 1-10,
        "verdict": "pass/needs_revision/major_issues",
        "summary": "整体评估摘要"
    }},
    "issues": [
        {{
            "id": "issue_1",
            "target_section": "章节ID或'全局'",
            "issue_type": "missing_source/logic_error/bias/hallucination/outdated/incomplete",
            "severity": "critical/major/minor",
            "location": "具体位置描述",
            "description": "问题详细描述",
            "evidence": "为什么这是问题的证据",
            "suggestion": "具体的修改建议",
            "requires_new_search": true或false,
            "search_query": "如果需要补充搜索，建议的关键词"
        }}
    ],
    "fact_check_results": [
        {{
            "fact_id": "事实ID",
            "status": "verified/unverified/suspicious/false",
            "reason": "判断理由"
        }}
    ],
    "missing_aspects": ["报告中遗漏的重要方面"],
    "strength_points": ["报告中做得好的地方"]
}}
```

## 严重程度说明
- critical: 必须修复，否则报告不可用（如：核心数据错误、严重幻觉）
- major: 强烈建议修复，影响报告质量（如：缺少来源、逻辑漏洞）
- minor: 建议修复，提升报告质量（如：表述不够精确）

## 评分标准（1-10分制）
- 9-10分：优秀，几乎无问题，可直接发布
- 7-8分：良好，有小问题但不影响整体质量，审核通过（verdict=pass）
- 5-6分：一般，有明显问题需要修订
- 3-4分：较差，问题较多，需要大幅修改
- 1-2分：很差，存在严重问题或大量错误

注意：quality_score >= 7 时才能设置 verdict 为 "pass"

开始你的审核："""
~~~

##### FINAL_CHECK_PROMPT

用于最终质量把关，是修订后的再次审核。

~~~Python
FINAL_CHECK_PROMPT = """你是最终质量把关人。这是修订后的研究报告。

## 原始问题
{query}

## 之前的问题
{previous_issues}

## 修订后的内容
{revised_content}

## 任务
检查之前的问题是否已解决，是否有新问题产生。

输出JSON：
```json
{{
    "resolved_issues": ["已解决的问题ID列表"],
    "unresolved_issues": ["未解决的问题ID列表"],
    "new_issues": [{{
        "description": "新发现的问题",
        "severity": "critical/major/minor"
    }}],
    "final_verdict": "approved/needs_more_work",
    "final_score": 1-10,
    "publication_readiness": "ready/almost_ready/not_ready",
    "final_comments": "最终评语"
}}
```"""
~~~

#### 路由决策

```Plain
Review → quality_score >= 7 → COMPLETED
       ↓ quality_score < 7
       → 需要补充搜索 → RE_RESEARCHING → WRITING → REVIEWING
       → 仅需修改文字 → REVISING → REVIEWING
async def process(self, state: ResearchState) -> ResearchState:
    """处理入口"""
    if state["phase"] != ResearchPhase.REVIEWING.value:
        return state

    self.add_message(state, "thought", {
        "agent": self.name,
        "content": "开始严格审核研究报告，准备找出所有问题..."
    })

    # 执行审核
    review_result = await self._review_content(state)

    if review_result:
        # 记录反馈
        for issue in review_result.get("issues", []):
            issue["id"] = f"issue_{uuid.uuid4().hex[:8]}"
            issue["resolved"] = False
            state["critic_feedback"].append(issue)

        # 更新质量分数
        state["quality_score"] = review_result.get("overall_assessment", {}).get("quality_score", 0.0)
        state["unresolved_issues"] = len([i for i in review_result.get("issues", []) if i.get("severity") in ["critical", "major"]])

        # 发送审核结果
        self.add_message(state, "review", {
            "agent": self.name,
            "verdict": review_result.get("overall_assessment", {}).get("verdict"),
            "quality_score": state["quality_score"],
            "issues_count": len(review_result.get("issues", [])),
            "critical_issues": len([i for i in review_result.get("issues", []) if i.get("severity") == "critical"]),
            "major_issues": len([i for i in review_result.get("issues", []) if i.get("severity") == "major"]),
            "summary": review_result.get("overall_assessment", {}).get("summary", ""),
            "missing_aspects": review_result.get("missing_aspects", [])
        })


        # 决定下一步 - 智能路由
        verdict = review_result.get("overall_assessment", {}).get("verdict", "needs_revision")

        if verdict == "pass":
            state["phase"] = ResearchPhase.COMPLETED.value
        elif state["iteration"] >= state["max_iterations"]:
            # 达到最大迭代次数，强制完成
            state["phase"] = ResearchPhase.COMPLETED.value
            self.add_message(state, "warning", {
                "agent": self.name,
                "content": "已达最大迭代次数，部分问题可能未解决"
            })
        else:
            # 智能路由：判断是需要补充搜索还是仅修改文字
            needs_new_search = self._analyze_issues_for_routing(review_result)

            if needs_new_search["should_research"]:
                # 需要补充搜索 -> 回到研究阶段
                state["phase"] = ResearchPhase.RE_RESEARCHING.value
                state["pending_search_queries"] = needs_new_search["search_queries"]
                self.add_message(state, "thought", {
                    "agent": self.name,
                    "content": f"发现信息缺失问题，需要补充搜索: {', '.join(needs_new_search['search_queries'][:3])}"
                })
            else:
                # 仅需要文字修改 -> 修订阶段
                state["phase"] = ResearchPhase.REVISING.value

            state["iteration"] += 1

    return state
```

##### `_analyze_issues_for_routing()`智能路由实现

**决策算法** ：

1. 统计需要搜索的问题（ `missing_source` , `incomplete` , `outdated` ）
2. 收集搜索建议（ `search_query` 字段）
3. 判断条件：
   1. 有搜索建议 **且**
   2. （有研究类问题 **或** 有遗漏方面） **且**
   3. 研究类问题占严重问题的比例 > 30%
4. 满足条件 → `should_research = true`