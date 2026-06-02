# OfferPilot 校招投递追踪工具

OfferPilot 是一个面向计算机校招生的求职作战工作台，MVP 覆盖投递看板、实时结果信号、状态时间线和截止日期提醒。

## 技术栈

- Backend: Java 21, Spring Boot 3.5.9, Spring Data JPA, MySQL 8, Redis
- Frontend: React 19, Vite 8, TypeScript, Ant Design, dnd-kit

## 快速启动

```bash
docker compose up -d
```

后端：

```bash
cd backend
./mvnw spring-boot:run
```

前端：

```bash
cd frontend
npm install
npm run dev
```

访问：

- 前端：http://localhost:5173
- 后端健康检查：http://localhost:8080/actuator/health

## 实时结果信号

系统支持把邮件、短信或 Webhook 文本解析成投递状态信号：

- 前端可在“实时结果信号”面板手动导入邮件/短信正文，用于验证自动识别。
- 后端接口：`POST /api/status-signals/ingest`。
- 识别到“通过初试、进入二面”会自动把岗位推进到“二面”。
- 识别到“很遗憾、未通过、不合适”会自动推进到“已拒绝”。
- 识别到“Offer、录用、拟录用”会自动推进到“Offer”。

可选开启 IMAP 邮箱轮询：

推荐在前端“实时结果信号 -> 邮箱配置”里填写网易邮箱账号和客户端授权码，系统会默认使用 `imap.163.com:993`，不需要再手动配置 host/port。

也可以继续使用环境变量：

```bash
export OFFERPILOT_IMAP_ENABLED=true
export OFFERPILOT_IMAP_HOST=imap.example.com
export OFFERPILOT_IMAP_PORT=993
export OFFERPILOT_IMAP_USERNAME=your_email@example.com
export OFFERPILOT_IMAP_PASSWORD=your_app_password
export OFFERPILOT_IMAP_FIXED_DELAY_MS=60000
```

## HTTP 接口

状态码：

`SAVED` 收藏中 · `PREPARING` 准备中 · `APPLIED` 已投递 · `WRITTEN_TEST` 笔试中 · `FIRST_INTERVIEW` 一面 · `SECOND_INTERVIEW` 二面 · `HR_INTERVIEW` HR 面 · `OFFER` Offer · `REJECTED` 已拒绝 · `WITHDRAWN` 已放弃

新增岗位时可以直接指定当前阶段：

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

编辑已有岗位，也可以手动改阶段：

```http
PATCH /api/applications/{id}
Content-Type: application/json
```

```json
{
  "status": "SECOND_INTERVIEW"
}
```

单独更新状态也支持：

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

## 已实现能力

- 投递看板：收藏中、准备中、已投递、笔试中、一面、二面、HR 面、Offer、已拒绝、已放弃
- 岗位卡片：公司、岗位、城市、类型、截止日期、优先级
- 新增或编辑岗位时可手动指定当前阶段
- 拖拽更新状态并写入时间线
- 实时结果信号：导入邮件/短信/Webhook 文本，自动识别初试结果、拒信和 Offer，并写入时间线
- Demo 数据：首次启动自动创建示例投递和状态信号

## 文档

- [使用说明](docs/USAGE.md)
- [HTTP 接口文档](docs/API.md)
- [MCP 与 Skills 说明](docs/MCP.md)

## 验证命令

```bash
cd backend
./mvnw test

cd ../frontend
npm run build
```
