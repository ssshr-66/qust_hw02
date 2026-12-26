# 实现方案

> 对应 [prd.md](./prd.md)。目标是用尽量少的模块完成首版四项需求；本文是实现计划，不代表已经开始编码。

## 1. 实现边界

- 用户角色只有 `STUDENT` 和 `ADMIN`。
- 学生可以注册和登录；管理员账号由初始化数据创建，不开放管理员注册。
- 管理员负责录入、审核发布和下架兼职信息。
- 申请沟通通过站内文字消息实现，学生与管理员围绕申请交流。
- 不实现企业端、短信邮件、实时推送、支付或复杂筛选。

## 2. 技术结构

- **前端：** Vue，提供学生页面和管理员页面；用路由守卫限制页面访问。
- **后端：** Spring Boot REST API；由 `ApiController` 和 `AuthController` 直接处理接口、业务判断和 JDBC 访问，不额外拆 Service、Repository 层。
- **数据库：** 本地开发使用文件型 H2，保存账号、兼职、申请、消息和评价，开箱即可运行；部署时可切换到 MySQL。
- **认证：** Spring Security；密码使用 BCrypt 加密，登录后返回访问令牌。管理员账号通过初始化脚本创建。

```text
frontend/  Vue 页面、路由、API 请求
backend/   Spring Boot 应用、两个 Controller、初始化和安全配置
```

## 3. 数据模型

### 3.1 `user`

| 字段 | 说明 |
| --- | --- |
| `id` | 主键 |
| `username` | 登录名，唯一 |
| `password_hash` | BCrypt 密码摘要 |
| `role` | `STUDENT` 或 `ADMIN` |
| `display_name` | 页面展示名称 |
| `created_at` | 创建时间 |

### 3.2 `job`

| 字段 | 说明 |
| --- | --- |
| `id` | 主键 |
| `title` | 兼职名称 |
| `description` | 工作内容及要求 |
| `location` | 工作地点 |
| `work_time` | 工作时间 |
| `pay_description` | 薪酬说明 |
| `status` | `DRAFT`、`PUBLISHED`、`OFFLINE` |
| `created_by` | 管理员用户 ID |
| `created_at`、`updated_at` | 创建和更新时间 |

### 3.3 `application`

| 字段 | 说明 |
| --- | --- |
| `id` | 主键 |
| `job_id` | 兼职 ID |
| `student_id` | 学生用户 ID |
| `status` | `PENDING`、`PROCESSING`、`COMPLETED` |
| `applied_at`、`updated_at` | 申请和更新时间 |

对 `(job_id, student_id)` 建唯一约束，避免同一学生重复申请同一兼职。

### 3.4 `message`

| 字段 | 说明 |
| --- | --- |
| `id` | 主键 |
| `application_id` | 关联申请 ID |
| `sender_id` | 发送人用户 ID |
| `content` | 文字内容 |
| `created_at` | 发送时间 |

消息不支持图片和附件，按发送时间正序展示。

### 3.5 `feedback`

| 字段 | 说明 |
| --- | --- |
| `id` | 主键 |
| `application_id` | 关联申请 ID，唯一 |
| `student_id` | 提交评价的学生 ID |
| `rating` | 1–5 分 |
| `content` | 文字反馈 |
| `created_at` | 提交时间 |

首版每条已完成申请只允许提交一次评价。

## 4. API 划分

所有业务接口使用 `/api` 前缀。管理员接口统一使用 `/api/admin` 前缀；后端必须校验角色和数据归属，不能只依赖前端隐藏按钮。

### 4.1 登录

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | 未登录 | 注册学生账号 |
| `POST` | `/api/auth/login` | 未登录 | 登录并获取访问令牌 |
| `GET` | `/api/auth/me` | 已登录 | 获取当前用户和角色 |

### 4.2 兼职

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| `GET` | `/api/jobs` | 公开或学生 | 获取已发布兼职列表 |
| `GET` | `/api/jobs/{jobId}` | 公开或学生 | 获取兼职详情 |
| `GET` | `/api/admin/jobs` | 管理员 | 获取全部兼职及状态 |
| `POST` | `/api/admin/jobs` | 管理员 | 新建兼职，默认为草稿 |
| `PUT` | `/api/admin/jobs/{jobId}` | 管理员 | 编辑兼职 |
| `PATCH` | `/api/admin/jobs/{jobId}/status` | 管理员 | 审核发布或下架兼职 |

### 4.3 申请与进度

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| `POST` | `/api/jobs/{jobId}/applications` | 学生 | 申请兼职 |
| `GET` | `/api/me/applications` | 学生 | 查看自己的申请及状态 |
| `GET` | `/api/admin/applications` | 管理员 | 查看全部申请 |
| `PATCH` | `/api/admin/applications/{applicationId}/status` | 管理员 | 更新申请状态 |

### 4.4 沟通

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| `GET` | `/api/applications/{applicationId}/messages` | 申请相关学生或管理员 | 查看沟通记录 |
| `POST` | `/api/applications/{applicationId}/messages` | 申请相关学生或管理员 | 发送文字消息 |

### 4.5 评价反馈

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| `POST` | `/api/applications/{applicationId}/feedback` | 对应学生 | 提交评价和反馈 |
| `GET` | `/api/admin/feedback` | 管理员 | 查看评价反馈 |

## 5. 页面与路由

### 学生端

- `/jobs`：已发布兼职列表。
- `/jobs/:id`：兼职详情和申请按钮。
- `/my/applications`：申请列表及状态。
- `/my/applications/:id`：申请详情、站内消息和完成后的评价表单。
- `/login`、`/register`：学生登录和注册。

### 管理端

- `/admin/jobs`：兼职列表、状态和操作入口。
- `/admin/jobs/new`、`/admin/jobs/:id`：新建或编辑兼职，并审核发布/下架。
- `/admin/applications`：申请列表、状态更新和沟通回复。
- `/admin/feedback`：评价反馈列表。

## 6. 核心约束

1. 只有 `PUBLISHED` 兼职可以在学生端查看和申请。
2. 学生只能查看自己的申请和申请消息；管理员可以查看全部申请。
3. 只有管理员可以创建、编辑、发布或下架兼职，以及更新申请状态。
4. 只有对应申请的学生或管理员可以读取、发送该申请的消息。
5. 只有申请状态为 `COMPLETED` 时，学生才可以提交评价；每条申请只能评价一次。
6. 所有输入在后端校验；不存在或无权限的数据返回明确错误，不泄露其他用户资料。

## 7. 开发顺序

1. 初始化前后端项目、数据库连接和管理员初始化数据。
2. 完成学生注册登录、角色鉴权和基础布局。
3. 完成管理员兼职新增、编辑、审核发布和下架；完成学生列表与详情。
4. 完成学生申请、管理员申请列表和状态更新。
5. 完成申请站内消息收发与状态展示。
6. 完成申请结束后的评价提交和管理员查看。
7. 按验收清单走通学生与管理员的完整操作流程。

## 8. 完成验收

- 学生可以注册登录，管理员可以使用初始化账号登录，两个身份的页面和接口权限正确。
- 管理员可以创建兼职并审核发布；学生只能浏览已发布兼职。
- 学生可以申请兼职，管理员可以查看申请并更新状态，学生可以看到状态变化。
- 学生和管理员可以在申请详情中互发文字消息并查看历史记录。
- 管理员将申请设为完成后，学生可以提交一次评分和文字反馈，管理员可以查看。
