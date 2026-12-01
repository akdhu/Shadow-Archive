# Shadow Archive 后端环境搭建与运行指南

> 适用于 `server/` 目录下的 Spring Boot 3 多模块工程。本文覆盖中间件准备、数据库初始化、配置修改、构建启动、验证方式与常见问题。

---

## 1. 环境要求

| 组件 | 建议版本 | 必需性 | 说明 |
| --- | --- | --- | --- |
| JDK | **21** | 必需 | 代码使用了 `Thread.threadId()` 等 Java 21 能力，低版本无法编译 |
| Maven | 3.9+ | 必需 | 多模块构建 |
| MySQL | 8.0+ | 必需 | 业务数据存储，字符集 `utf8mb4` |
| Redis | 7.x | 必需 | 缓存、分布式锁、Lua、Stream |
| Nacos | 2.3.x+ | 必需 | 服务注册发现 |
| Elasticsearch | 8.13+ | 影片检索必需 | `film-service` 启动时连接 `localhost:9200` |
| SMB / CIFS 文件服务器 | - | 仅新增影片需要 | 封面图上传；只浏览影片可不配置 |

检查环境：

```bash
java -version
mvn -v
mysql --version
redis-cli --version
```

> 如果使用 IDE（IntelliJ IDEA）运行，请将 Project SDK 与 Maven Runner JRE 都设置为 JDK 21。

---

## 2. 启动中间件

### 2.1 MySQL

确保服务已启动，默认端口 `3306`，账号密码与配置一致（示例为 `root / 123456`）。

### 2.2 Redis

```bash
# Windows（解压版）
redis-server.exe redis.windows.conf

# Linux / macOS
redis-server

# 验证
redis-cli ping    # 期望输出 PONG
```

> Redis Stream 需要 Redis 5.0+，建议 7.x；若需持久化请开启 AOF/RDB。

### 2.3 Nacos

单机模式启动：

```bash
# Windows
startup.cmd -m standalone

# Linux / macOS
sh startup.sh -m standalone
```

控制台地址：`http://localhost:8848/nacos`，默认账号密码 `nacos / nacos`。

### 2.4 Elasticsearch

```bash
# Windows
bin\elasticsearch.bat

# Linux / macOS
bin/elasticsearch
```

验证：`http://localhost:9200` 返回集群信息。影片索引名为 `film_list`，由 Spring Data Elasticsearch 在写入时创建。

### 2.5 SMB 文件服务器（可选）

仅在管理员新增影片、上传封面时需要。准备一个共享目录并创建可写账号，默认配置为：

| 配置项 | 默认值 |
| --- | --- |
| `smb.host` | `localhost` |
| `smb.port` | `445` |
| `smb.share-and-dir` | `FileService` |
| `smb.username` | `FileServiceUser` |
| `smb.password` | `123456` |

封面访问地址由 `file-listService.file-service-path` 决定（默认 `http://127.0.0.1:8086/Files/CoverImg/`），如需展示封面请保证该静态文件服务可访问。

---

## 3. 初始化数据库

### 3.1 创建数据库

```sql
CREATE DATABASE IF NOT EXISTS shadow_archive
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;
```

### 3.2 执行建表 SQL

建表脚本位于 [docs/Table Structure](docs/Table%20Structure/anonymous/shadow_archive)，共 9 个文件：

```text
user.sql
movie.sql
hall.sql
movie_schedule.sql
schedule_seat.sql
order_table.sql
movie_comment.sql
movie_schedule_archive.sql
order_table_archive.sql
```

任选一种方式执行：

- **图形化工具**：Navicat / DataGrip / MySQL Workbench 连接后依次运行各 SQL 文件；
- **命令行**（在 `server/` 目录下，Windows PowerShell）：

```powershell
Get-ChildItem "docs\Table Structure\anonymous\shadow_archive\*.sql" |
  Sort-Object Name |
  ForEach-Object {
    Get-Content $_.FullName -Raw | mysql -uroot -p123456 shadow_archive
  }
```

### 3.3 初始化数据说明

- `movie.id` 与 `user.id` 不是自增列，需要显式提供主键；
- 至少准备 1 个影厅（`hall`）、1 部影片（`movie`）、1 个排片（`movie_schedule`），才能在前端走通选座流程；
- 管理员账号可通过注册接口创建后，手动把 `user.role` 更新为 `1`。

---

## 4. 修改配置

各服务配置文件位置与需要关注的项：

| 服务 | 配置文件 | 关键配置 |
| --- | --- | --- |
| gateway | [geteway/src/main/resources/application.yaml](geteway/src/main/resources/application.yaml) | `server.port=80`、`spring.cloud.nacos.server-addr`、Redis、MySQL、`secretpass.sign.key` |
| auth-service | [services/auth-service/src/main/resources/application.yaml](services/auth-service/src/main/resources/application.yaml) | `server.port=8083`、Nacos、Redis、MySQL、`secretpass.user-sign.password` |
| film-service | [services/fiml-service/src/main/resources/application.yaml](services/fiml-service/src/main/resources/application.yaml) | `server.port=8084`、MySQL、Redis、`spring.elasticsearch.uris`、`smb.*`、`film.sync.cron` |
| social-service | [services/social-service/src/main/resources/application.yaml](services/social-service/src/main/resources/application.yaml) | `server.port=8085`、Nacos、Redis、MySQL |
| order-service | [services/order-service/src/main/resources/application.yaml](services/order-service/src/main/resources/application.yaml) | `server.port=8087`、MySQL；Redis 未显式配置时默认连接 `localhost:6379` |

### 4.1 必改项

- 数据库账号密码：把各服务 `spring.datasource.username/password` 改为本地值；
- 中间件地址：Nacos、Redis、Elasticsearch 若不是本机，需同步修改；
- **JWT 签名密钥必须一致**：gateway 的 `secretpass.sign.key` 与 auth-service 的 `secretpass.user-sign.password` 必须相同，否则网关验签永远失败（当前两者默认值相同）。

### 4.2 路由与鉴权配置

- 路由规则：[geteway/src/main/resources/application-rule.yaml](geteway/src/main/resources/application-rule.yaml)
- 角色规则与白名单：[geteway/src/main/resources/application-role-mapper.yaml](geteway/src/main/resources/application-role-mapper.yaml)

默认白名单为 `/api/auth/` 与 `/api/film/getFilmList`，其余接口需携带 `Authorization` 头。

---

## 5. 构建与启动

### 5.1 构建

在 `server/` 目录执行：

```bash
mvn clean install -DskipTests
```

> `order-service` 的测试（并发抢座、归档等）依赖真实 MySQL / Redis，首次构建建议跳过测试，验证环境后再单独运行。

### 5.2 启动顺序

先启动注册中心与网关，再启动业务服务：

```bash
# 1. 网关
mvn -pl geteway spring-boot:run

# 2. 认证
mvn -pl services/auth-service spring-boot:run

# 3. 影片
mvn -pl services/fiml-service spring-boot:run

# 4. 评论
mvn -pl services/social-service spring-boot:run

# 5. 订单
mvn -pl services/order-service spring-boot:run
```

也可以直接在各模块下运行启动类：

| 模块 | 启动类 |
| --- | --- |
| gateway | `com.akdhu.getway.GatewayMainApplication` |
| auth-service | `com.akdhu.auth.AuthMainApplication` |
| film-service | `com.akdhu.mvc.FilmServiceApplication` |
| social-service | `com.akdhu.social.SocialServiceApplication` |
| order-service | `com.akdhu.mvc.OrderServiceApplication` |

### 5.3 端口一览

| 服务 | 端口 |
| --- | --- |
| gateway | 80 |
| auth-service | 8083 |
| film-service | 8084 |
| social-service | 8085 |
| order-service | 8087 |
| MySQL | 3306 |
| Redis | 6379 |
| Nacos | 8848 |
| Elasticsearch | 9200 |

> `order-service` 的 `application.yaml` 中端口为 8087，与网关路由 `lb://order-service` 无关；网关按服务名从 Nacos 获取实例。

---

## 6. 启动验证

1. **Nacos 服务列表**：`http://localhost:8848/nacos` → 服务管理 → 服务列表，应看到 `gateway`、`auth-service`、`film-service`、`social-service`、`order-service`。
2. **白名单接口**：

```bash
curl "http://localhost:80/api/film/getFilmList?page=0"
```

3. **注册与登录**：

```bash
curl -X POST "http://localhost:80/api/auth/signUp" \
  -H "Content-Type: application/json" \
  -d '{"userName":"alice","password":"123456"}'

curl -X POST "http://localhost:80/api/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"userName":"alice","password":"123456"}'
```

4. **携带 Token 访问受保护接口**：

```bash
curl "http://localhost:80/api/film/details?id=1" \
  -H "Authorization: <accessToken>"
```

5. **下单链路**：先通过 `/api/film/session/getSession?movieId=` 获取场次与座位，再调用 `/api/order/buy`。

---

## 7. 常见问题

| 现象 | 原因与处理 |
| --- | --- |
| 启动报 `Unsupported class file major version` / 无法识别 `threadId()` | JDK 不是 21，切换 `JAVA_HOME` 与 IDE SDK |
| 网关启动失败，80 端口被占用或无权限 | Windows 下 80 端口可能被系统保留或需要管理员权限；可改 `server.port`，并同步修改前端代理 target 与验证地址 |
| Nacos 连接失败 / 服务列表为空 | Nacos 未启动或 `server-addr` 不正确；确认 8848 端口可访问 |
| 网关返回 401「签名验证错误」 | gateway 与 auth-service 的签名密钥不一致，统一 `secretpass.*` 配置 |
| 网关返回 401「token 已被吊销」 | 已登出，`jti` 在黑名单中，重新登录 |
| 接口 404 / 503 | 目标服务未注册到 Nacos，或服务名与 `lb://` 不一致 |
| MySQL 连接失败 | 账号密码、端口、库名错误；必要时在 JDBC URL 追加 `?serverTimezone=Asia/Shanghai&useUnicode=true&characterEncoding=utf8` |
| 影片检索报 mapping 错误 | `film_list` 索引字段与 `@Document(dynamic = STRICT)` 不匹配，删除旧索引后重新同步 |
| 新增影片上传失败 | SMB 服务未启动或共享目录、账号无写权限；只浏览影片可忽略 |
| 下单一直返回「缓存重建超时」 | Redis 中缺少场次 Key，且库中场次/余座数据不完整，检查 `movie_schedule`、`hall.total_seats`、`schedule_seat` 与 Redis 连接 |
| `order-service` 启动后消费组报「组已存在」 | 正常告警，代码已捕获并忽略 |
| 测试类执行失败 | 并发与归档测试依赖真实环境，先在 `application.yaml` 配好中间件再运行 |

---

## 8. 相关文档

- [项目总览](../README.md)
- [前端环境搭建](../web/README.md)
