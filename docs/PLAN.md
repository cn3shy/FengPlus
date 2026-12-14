# FengPlus 项目计划

> 记录每日三餐，AI 估算热量与消费，任务获得小蜜蜂，兑换商品。

| 项目 | 内容 |
| --- | --- |
| 文档更新日期 | 2026-12-14 |
| 访问地址 | `https://hot.3shy.cn` |
| 登录服务 | ShyID `https://id.3shy.cn` |

## 目录

1. [项目目标](#1-项目目标)
2. [技术选型](#2-技术选型)
3. [访问地址与部署布局](#3-访问地址与部署布局)
4. [登录接入 ShyID](#4-登录接入-shyid)
5. [管理员身份](#5-管理员身份)
6. [小蜜蜂与任务规则](#6-小蜜蜂与任务规则)
7. [功能清单](#7-功能清单)
8. [项目结构](#8-项目结构)
9. [分层规范](#9-分层规范)
10. [数据表设计](#10-数据表设计)
11. [AI 估算](#11-ai-估算)
12. [接口清单](#12-接口清单)
13. [配置项](#13-配置项)
14. [初始化脚本](#14-初始化脚本)
15. [实施步骤](#15-实施步骤)
16. [ShyID 后台配置步骤](#16-shyid-后台配置步骤)

## 1. 项目目标

| 目标 | 说明 |
| --- | --- |
| 记录三餐 | 用户每天拍照记录早餐、午餐、晚餐、加餐，保存每餐的图片 |
| AI 估算 | 由 DeepSeek 识别餐食图片，估算每餐的热量和金额 |
| 每日汇总 | 显示每餐以及每日的热量合计和消费合计 |
| 任务系统 | 完成任务获得小蜜蜂（积分），任务规则可由管理员自定义 |
| 兑换系统 | 花费小蜜蜂兑换商品 |
| 两个端 | 手机用户端、管理端 |

## 2. 技术选型

| 项目 | 选择 | 说明 |
| --- | --- | --- |
| 后端框架 | Spring Boot 4.1.3 | 与 ShyID 一致 |
| 数据库操作 | MyBatis-Plus 3.5.18.1 | 与 ShyID 一致 |
| JDK | 21 | 本机路径 `D:\Env\jdk\jdk-21.0.1` |
| 数据库 | MySQL 8 | |
| 缓存 | Redis 7 | 存放登录会话和登录过程中的临时数据 |
| 用户端 | Vue 3 + Vite + Vant 4 | 手机端页面 |
| 管理端 | Vue 3 + Vite + Element Plus | 后台管理页面 |
| 前端包管理器 | pnpm | |
| AI | DeepSeek V4.1 Flash | 识别图片并估算热量和金额 |
| 登录服务 | ShyID | 标准登录流程（OIDC） |
| 构建工具 | Maven 3.9.16 | IDEA 内置版本 |

## 3. 访问地址与部署布局

一个域名 `hot.3shy.cn` 同时提供用户端、管理端和后端接口。

| 路径 | 内容 |
| --- | --- |
| `https://hot.3shy.cn/` | 用户端页面 |
| `https://hot.3shy.cn/admin/` | 管理端页面 |
| `https://hot.3shy.cn/api/` | 后端接口 |

两个前端打包后是静态文件，由 nginx 托管。nginx 把 `/api/` 的请求转发给后端。
图片保存在服务器本地磁盘。

## 4. 登录接入 ShyID

登录由 FengPlus 后端对接 ShyID，前端不直接访问 ShyID。

### 登录流程

1. 用户点「登录」，浏览器请求后端 `/api/auth/login`。
2. 后端生成随机校验参数，存入 Redis，然后跳转到 ShyID 的授权页面。
3. 用户在 ShyID 登录。
4. ShyID 回调后端 `/api/auth/callback`，带回授权码。
5. 后端核对校验参数，再用授权码换取令牌。
6. 后端从令牌中取出 ShyID 用户标识，在本地用户表里查找，找不到就自动创建用户。
7. 后端签发自己的会话凭证，通过 Cookie 发给浏览器，然后跳回前端页面。
8. 之后的接口请求都带这个 Cookie。

### 说明

- ShyID 的令牌只保存在 FengPlus 后端，不会发给浏览器。
- 退出登录只清除 FengPlus 自己的会话。ShyID 那边保持登录，下次点登录会直接通过。
- 不调用 ShyID 内部接口。`id.3shy.cn` 屏蔽了内部接口路径，FengPlus 只走标准登录流程。
- 昵称和头像在登录时从 ShyID 取回，存入 FengPlus 的用户表。

## 5. 管理员身份

管理员身份保存在 FengPlus 自己的用户表里，用管理员标志区分。

- 用户表 `fp_user` 有一个字段 `is_admin`：1 表示管理员，0 表示普通用户。
- 第一个管理员通过配置文件里填写的 ShyID 用户名获得管理员身份。
- 之后添加或移除管理员，在管理端的用户管理里修改这个标志。
- 只有管理员可以访问管理端接口，普通用户访问时返回无权限。

## 6. 小蜜蜂与任务规则

小蜜蜂是 FengPlus 的积分。所有获得和消费都记入流水，余额等于流水之和。

### 初始任务

| 任务名称 | 触发条件 | 奖励 | 重复方式 |
| --- | --- | --- | --- |
| 记录一餐 | 记录任意一餐 | +1 | 每天可重复，每餐一次 |
| 三餐齐全 | 当日记录了早餐、午餐和晚餐 | +3 | 每天一次 |
| 连续记录 7 天 | 连续 7 天都有记录 | +10 | 达到条件后可重复 |
| 连续记录 30 天 | 连续 30 天都有记录 | +50 | 达到条件后可重复 |

### 自定义规则

管理员可以在管理端新建、修改、删除、停用任务。

| 设置项 | 说明 |
| --- | --- |
| 任务名称 | 任务在用户端显示的名称 |
| 触发类型 | 记录一餐、三餐齐全、连续记录若干天、餐次组合 |
| 用餐类型 | 仅「记录一餐」类型可选，例如只对早餐生效 |
| 餐次规则 | 仅「餐次组合」类型可用，每个餐次可设为必选、可选或不可选 |
| 目标数值 | 仅「连续记录」类型需要填写，例如 7 天 |
| 奖励数量 | 完成后发放的小蜜蜂数量 |
| 重复方式 | 每天可重复、每天一次、只可完成一次、达到条件后可重复 |
| 是否启用 | 启用或停用 |

### 规则说明

- 每日任务在每天 0 点重置。
- 只有保存记录时才触发任务判断。
- 修改或删除记录后会按当前记录重新核对任务；不再满足条件的任务会收回已发放的小蜜蜂。
- 修改或删除任务不影响已经发放的小蜜蜂。
- 兑换订单被作废时，退还小蜜蜂。

## 7. 功能清单

### 用户端（手机端）

| 模块 | 功能 |
| --- | --- |
| 今日三餐 | 按早餐、午餐、晚餐、加餐展示，显示每餐的热量和金额，以及当日合计 |
| 记录一餐 | 拍照或从相册选图上传，AI 估算热量和金额，可修改后保存 |
| 记录历史 | 按日历查看某一天的记录，可以修改和删除 |
| 统计 | 日、周、月的热量和消费汇总，以及连续记录天数 |
| 任务中心 | 查看任务和完成情况，完成后自动发放小蜜蜂 |
| 兑换商店 | 浏览商品，用小蜜蜂兑换，查看兑换记录 |
| 我的 | 小蜜蜂余额、收支明细入口、数据统计、记录历史、兑换记录、个人信息、退出登录 |

### 管理端

| 模块 | 功能 |
| --- | --- |
| 数据看板 | 用户数、记录数、今日热量和消费汇总 |
| 用户管理 | 查询用户、修改小蜜蜂余额、设置或取消管理员、禁用账号 |
| 任务管理 | 新建、修改、删除、停用任务 |
| 商品管理 | 新建、修改商品，设置兑换所需的小蜜蜂数量和库存，上架或下架 |
| 兑换订单 | 查看订单，标记已发放或作废（作废时退还小蜜蜂） |
| 系统配置 | 查看 AI 调用次数和用量 |

管理员在用户管理里设置，不设单独页面。

## 8. 项目结构

```
FengPlus/
├─ pom.xml                      总配置，聚合下面各模块
├─ init.sql                     建库、建表和初始数据
├─ .env.example                 配置项清单（不含真实值）
├─ fengplus-common/             统一返回格式、异常处理、工具类
├─ fengplus-system/             登录、用户、文件上传
├─ fengplus-meal/               三餐记录、AI 估算、统计
├─ fengplus-task/               任务、小蜜蜂流水与余额
├─ fengplus-shop/               商品、兑换订单
├─ fengplus-boot/               启动模块，配置文件
├─ fengplus-h5/                 用户端前端
├─ fengplus-admin/              管理端前端
└─ docs/                        项目计划和部署说明
```

## 9. 分层规范

各模块按「Controller → Service → Mapper」分层。业务代码不直接调用 Mapper，层与层之间必须经过 Service。

| 层 | 做法 |
| --- | --- |
| Controller | 接收请求和返回结果，不写业务判断 |
| Service | 自己定义接口和实现类，事务和业务判断写在这里 |
| Mapper | 接口继承 MyBatis-Plus 的 `BaseMapper`，单表增删改查用自带方法，统计和关联查询写在 XML 文件里 |

其他约定：

- 层与层之间用 `Map` 和 `List` 传值，不使用实体类。
- 实体类只供 MyBatis-Plus 读写数据使用，不返回给前端，也不在层与层之间传递。
- Controller 的入参和出参使用单独定义的请求类和响应类。
- Service 不继承 MyBatis-Plus 的 `ServiceImpl`。
- 生成的 SQL 语句不包含 `COMMIT`，事务提交由应用层负责。
- 所有文件使用 UTF-8 编码，不带 BOM。

## 10. 数据表设计

所有表以 `fp_` 为前缀，使用 InnoDB，字符集 `utf8mb4`。

| 表 | 内容 |
| --- | --- |
| `fp_user` | 用户：ShyID 用户标识、昵称、头像、管理员标志、状态、连续记录天数 |
| `fp_meal` | 每餐记录：用餐类型、用餐时间、总热量、总金额、备注 |
| `fp_meal_item` | 每餐的菜品明细：名称、分量、热量、价格 |
| `fp_meal_image` | 餐食图片 |
| `fp_task` | 任务定义：触发类型、用餐类型、目标数值、奖励数量、重复方式、状态 |
| `fp_user_task` | 用户任务完成情况 |
| `fp_points_account` | 小蜜蜂余额 |
| `fp_points_log` | 小蜜蜂流水：获得、消费、管理员调整 |
| `fp_goods` | 兑换商品：名称、图片、所需小蜜蜂数量、库存、状态 |
| `fp_exchange_order` | 兑换订单：状态、消耗的小蜜蜂数量 |
| `fp_ai_usage` | AI 调用记录：次数、用量、是否成功 |
| `fp_file` | 上传的文件信息 |

### 主要字段

**fp_user**

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | BIGINT | 主键，自增 |
| `shyid_sub` | VARCHAR(64) | ShyID 用户标识，唯一 |
| `username` | VARCHAR(64) | ShyID 用户名，用于首个管理员匹配 |
| `nickname` | VARCHAR(64) | 昵称 |
| `avatar_url` | VARCHAR(512) | 头像地址 |
| `email` | VARCHAR(128) | 邮箱 |
| `is_admin` | TINYINT | 1 管理员，0 普通用户 |
| `status` | VARCHAR(16) | `ACTIVE` 正常，`DISABLED` 禁用 |
| `streak_days` | INT | 连续记录天数 |
| `last_record_date` | DATE | 最近一次有记录的日期 |
| `created_at` | DATETIME | 创建时间 |
| `updated_at` | DATETIME | 更新时间 |

**fp_meal**

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | BIGINT | 主键 |
| `user_id` | BIGINT | 用户 |
| `meal_date` | DATE | 用餐日期 |
| `meal_type` | VARCHAR(16) | `BREAKFAST`、`LUNCH`、`DINNER`、`SNACK` |
| `meal_time` | DATETIME | 用餐时间 |
| `total_calorie` | INT | 总热量（千卡） |
| `total_cost` | DECIMAL(10,2) | 总金额（元） |
| `remark` | VARCHAR(255) | 备注 |
| `created_at` | DATETIME | 创建时间 |
| `updated_at` | DATETIME | 更新时间 |

**fp_meal_item**

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | BIGINT | 主键 |
| `meal_id` | BIGINT | 所属餐次 |
| `name` | VARCHAR(64) | 菜品名称 |
| `portion` | VARCHAR(64) | 分量描述 |
| `calorie` | INT | 热量（千卡） |
| `price` | DECIMAL(10,2) | 价格（元） |

**fp_task**

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | BIGINT | 主键 |
| `name` | VARCHAR(64) | 任务名称 |
| `trigger_type` | VARCHAR(24) | `RECORD_MEAL`、`THREE_MEALS`、`STREAK_DAYS`、`MEAL_COMBO` |
| `meal_type` | VARCHAR(16) | 限定用餐类型，空表示不限 |
| `meal_rule` | VARCHAR(255) | 餐次组合规则，如 `BREAKFAST=FORBIDDEN,LUNCH=REQUIRED,DINNER=FORBIDDEN,SNACK=OPTIONAL` |
| `target_value` | INT | 目标数值，例如 7 天 |
| `reward` | INT | 奖励小蜜蜂数量 |
| `repeat_type` | VARCHAR(24) | `DAILY_REPEAT`、`DAILY_ONCE`、`ONCE`、`REPEATABLE` |
| `status` | VARCHAR(16) | `ACTIVE`、`DISABLED` |
| `sort_no` | INT | 显示顺序 |
| `created_at` | DATETIME | 创建时间 |
| `updated_at` | DATETIME | 更新时间 |

**fp_points_account**

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `user_id` | BIGINT | 主键，用户 |
| `balance` | INT | 当前余额 |
| `updated_at` | DATETIME | 更新时间 |

**fp_points_log**

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | BIGINT | 主键 |
| `user_id` | BIGINT | 用户 |
| `change_value` | INT | 变动数量，正数为获得，负数为消费 |
| `balance_after` | INT | 变动后的余额 |
| `biz_type` | VARCHAR(24) | `TASK`、`EXCHANGE`、`EXCHANGE_REFUND`、`ADMIN_ADJUST` |
| `biz_id` | BIGINT | 关联的业务编号 |
| `remark` | VARCHAR(128) | 说明 |
| `created_at` | DATETIME | 创建时间 |

**fp_goods**

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | BIGINT | 主键 |
| `name` | VARCHAR(64) | 商品名称 |
| `description` | VARCHAR(512) | 商品说明 |
| `image_url` | VARCHAR(512) | 图片地址 |
| `price` | INT | 所需小蜜蜂数量 |
| `stock` | INT | 库存，-1 表示不限 |
| `status` | VARCHAR(16) | `ON_SHELF`、`OFF_SHELF` |
| `created_at` | DATETIME | 创建时间 |
| `updated_at` | DATETIME | 更新时间 |

**fp_exchange_order**

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | BIGINT | 主键 |
| `order_no` | VARCHAR(32) | 订单编号，唯一 |
| `user_id` | BIGINT | 用户 |
| `goods_id` | BIGINT | 商品 |
| `points_cost` | INT | 消耗的小蜜蜂数量 |
| `status` | VARCHAR(16) | `PENDING`、`DELIVERED`、`CANCELLED` |
| `remark` | VARCHAR(255) | 备注 |
| `created_at` | DATETIME | 创建时间 |
| `updated_at` | DATETIME | 更新时间 |

## 11. AI 估算

- 上传的图片保存在 FengPlus 的服务器上，再把图片发给 DeepSeek。
- 要求 DeepSeek 按固定格式返回：菜品列表（名称、分量、热量）、总热量、估算金额。
- 金额是参考值，用户可以修改后再保存。
- AI 返回的内容格式不对时，提示用户重试，或者手动填写。
- 每次调用都记录用量，在管理端可以查看。
- 图片通过后端接口读取，只有登录用户才能访问自己的图片。

## 12. 接口清单

所有接口以 `/api` 开头，返回统一的 JSON 格式。

| 模块 | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 登录 | GET | `/api/auth/login` | 开始登录，跳转到 ShyID |
| 登录 | GET | `/api/auth/callback` | ShyID 回调地址 |
| 登录 | POST | `/api/auth/logout` | 退出登录 |
| 登录 | GET | `/api/auth/me` | 当前用户信息 |
| 文件 | POST | `/api/files/upload` | 上传图片 |
| 文件 | GET | `/api/files/{id}` | 读取图片（校验登录用户与图片归属） |
| 三餐 | GET | `/api/meals` | 按日期查询当日记录 |
| 三餐 | POST | `/api/meals` | 保存一餐 |
| 三餐 | PUT | `/api/meals/{id}` | 修改一餐 |
| 三餐 | DELETE | `/api/meals/{id}` | 删除一餐 |
| 三餐 | POST | `/api/meals/estimate` | 上传图片后由 AI 估算 |
| 统计 | GET | `/api/stats/daily` | 按日汇总 |
| 统计 | GET | `/api/stats/weekly` | 按周汇总 |
| 统计 | GET | `/api/stats/monthly` | 按月汇总 |
| 任务 | GET | `/api/tasks` | 任务列表和完成情况 |
| 小蜜蜂 | GET | `/api/points/balance` | 小蜜蜂余额 |
| 小蜜蜂 | GET | `/api/points/logs` | 收支明细 |
| 商城 | GET | `/api/goods` | 在售商品 |
| 商城 | POST | `/api/exchanges` | 兑换商品 |
| 商城 | GET | `/api/exchanges` | 我的兑换记录 |
| 管理端 | GET | `/api/admin/dashboard` | 数据看板 |
| 管理端 | GET | `/api/admin/users` | 用户列表 |
| 管理端 | PUT | `/api/admin/users/{id}/status` | 禁用或启用用户 |
| 管理端 | PUT | `/api/admin/users/{id}/admin` | 设置或取消管理员 |
| 管理端 | DELETE | `/api/admin/users/{id}` | 删除用户及其相关数据 |
| 管理端 | POST | `/api/admin/points/adjust` | 调整小蜜蜂余额 |
| 管理端 | GET | `/api/admin/tasks` | 任务列表 |
| 管理端 | POST | `/api/admin/tasks` | 新建任务 |
| 管理端 | PUT | `/api/admin/tasks/{id}` | 修改任务 |
| 管理端 | DELETE | `/api/admin/tasks/{id}` | 删除任务 |
| 管理端 | GET | `/api/admin/goods` | 商品列表 |
| 管理端 | POST | `/api/admin/goods` | 新建商品 |
| 管理端 | PUT | `/api/admin/goods/{id}` | 修改商品 |
| 管理端 | GET | `/api/admin/orders` | 兑换订单列表 |
| 管理端 | PUT | `/api/admin/orders/{id}/deliver` | 标记已发放 |
| 管理端 | PUT | `/api/admin/orders/{id}/cancel` | 作废订单并退还小蜜蜂 |
| 管理端 | PUT | `/api/admin/orders/{id}/status` | 修改订单状态 |
| 管理端 | GET | `/api/admin/ai-usage` | AI 调用统计 |

## 13. 配置项

真实的配置放在本地 `.env` 文件里，这个文件不提交到仓库。仓库里只保留 `.env.example`，内容是占位值。

| 配置项 | 说明 |
| --- | --- |
| `DB_HOST`、`DB_PORT` | 数据库地址和端口 |
| `DB_NAME` | 数据库名，`fengplus` |
| `DB_USER`、`DB_PASSWORD` | 数据库账号和密码 |
| `REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD` | Redis 连接信息 |
| `SHYID_ISSUER` | ShyID 地址，`https://id.3shy.cn` |
| `SHYID_CLIENT_ID`、`SHYID_CLIENT_SECRET` | ShyID 客户端 ID 和密钥 |
| `FP_BASE_URL` | FengPlus 地址，`https://hot.3shy.cn` |
| `FP_FRONTEND_URL` | 可选，登录成功后跳回的用户端地址，默认与 `FP_BASE_URL` 相同 |
| `FP_ADMIN_URL` | 可选，管理端地址（含 `/admin`），默认 `FP_FRONTEND_URL + /admin` |
| `FP_COOKIE_NAME` | 可选，会话 Cookie 名称，默认 `FP_SESSION` |
| `FP_INIT_ADMIN_USERNAME` | 第一个管理员的 ShyID 用户名 |
| `DEEPSEEK_BASE_URL`、`DEEPSEEK_API_KEY`、`DEEPSEEK_MODEL` | DeepSeek 接口地址、密钥和模型名 |
| `FP_UPLOAD_DIR` | 图片保存目录 |
| `FP_SESSION_SECRET` | 会话凭证的签名密钥 |

## 14. 初始化脚本

数据库初始化脚本放在项目根目录的 `init.sql`，用有权限的账号（一般是 root）执行一次。

脚本包含以下内容：

- 创建数据库 `fengplus` 和账号 `fengplus`。
- 创建第 10 节列出的全部表。
- 写入第 6 节的 4 个初始任务。

脚本可以重复执行，已经存在的对象会被跳过。脚本不包含 `COMMIT`。

## 15. 实施步骤

| 步骤 | 内容 | 状态 |
| --- | --- | --- |
| 1 | 搭建后端工程骨架：总配置、各模块、数据库连接、Redis、统一返回格式 | 已完成 |
| 2 | 实现登录对接 ShyID，以及用户自动创建和管理员判断 | 已完成 |
| 3 | 实现图片上传和三餐记录 | 已完成 |
| 4 | 接入 DeepSeek，实现热量和金额估算 | 已完成 |
| 5 | 实现任务系统和小蜜蜂流水 | 已完成 |
| 6 | 实现商品和兑换订单 | 已完成 |
| 7 | 实现用户端页面 | 已完成 |
| 8 | 实现管理端页面 | 已完成 |
| 9 | 编写初始化脚本、部署文档和 ShyID 后台配置步骤 | 已完成 |

每一步完成后更新本表的状态。

## 16. ShyID 后台配置步骤

这一步由管理员在 ShyID 管理后台操作。

1. 登录 `https://id.3shy.cn`，进入管理后台。
2. 新建应用，名称填「FengPlus」，类型选自有应用。
3. 在这个应用下新建一个客户端，类型选网页。
4. 回调地址填 `https://hot.3shy.cn/api/auth/callback`。
5. 权限范围勾选 `openid`、`profile`、`email`。
6. 保存后得到客户端 ID 和密钥，填入本地 `.env` 文件的 `SHYID_CLIENT_ID` 和 `SHYID_CLIENT_SECRET`。

本地开发时，回调地址使用 `http://localhost:8092/api/auth/callback`，需要同时添加到回调地址列表里。

部署和本地开发步骤见 [DEPLOY.md](./DEPLOY.md)。
