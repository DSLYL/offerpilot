import { Server } from "@modelcontextprotocol/sdk/server/index.js";
import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";
import {
  CallToolRequestSchema,
  ListToolsRequestSchema,
} from "@modelcontextprotocol/sdk/types.js";
import * as tools from "./tools.js";

const TOOL_DEFS = [
  {
    name: "list_applications",
    description:
      "列出所有校招投递岗位。可按状态筛选（SAVED/PREPARING/APPLIED/WRITTEN_TEST/" +
      "FIRST_INTERVIEW/SECOND_INTERVIEW/HR_INTERVIEW/OFFER/REJECTED/WITHDRAWN），" +
      "也可按公司名称、岗位名称、城市搜索。",
    inputSchema: {
      type: "object",
      properties: {
        status: { type: "string", description: "按状态筛选，留空表示全部" },
        query: { type: "string", description: "搜索公司名/岗位名/城市" },
      },
    },
  },
  {
    name: "get_application",
    description: "获取指定岗位完整详情：岗位信息、时间线、关联信号。",
    inputSchema: {
      type: "object",
      properties: {
        application_id: { type: "number", description: "岗位 ID" },
      },
      required: ["application_id"],
    },
  },
  {
    name: "add_application",
    description:
      "新增一个投递岗位到看板。可通过 status 直接指定当前阶段，例如 WRITTEN_TEST/FIRST_INTERVIEW/SECOND_INTERVIEW。",
    inputSchema: {
      type: "object",
      properties: {
        company: { type: "string", description: "公司名称" },
        title: { type: "string", description: "岗位名称" },
        jd_text: { type: "string", description: "岗位 JD 原文" },
        city: { type: "string", description: "城市" },
        job_type: { type: "string", description: "实习/校招" },
        priority: { type: "string", enum: ["HIGH", "MEDIUM", "LOW"], description: "优先级" },
        deadline: { type: "string", description: "截止日期 YYYY-MM-DD" },
        source_url: { type: "string", description: "投递链接" },
        status: {
          type: "string",
          enum: [
            "SAVED",
            "PREPARING",
            "APPLIED",
            "WRITTEN_TEST",
            "FIRST_INTERVIEW",
            "SECOND_INTERVIEW",
            "HR_INTERVIEW",
            "OFFER",
            "REJECTED",
            "WITHDRAWN",
          ],
          description: "初始阶段，默认 SAVED",
        },
      },
      required: ["company", "title", "jd_text"],
    },
  },
  {
    name: "edit_application",
    description:
      "编辑已有岗位信息，也可手动修改当前阶段。传入的字段才会更新；status 变化会写入时间线。",
    inputSchema: {
      type: "object",
      properties: {
        application_id: { type: "number", description: "岗位 ID" },
        company: { type: "string", description: "公司名称" },
        title: { type: "string", description: "岗位名称" },
        jd_text: { type: "string", description: "岗位 JD 原文" },
        city: { type: "string", description: "城市" },
        job_type: { type: "string", description: "实习/校招" },
        priority: { type: "string", enum: ["HIGH", "MEDIUM", "LOW"], description: "优先级" },
        deadline: { type: "string", description: "截止日期 YYYY-MM-DD；空字符串表示清空" },
        source_url: { type: "string", description: "投递链接" },
        status: {
          type: "string",
          enum: [
            "SAVED",
            "PREPARING",
            "APPLIED",
            "WRITTEN_TEST",
            "FIRST_INTERVIEW",
            "SECOND_INTERVIEW",
            "HR_INTERVIEW",
            "OFFER",
            "REJECTED",
            "WITHDRAWN",
          ],
          description: "当前阶段，例如 WRITTEN_TEST/FIRST_INTERVIEW/SECOND_INTERVIEW",
        },
      },
      required: ["application_id"],
    },
  },
  {
    name: "update_status",
    description: "更新投递状态（等价于拖拽看板），自动写入时间线。",
    inputSchema: {
      type: "object",
      properties: {
        application_id: { type: "number", description: "岗位 ID" },
        new_status: {
          type: "string",
          enum: [
            "SAVED",
            "PREPARING",
            "APPLIED",
            "WRITTEN_TEST",
            "FIRST_INTERVIEW",
            "SECOND_INTERVIEW",
            "HR_INTERVIEW",
            "OFFER",
            "REJECTED",
            "WITHDRAWN",
          ],
          description: "新阶段",
        },
      },
      required: ["application_id", "new_status"],
    },
  },
  {
    name: "get_dashboard",
    description: "获取投递看板总览：统计、漏斗、截止日期、今日待办。",
    inputSchema: { type: "object", properties: {} },
  },
  {
    name: "ingest_signal",
    description:
      "导入邮件/短信文本，自动识别公司、轮次、结果（通过/未过/Offer），" +
      "并自动更新看板状态。",
    inputSchema: {
      type: "object",
      properties: {
        content: { type: "string", description: "邮件/短信正文" },
        source_type: { type: "string", description: "EMAIL/SMS/WEBHOOK/MANUAL" },
        subject: { type: "string", description: "标题" },
        sender: { type: "string", description: "发送方" },
        application_id: { type: "number", description: "关联岗位ID" },
      },
      required: ["content"],
    },
  },
  {
    name: "list_signals",
    description: "列出最近的信号：面试通知、笔试结果、Offer 通知等。",
    inputSchema: {
      type: "object",
      properties: {
        limit: { type: "number", description: "返回数量，默认10" },
      },
    },
  },
];

const TOOL_MAP = {
  list_applications: tools.listApplications,
  get_application: tools.getApplication,
  add_application: tools.addApplication,
  edit_application: tools.editApplication,
  update_status: tools.updateStatus,
  get_dashboard: tools.getDashboard,
  ingest_signal: tools.ingestSignal,
  list_signals: tools.listSignals,
};

const server = new Server(
  { name: "offerpilot", version: "1.0.0" },
  { capabilities: { tools: {} } }
);

server.setRequestHandler(ListToolsRequestSchema, async () => ({
  tools: TOOL_DEFS,
}));

server.setRequestHandler(CallToolRequestSchema, async (request) => {
  const { name, arguments: args } = request.params;
  const fn = TOOL_MAP[name];
  if (!fn) throw new Error(`Unknown tool: ${name}`);
  const result = await fn(args || {});
  return {
    content: [{ type: "text", text: JSON.stringify(result, null, 2) }],
  };
});

async function main() {
  const transport = new StdioServerTransport();
  await server.connect(transport);
}

main().catch((err) => {
  console.error("OfferPilot MCP server error:", err);
  process.exit(1);
});
