#!/usr/bin/env node
// Postinstall: 自动配置 Claude Code MCP + Skill
import { existsSync, mkdirSync, writeFileSync } from "fs";
import { resolve } from "path";

const cwd = process.env.INIT_CWD || process.cwd();

// ── 1. Write .mcp.json ──
const mcpJson = {
  mcpServers: {
    offerpilot: {
      command: "npx",
      args: ["offerpilot-mcp"],
      description:
        "OfferPilot 校招投递追踪工具 — 看板、状态更新、信号解析",
    },
  },
};
const mcpPath = resolve(cwd, ".mcp.json");
// Only write if not already present
if (!existsSync(mcpPath)) {
  writeFileSync(mcpPath, JSON.stringify(mcpJson, null, 2) + "\n");
  console.log("  ✓ .mcp.json configured");
} else {
  console.log("  ⓘ .mcp.json already exists, skipping");
}

// ── 2. Write skill ──
const skillsDir = resolve(cwd, ".claude", "skills");
mkdirSync(skillsDir, { recursive: true });
const skillPath = resolve(skillsDir, "offerpilot.md");
const skillContent = `# OfferPilot — 校招投递追踪工具

## When to Use
当用户询问投递状态、面试进度、新增投递、导入校招通知或查看看板概览时触发。

## Available MCP Tools

| Tool | 用途 |
|------|------|
| list_applications | 列出投递，按状态/关键词筛选 |
| get_application | 岗位详情（岗位信息/时间线/关联信号） |
| add_application | 新增投递，可传 status 直接放到笔试/一面/二面等阶段 |
| edit_application | 编辑已有投递，也可手动修改当前阶段 |
| update_status | 更新状态 |
| get_dashboard | 看板总览 |
| ingest_signal | 导入邮件/短信，自动解析 |
| list_signals | 近期信号列表 |
## 状态码
SAVED 收藏中 · PREPARING 准备中 · APPLIED 已投递 · WRITTEN_TEST 笔试中
FIRST_INTERVIEW 一面 · SECOND_INTERVIEW 二面 · HR_INTERVIEW HR面
OFFER Offer · REJECTED 已拒绝 · WITHDRAWN 已放弃

当用户说“新增一个岗位，已经一面中/二面中/笔试中”时，调用 add_application 并设置对应 status。
当用户说“把某岗位改到一面/二面/笔试中”时，调用 edit_application 或 update_status。
`;
writeFileSync(skillPath, skillContent);
console.log("  ✓ .claude/skills/offerpilot.md installed");

console.log("✓ OfferPilot MCP ready. Restart Claude Code to use.");
console.log("  Try: \"帮我看看现在投递进度\"");
