# OfferPilot 使用说明

OfferPilot 是一个校招投递追踪工具，用来管理岗位、阶段、截止日期、邮件/短信信号和状态时间线。

## 启动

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

## 核心流程

1. 点击右上角「新增岗位」。
2. 填写公司、岗位、城市、类型、优先级、截止日期、投递链接和 JD。
3. 在「当前阶段」里选择岗位进度，例如「笔试中」「一面」「二面」。
4. 在看板中拖拽岗位卡片，或进入详情后点击「编辑」手动修改阶段。
5. 在右上角信号入口导入邮件/短信正文，系统会根据文本识别通过、拒信、Offer 等状态。

## 状态说明

| 状态码 | 页面显示 |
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

## 隐私说明

项目不包含 AI 分析能力，不需要配置 OpenAI 或其他模型 key。`.env`、`.env.local`、本地数据库、构建产物和依赖目录都已在 `.gitignore` 中忽略。
