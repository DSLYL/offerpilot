# OfferPilot 校招投递追踪工具

OfferPilot 是一个面向计算机校招生的求职作战工作台，用来管理岗位投递、面试阶段、截止日期、邮件/短信结果信号和状态时间线。

English documentation is available below: [English](#offerpilot-campus-recruiting-application-tracker).

## 功能

- 投递看板：收藏中、准备中、已投递、笔试中、一面、二面、HR 面、Offer、已拒绝、已放弃
- 岗位卡片：公司、岗位、城市、类型、截止日期、优先级
- 状态时间线：拖拽或手动更新状态后自动记录
- 实时结果信号：导入邮件、短信或 Webhook 文本，自动识别拒信、面试推进和 Offer
- IMAP 邮箱轮询：可选开启，未读邮件会被解析成投递状态信号
- MCP 工具：让 Claude Code、Codex 等助手通过自然语言查询和更新投递数据
- Skills 文件：为支持 Skills 的助手提供 OfferPilot 的使用说明和工具语义

## 技术栈

- Backend: Java 21, Spring Boot 3.5.9, Spring Data JPA, H2
- Frontend: React 19, Vite 8, TypeScript, Ant Design, dnd-kit
- MCP: Node.js 18+, Model Context Protocol SDK

OfferPilot 默认使用 H2 文件数据库，数据保存在 `backend/data/offerpilot.mv.db`，不需要 Docker、MySQL 或 Redis。

## 下载

使用 Git 克隆：

```bash
git clone https://github.com/DSLYL/offerpilot.git
cd offerpilot
```

也可以在 GitHub 页面点击 `Code -> Download ZIP` 下载源码压缩包，解压后进入项目目录。

## 环境要求

- Java 21
- Node.js 18 或更高版本
- npm
- Git，可选，用于克隆和更新代码

## 安装与启动

启动后端：

```bash
cd backend
./mvnw spring-boot:run
```

Windows PowerShell 可以使用：

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

启动前端：

```bash
cd frontend
npm install
npm run dev
```

访问地址：

- 前端：http://localhost:5173
- 后端健康检查：http://localhost:8080/actuator/health
- H2 控制台：http://localhost:8080/h2-console

## MCP 使用

OfferPilot 提供 MCP Server，助手可以通过 MCP 工具读取看板、新增投递、更新状态和导入结果信号。

如果 npm 包已发布，可以在项目根目录使用 `.mcp.json`：

```json
{
  "mcpServers": {
    "offerpilot": {
      "command": "npx",
      "args": ["offerpilot-mcp"],
      "description": "OfferPilot 校招投递追踪工具 — 看板、状态更新、信号解析"
    }
  }
}
```

如果直接使用当前源码，可以把 MCP 配置改成本地 Node 入口。请把示例里的路径替换成你电脑上的项目绝对路径：

```json
{
  "mcpServers": {
    "offerpilot": {
      "command": "node",
      "args": ["/absolute/path/to/offerpilot/mcp-server/bin/offerpilot-mcp.js"],
      "description": "OfferPilot 校招投递追踪工具 — 看板、状态更新、信号解析"
    }
  }
}
```

在本地开发 MCP Server：

```bash
cd mcp-server
npm install
node bin/offerpilot-mcp.js
```

常用 MCP Tools：

| Tool | 用途 |
|---|---|
| `list_applications` | 列出投递，可按状态或关键词筛选 |
| `get_application` | 查看岗位详情、时间线和关联信号 |
| `add_application` | 新增投递，可指定当前状态 |
| `edit_application` | 编辑已有投递 |
| `update_status` | 单独更新岗位状态 |
| `get_dashboard` | 获取看板统计 |
| `ingest_signal` | 导入邮件、短信、Webhook 或手动文本并解析状态 |
| `list_signals` | 查看近期状态信号 |

配置完成后，重启 Claude Code、Codex 或其他 MCP Client，然后可以这样提问：

```text
帮我看看现在投递进度。
新增一个腾讯 Java 后端实习岗位，已经进入一面。
导入这封面试通知邮件，帮我更新状态。
```

## Skills 使用

项目内置 Skill 文件：

```text
.claude/skills/offerpilot.md
```

支持 Skills 的助手读取该文件后，会知道什么时候调用 OfferPilot MCP 工具，以及各个状态码的含义。

如果通过 npm 包安装 MCP，`postinstall` 会尝试自动写入：

```text
.mcp.json
.claude/skills/offerpilot.md
```

如果手动安装，只需要确认 `.claude/skills/offerpilot.md` 存在，然后重启助手客户端。

## 实时结果信号

前端可在“实时结果信号”面板手动导入邮件或短信正文。系统会识别：

- “通过初试、进入二面”：自动推进到“二面”
- “很遗憾、未通过、不合适”：自动推进到“已拒绝”
- “Offer、录用、拟录用”：自动推进到“Offer”

可选开启 IMAP 邮箱轮询。推荐在前端“实时结果信号 -> 邮箱配置”里填写网易邮箱账号和客户端授权码。也可以使用环境变量：

```bash
export OFFERPILOT_IMAP_ENABLED=true
export OFFERPILOT_IMAP_HOST=imap.example.com
export OFFERPILOT_IMAP_PORT=993
export OFFERPILOT_IMAP_USERNAME=your_email@example.com
export OFFERPILOT_IMAP_PASSWORD=your_app_password
export OFFERPILOT_IMAP_FIXED_DELAY_MS=60000
```

## HTTP 接口示例

新增岗位：

```http
POST /api/applications
Content-Type: application/json
```

```json
{
  "company": "腾讯",
  "title": "Java 后端开发实习生",
  "city": "深圳",
  "jobType": "实习",
  "sourceUrl": "https://campus.example.com/jobs/1",
  "jdText": "岗位 JD 原文",
  "priority": "HIGH",
  "deadline": "2026-06-12",
  "status": "FIRST_INTERVIEW"
}
```

单独更新状态：

```http
PATCH /api/applications/{id}/status
Content-Type: application/json
```

```json
{
  "status": "WRITTEN_TEST",
  "note": "手动添加笔试进度"
}
```

状态码：

`SAVED` 收藏中 · `PREPARING` 准备中 · `APPLIED` 已投递 · `WRITTEN_TEST` 笔试中 · `FIRST_INTERVIEW` 一面 · `SECOND_INTERVIEW` 二面 · `HR_INTERVIEW` HR 面 · `OFFER` Offer · `REJECTED` 已拒绝 · `WITHDRAWN` 已放弃

## 验证

后端测试：

```bash
cd backend
./mvnw test
```

前端构建：

```bash
cd frontend
npm run build
```

## 更多文档

- [使用说明](docs/USAGE.md)
- [HTTP 接口文档](docs/API.md)
- [MCP 与 Skills 说明](docs/MCP.md)

---

# OfferPilot Campus Recruiting Application Tracker

OfferPilot is a job application workspace for computer science students in campus recruiting. It helps track applications, interview stages, deadlines, recruiting signals, and status timelines.

## Features

- Application board: saved, preparing, applied, written test, first interview, second interview, HR interview, offer, rejected, withdrawn
- Job cards: company, title, city, type, deadline, and priority
- Status timeline: drag or manually update status and keep a timeline record
- Recruiting signal parsing: import email, SMS, or webhook text and detect rejections, interview updates, and offers
- Optional IMAP polling: parse unread emails into application status signals
- MCP tools: let Claude Code, Codex, and other assistants query and update application data
- Skills file: provide tool semantics and usage guidance for assistants that support Skills

## Tech Stack

- Backend: Java 21, Spring Boot 3.5.9, Spring Data JPA, H2
- Frontend: React 19, Vite 8, TypeScript, Ant Design, dnd-kit
- MCP: Node.js 18+, Model Context Protocol SDK

OfferPilot uses an H2 file database by default. Data is stored at `backend/data/offerpilot.mv.db`. Docker, MySQL, and Redis are not required.

## Download

Clone with Git:

```bash
git clone https://github.com/DSLYL/offerpilot.git
cd offerpilot
```

You can also download the source from GitHub with `Code -> Download ZIP`, then unzip it and enter the project directory.

## Requirements

- Java 21
- Node.js 18 or newer
- npm
- Git, optional, for cloning and updating the repository

## Install And Run

Start the backend:

```bash
cd backend
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Start the frontend:

```bash
cd frontend
npm install
npm run dev
```

Open:

- Frontend: http://localhost:5173
- Backend health check: http://localhost:8080/actuator/health
- H2 console: http://localhost:8080/h2-console

## MCP Usage

OfferPilot includes an MCP Server so assistants can read the board, add applications, update statuses, and import recruiting signals.

If the npm package is published, use this `.mcp.json` in the project root:

```json
{
  "mcpServers": {
    "offerpilot": {
      "command": "npx",
      "args": ["offerpilot-mcp"],
      "description": "OfferPilot campus recruiting tracker — board, status updates, signal parsing"
    }
  }
}
```

If you are using this repository directly, point your MCP config to the local Node entry. Replace the example path with the absolute path on your machine:

```json
{
  "mcpServers": {
    "offerpilot": {
      "command": "node",
      "args": ["/absolute/path/to/offerpilot/mcp-server/bin/offerpilot-mcp.js"],
      "description": "OfferPilot campus recruiting tracker — board, status updates, signal parsing"
    }
  }
}
```

Run the MCP Server locally:

```bash
cd mcp-server
npm install
node bin/offerpilot-mcp.js
```

Common MCP tools:

| Tool | Purpose |
|---|---|
| `list_applications` | List applications, optionally filtered by status or keyword |
| `get_application` | Get application details, timeline, and signals |
| `add_application` | Add a new application with an optional current status |
| `edit_application` | Edit an existing application |
| `update_status` | Update one application's status |
| `get_dashboard` | Get dashboard statistics |
| `ingest_signal` | Import email, SMS, webhook, or manual text and parse status changes |
| `list_signals` | List recent recruiting signals |

After configuring MCP, restart Claude Code, Codex, or your MCP client. Example prompts:

```text
Show me my current application progress.
Add a Tencent Java backend internship and mark it as first interview.
Import this interview notification email and update my status.
```

## Skills Usage

The project includes a Skill file:

```text
.claude/skills/offerpilot.md
```

Assistants that support Skills can read it to understand when to use OfferPilot MCP tools and what each status value means.

If you install through the npm package, `postinstall` tries to write:

```text
.mcp.json
.claude/skills/offerpilot.md
```

For manual setup, make sure `.claude/skills/offerpilot.md` exists, then restart your assistant client.

## Recruiting Signals

The frontend provides a "Recruiting Signals" panel where you can paste email or SMS text. OfferPilot detects:

- "passed first interview / moved to second interview": move to second interview
- "unfortunately / failed / not a fit": move to rejected
- "offer / hired / selected": move to offer

Optional IMAP polling can be enabled from the frontend mailbox settings or with environment variables:

```bash
export OFFERPILOT_IMAP_ENABLED=true
export OFFERPILOT_IMAP_HOST=imap.example.com
export OFFERPILOT_IMAP_PORT=993
export OFFERPILOT_IMAP_USERNAME=your_email@example.com
export OFFERPILOT_IMAP_PASSWORD=your_app_password
export OFFERPILOT_IMAP_FIXED_DELAY_MS=60000
```

## API Examples

Create an application:

```http
POST /api/applications
Content-Type: application/json
```

```json
{
  "company": "Tencent",
  "title": "Java Backend Intern",
  "city": "Shenzhen",
  "jobType": "Internship",
  "sourceUrl": "https://campus.example.com/jobs/1",
  "jdText": "Original job description",
  "priority": "HIGH",
  "deadline": "2026-06-12",
  "status": "FIRST_INTERVIEW"
}
```

Update status:

```http
PATCH /api/applications/{id}/status
Content-Type: application/json
```

```json
{
  "status": "WRITTEN_TEST",
  "note": "Manually added written test progress"
}
```

Status values:

`SAVED`, `PREPARING`, `APPLIED`, `WRITTEN_TEST`, `FIRST_INTERVIEW`, `SECOND_INTERVIEW`, `HR_INTERVIEW`, `OFFER`, `REJECTED`, `WITHDRAWN`

## Verification

Backend tests:

```bash
cd backend
./mvnw test
```

Frontend build:

```bash
cd frontend
npm run build
```

## More Documentation

- [Usage Guide](docs/USAGE.md)
- [HTTP API](docs/API.md)
- [MCP And Skills](docs/MCP.md)
