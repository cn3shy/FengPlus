# FengPlus 部署说明

本文说明 FengPlus 的构建、初始化、配置、启动和 nginx 部署方式。项目计划和 ShyID 后台配置步骤见 [PLAN.md](./PLAN.md)。

## 1. 环境要求

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 21 | 后端运行和编译 |
| Maven | 3.9+ | 构建后端 |
| Node.js | 22+ | 构建前端 |
| pnpm | 10+ | 安装前端依赖 |
| MySQL | 8.0+ | 业务数据库 |
| Redis | 7+ | 登录会话与登录临时数据 |
| ShyID | 标准 OIDC | 登录服务 |
| DeepSeek | OpenAI 兼容接口 | 识别图片并估算热量和金额 |

## 2. 目录约定

| 路径 | 内容 |
| --- | --- |
| `fengplus-boot/target/fengplus-boot-0.1.0-SNAPSHOT.jar` | 后端可执行 jar |
| `fengplus-h5/dist/` | 用户端静态文件 |
| `fengplus-admin/dist/` | 管理端静态文件（构建基路径为 `/admin/`） |
| `init.sql` | 数据库初始化脚本 |
| `.env.example` | 配置项示例，真实配置写入本地 `.env`，不要提交仓库 |

## 3. 构建

### 3.1 后端

```bash
# 在项目根目录执行
mvn -DskipTests clean package
```

构建产物是 `fengplus-boot/target/fengplus-boot-0.1.0-SNAPSHOT.jar`。

### 3.2 用户端

```bash
pnpm --dir fengplus-h5 install
pnpm --dir fengplus-h5 build
```

产物在 `fengplus-h5/dist/`，路由为 history 模式，nginx 需要回退到 `index.html`。

### 3.3 管理端

```bash
pnpm --dir fengplus-admin install
pnpm --dir fengplus-admin build
```

产物在 `fengplus-admin/dist/`，访问路径是 `/admin/`，nginx 同样需要回退到 `/admin/index.html`。

### 3.4 GitHub Actions 自动构建

工作流文件：`.github/workflows/build.yml`。推送到 `main`、提交 PR、手动触发或推送 `v*` 标签时自动执行：

- 使用 JDK 21 + Maven 构建后端，产出 `fengplus-boot.jar`
- 使用 Node.js 22 + pnpm 构建用户端和管理端
- 生成 `fengplus-frontend.zip`，解压后包含 `h5/`、`admin/` 和 `nginx/hot.3shy.cn.conf`
- 在 Actions 页面下载构建产物
- 推送 `v*` 标签时自动创建 GitHub Release 并上传上述产物及 `hot.3shy.cn.conf`

## 4. 初始化数据库

用有权限的账号（一般是 root）执行一次：

```bash
mysql -u root -p < init.sql
```

脚本会：

- 创建数据库 `fengplus` 和账号 `fengplus`（默认密码 `change-me`，建议执行后立即修改并与 `.env` 保持一致）。
- 创建第 10 节列出的全部表。
- 不写入初始任务，后续在管理端「任务管理」中自行创建。

脚本可重复执行，已有对象会被跳过，不包含 `COMMIT`。如果修改了 `fengplus` 账号密码，需要同步修改 `.env` 中的 `DB_PASSWORD`：

```sql
ALTER USER 'fengplus'@'%' IDENTIFIED BY '新的强密码';
ALTER USER 'fengplus'@'localhost' IDENTIFIED BY '新的强密码';
```

## 5. 配置

复制示例文件并填写真实值：

```bash
cp .env.example .env
```

| 配置项 | 说明 |
| --- | --- |
| `DB_HOST`、`DB_PORT` | MySQL 地址和端口 |
| `DB_NAME` | 数据库名，默认 `fengplus` |
| `DB_USER`、`DB_PASSWORD` | 数据库账号和密码 |
| `REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD` | Redis 连接信息；无密码时 `REDIS_PASSWORD` 留空 |
| `SERVER_PORT` | 后端监听端口，默认 `8092` |
| `FP_BASE_URL` | 对外访问地址，生产为 `https://hot.3shy.cn`，用于拼接回调地址 `{FP_BASE_URL}/api/auth/callback`，同时决定 Cookie 是否带 `Secure`（`https://` 时开启） |
| `FP_FRONTEND_URL` | 登录成功后跳回的用户端地址，默认与 `FP_BASE_URL` 相同；本地开发可填 `http://localhost:5173` |
| `FP_ADMIN_URL` | 管理端地址（含 `/admin`），默认 `{FP_FRONTEND_URL}/admin`；本地管理端开发可填 `http://localhost:5174/admin` |
| `SHYID_ISSUER` | ShyID 地址，生产 `https://id.3shy.cn` |
| `SHYID_CLIENT_ID`、`SHYID_CLIENT_SECRET` | ShyID 客户端 ID 和密钥 |
| `FP_INIT_ADMIN_USERNAME` | 第一个管理员的 ShyID 用户名；该用户名登录时自动获得管理员身份 |
| `FP_SESSION_SECRET` | 会话凭证 HMAC 签名密钥，生产必须换成强随机值（`openssl rand -base64 32`） |
| `FP_COOKIE_NAME` | 会话 Cookie 名称，默认 `FP_SESSION` |
| `FP_UPLOAD_DIR` | 图片保存目录，生产建议使用独立磁盘目录并保证运行账号可写 |
| `DEEPSEEK_BASE_URL` | DeepSeek 接口地址，默认 `https://api.deepseek.com` |
| `DEEPSEEK_API_KEY` | DeepSeek API Key，留空时 AI 估算接口会提示手动填写并记录失败调用 |
| `DEEPSEEK_MODEL` | 模型名称，按 DeepSeek 控制台实际提供的模型填写 |

## 6. 启动后端

Linux 示例：

```bash
set -a
. ./.env
set +a
java -jar fengplus-boot/target/fengplus-boot-0.1.0-SNAPSHOT.jar
```

Windows PowerShell 示例：

```powershell
Get-Content .env | Where-Object { $_ -match '^\s*[^#].*=' } | ForEach-Object {
  $name, $value = $_ -split '=', 2
  Set-Item -Path "Env:$($name.Trim())" -Value $value.Trim()
}
java -jar fengplus-boot/target/fengplus-boot-0.1.0-SNAPSHOT.jar
```

后端默认监听 `8092`，已开启 forwarded headers，可以放在 nginx 后面。生产环境建议使用 systemd / supervisor 托管进程，并只让 nginx 暴露 80/443。

## 7. nginx 配置

把两个前端 dist 放到部署目录，例如：

```text
/var/www/fengplus/h5/       <- fengplus-h5/dist 的内容
/var/www/fengplus/admin/    <- fengplus-admin/dist 的内容
```

仓库内提供了可直接使用的配置文件 `deploy/nginx/hot.3shy.cn.conf`，其中已配置 `hot.3shy.cn`、`/admin/`、`/api/` 代理到 `127.0.0.1:8092`。下面是等价配置示例：

```nginx
server {
    listen 80;
    server_name hot.3shy.cn;
    return 301 https://$host$request_uri;
}

server {
    listen 443 ssl;
    http2 on;
    server_name hot.3shy.cn;

    ssl_certificate     /etc/nginx/ssl/hot.3shy.cn.pem;
    ssl_certificate_key /etc/nginx/ssl/hot.3shy.cn.key;

    client_max_body_size 12m;

    # 用户端
    root /var/www/fengplus/h5;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    # 管理端：构建时 base 为 /admin/
    location = /admin {
        return 301 /admin/;
    }

    location /admin/ {
        alias /var/www/fengplus/admin/;
        try_files $uri $uri/ /admin/index.html;
    }

    # 后端接口（包含登录回调 /api/auth/callback 和图片读取 /api/files/**）
    location /api/ {
        proxy_pass http://127.0.0.1:8092;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_set_header X-Forwarded-Host $host;
        proxy_read_timeout 120s;
    }
}
```

上传的餐食图片保存在后端 `FP_UPLOAD_DIR` 目录，由后端通过 `/api/files/{id}` 读取，nginx 不需要单独暴露该目录。请将上传目录纳入备份。

## 8. ShyID 后台配置

按 [PLAN.md 第 16 节](./PLAN.md#16-shyid-后台配置步骤) 在 `https://id.3shy.cn` 管理后台配置：

1. 新建应用「FengPlus」。
2. 新建网页类型客户端。
3. 回调地址填 `https://hot.3shy.cn/api/auth/callback`。
4. 权限范围勾选 `openid`（FengPlus 只请求 `openid`，用户资料通过 userinfo 获取）。
5. 将客户端 ID 和密钥填入 `.env` 的 `SHYID_CLIENT_ID`、`SHYID_CLIENT_SECRET`。

本地开发时，还需在 ShyID 回调地址列表中追加 `http://localhost:8092/api/auth/callback`。

## 9. 本地开发

本地演示直接使用线上 ShyID `https://id.3shy.cn` 即可，不需要在本机启动 ShyID 后端和前端。

1. 启动 MySQL 和 Redis，执行 `mysql -u root -p < init.sql`。
2. 在线上 ShyID 管理后台（`https://id.3shy.cn`）创建应用和 WEB 客户端，回调地址填写：
   - `http://localhost:8092/api/auth/callback`
   - 如与生产共用同一个客户端，再追加 `https://hot.3shy.cn/api/auth/callback`
   - Scopes 填 `openid`
3. `.env` 或 IDEA 环境变量中设置：
   - `FP_BASE_URL=http://localhost:8092`
   - `FP_FRONTEND_URL=http://localhost:5173`
   - `FP_ADMIN_URL=http://localhost:5174/admin`
   - `SHYID_ISSUER=https://id.3shy.cn`
   - `SHYID_CLIENT_ID`、`SHYID_CLIENT_SECRET` 填线上 ShyID 客户端的 ID 和密钥
   - `FP_INIT_ADMIN_USERNAME` 填你的 ShyID 用户名（登录 ShyID 用的用户名）
4. 启动后端：

   ```bash
   mvn -DskipTests install
   java -jar fengplus-boot/target/fengplus-boot-0.1.0-SNAPSHOT.jar
   ```

   也可以直接在 IDEA 中运行 `com.fengplus.FengPlusApplication`，并把 `.env` 中的变量加入运行配置。

5. 启动用户端：`pnpm --dir fengplus-h5 dev`，访问 `http://localhost:5173`。Vite 会把 `/api` 代理到 `http://localhost:8092`。
6. 启动管理端：`pnpm --dir fengplus-admin dev`，访问 `http://localhost:5174/admin/`。管理端登录后会跳转到 `FP_ADMIN_URL`。

## 10. 上线检查清单

- [ ] `init.sql` 已执行，并已修改 `fengplus` 默认密码。
- [ ] `.env` 中 `FP_BASE_URL=https://hot.3shy.cn`、`FP_SESSION_SECRET` 为强随机值、`SHYID_*` 和 `DEEPSEEK_API_KEY` 已填写。
- [ ] ShyID 回调地址包含 `https://hot.3shy.cn/api/auth/callback`。
- [ ] 首次使用 `FP_INIT_ADMIN_USERNAME` 对应的 ShyID 账号登录后，可在管理端「用户管理」看到并设置其他管理员。
- [ ] nginx 已配置 `/`、`/admin/`、`/api/` 和 SPA 回退，上传目录可写且已备份。
- [ ] 访问 `https://hot.3shy.cn/api/auth/me` 未登录返回 401 JSON；打开 `https://hot.3shy.cn/admin/` 能跳转到 ShyID 登录。
- [ ] 管理员在管理端上传商品图片、创建商品和任务后，用户端流程正常。
