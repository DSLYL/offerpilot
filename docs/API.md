# HTTP 接口文档

后端基础地址：

```text
http://localhost:8080/api
```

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

## 岗位

### 列出岗位

```http
GET /api/applications
```

### 查看岗位详情

```http
GET /api/applications/{id}
```

返回岗位信息、时间线和关联信号。

### 新增岗位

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

`status` 可选，默认是 `SAVED`。如果岗位已经在笔试、一面或二面，可直接传 `WRITTEN_TEST`、`FIRST_INTERVIEW`、`SECOND_INTERVIEW`。

### 编辑岗位

```http
PATCH /api/applications/{id}
Content-Type: application/json
```

只需要传要修改的字段：

```json
{
  "status": "SECOND_INTERVIEW",
  "deadline": "2026-06-20"
}
```

如果 `status` 发生变化，系统会写入时间线。

### 更新状态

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

### 删除岗位

```http
POST /api/applications/{id}/delete
```

## 看板统计

```http
GET /api/dashboard/stats
```

返回投递总数、面试数量、Offer 数、漏斗统计和今日待办。

## 状态信号

### 导入信号

```http
POST /api/status-signals/ingest
Content-Type: application/json
```

```json
{
  "sourceType": "EMAIL",
  "subject": "面试结果通知",
  "sender": "campus@example.com",
  "content": "恭喜你通过初试，请准备进入下一轮二面。",
  "applicationId": 1
}
```

### 信号统计

```http
GET /api/status-signals/stats
```

## 邮箱配置

### 查看邮箱配置

```http
GET /api/inbox-config
```

### 保存邮箱配置

```http
PUT /api/inbox-config
Content-Type: application/json
```

```json
{
  "username": "your_email@example.com",
  "appPassword": "your_app_password",
  "enabled": true
}
```

### 测试邮箱配置

```http
POST /api/inbox-config/test
Content-Type: application/json
```

```json
{
  "username": "your_email@example.com",
  "appPassword": "your_app_password"
}
```
