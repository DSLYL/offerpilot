# MCP 与 Skills 说明

MCP 是给 Claude Code、Codex 等助手调用 OfferPilot 功能的工具接口。用户可以用自然语言说“新增一个岗位，已经到一面了”，助手再调用 MCP 工具写入系统。

## Claude Code Skill

项目内置 skill 文件：

```text
.claude/skills/offerpilot.md
```

Claude Code 读取该文件后，可以了解什么时候使用 OfferPilot，以及各个 MCP 工具的含义。

## MCP 配置

项目根目录提供：

```text
.mcp.json
```

内容指向 npm 命令：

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

## 工具列表

| 工具 | 含义 |
|---|---|
| `list_applications` | 列出岗位，可按状态或关键词筛选 |
| `get_application` | 查看岗位详情、时间线、关联信号 |
| `add_application` | 新增岗位，可通过 `status` 指定当前阶段 |
| `edit_application` | 编辑岗位，可修改当前阶段 |
| `update_status` | 单独更新岗位状态 |
| `get_dashboard` | 获取看板统计 |
| `ingest_signal` | 导入邮件/短信/Webhook/手动文本并解析状态 |
| `list_signals` | 查看最近状态信号 |

## 状态码

| 状态码 | 含义 |
|---|---|
| `SAVED` | 收藏中 |
| `PREPARING` | 准备中 |
| `APPLIED` | 已投递 |
| `WRITTEN_TEST` | 笔试中 |
| `FIRST_INTERVIEW` | 一面 |
| `SECOND_INTERVIEW` | 二面 |
| `HR_INTERVIEW` | HR 面 |
| `OFFER` | Offer |
| `REJECTED` | 已拒绝 |
| `WITHDRAWN` | 已放弃 |

## 示例

新增一个已经进入一面的岗位：

```json
{
  "tool": "add_application",
  "arguments": {
    "company": "腾讯",
    "title": "Java 后端开发实习生",
    "city": "深圳",
    "job_type": "实习",
    "jd_text": "岗位 JD 原文",
    "priority": "HIGH",
    "deadline": "2026-06-12",
    "status": "FIRST_INTERVIEW"
  }
}
```

把已有岗位改到二面：

```json
{
  "tool": "edit_application",
  "arguments": {
    "application_id": 1,
    "status": "SECOND_INTERVIEW"
  }
}
```

只更新状态：

```json
{
  "tool": "update_status",
  "arguments": {
    "application_id": 1,
    "new_status": "WRITTEN_TEST"
  }
}
```

## 验证 MCP

```bash
cd mcp-server
node test.js
```

预期输出会列出 8 个工具。
