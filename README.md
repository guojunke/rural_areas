# rural_areas

乡村建设项目管理后端，使用 Java 21、Spring Boot 3、MyBatis-Plus 和 MySQL。提供用户与权限、项目区/标段/工程量、工程进度、日报、通知单、现场影音、标段资料和文件下载接口。

## 环境要求

- JDK 21
- Maven 3.9+
- MySQL 8（数据库字符集使用 `utf8mb4`）

## 配置

复制环境变量模板并填写真实值：

```bash
cp .env.example .env
```

Spring Boot 不会自动读取 `.env`，启动前需要导出：

```bash
set -a
source .env
set +a
```

主要配置：

| 环境变量 | 说明 |
| --- | --- |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | MySQL 地址、端口和数据库名 |
| `DB_USER` / `DB_PASSWORD` | 数据库账号和密码 |
| `DB_SSL` | 是否启用数据库 TLS |
| `JWT_SECRET` | JWT 签名密钥，生产环境必须使用随机值 |
| `JWT_EXPIRE_MINUTES` | 登录 token 有效期，默认 720 分钟 |
| `UPLOAD_DIR` | 附件落盘目录，默认 `./uploads` |
| `CORS_ORIGINS` | 允许的前端来源，多个地址用逗号分隔 |

生产环境可通过以下命令生成 JWT 密钥：

```bash
openssl rand -base64 48
```

## 初始化数据库

创建数据库后依次执行：

```bash
mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p "$DB_NAME" \
  < src/main/resources/db/schema.sql

mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p "$DB_NAME" \
  < src/main/resources/db/data.sql
```

`schema.sql` 创建业务表，`data.sql` 初始化角色和通知单类型。登录账号由 `/api/user/create` 创建，初始密码使用 BCrypt 哈希存储。

## 启动

开发环境：

```bash
mvn spring-boot:run
```

生产包：

```bash
mvn clean package
java -jar target/rural_areas-0.0.1-SNAPSHOT.jar
```

服务默认监听 `8080`。附件下载接口为 `/file/download`，其余业务接口统一使用 `/api` 前缀。

## 接口与鉴权

- 登录：`POST /api/user/login`
- 登录成功后请求头携带 `token: <token>`，也支持 `Authorization: Bearer <token>`
- 非超级管理员只能访问其绑定项目区、标段范围内的数据
- 上传接口使用 `multipart/form-data`，多文件字段名统一为重复的 `files`
- 完整字段和接口说明见 [docs/api-contract.md](docs/api-contract.md)

## 前端联调

前端开发服务器默认运行在 `5173`，并将 `/api` 与 `/file` 代理到后端。后端跨域地址可通过 `CORS_ORIGINS` 配置。

## 安全说明

- 不要提交 `.env`、数据库密码、JWT 密钥或上传目录中的文件。
- 生产数据库不要向公网开放 `3306`，优先使用内网、VPN 或精确 IP 白名单。
- 部署时使用独立的最小权限数据库账号，并为上传目录配置持久化、备份和足够的磁盘空间。
