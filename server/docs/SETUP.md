# 环境搭建与运行指南

本文档说明如何在本地把 Shadow Archive 完整跑起来，包括中间件安装、数据库与 ES 初始化、配置修改、构建启动、接口验证和常见问题排查。

> 约定：命令示例以 Windows PowerShell / Bash 均可执行的通用写法为主；Docker 命令在任何平台一致。

---

## 1. 环境要求

| 软件 | 版本建议 | 用途 | 默认端口 |
| --- | --- | --- | --- |
| JDK | **21**（必须） | 编译与运行 | - |
| Maven | 3.9+ | 构建 | - |
| MySQL | 8.x | 业务数据 | 3306 |
| Redis | 6.x / 7.x | 缓存、分布式锁、Redis Stream | 6379 |
| Nacos | 2.2+（Standalone 即可） | 服务注册与发现 | 8848 / 9848 |
| Elasticsearch | 8.x | 影片检索与评分 | 9200 |
| SMB / Samba | 可选 | 影片封面上传 | 445 |
| 静态文件服务 | 可选 | 回显封面图片（代码默认 `:8086`） | 8086 |

> 如果本机没有 SMB 文件服务器，影片列表、详情、搜索、评论、登录、订单查询等接口仍可正常使用；仅"新增影片上传封面"会失败。

---

## 2. 启动中间件

以下命令使用 Docker，任选其一执行即可。

```bash
# MySQL 8（库名 shadow_archive，root 密码 123456）
docker run -d --name sa-mysql \
  -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=123456 \
  -e MYSQL_DATABASE=shadow_archive \
  -e TZ=Asia/Shanghai \
  mysql:8.0

# Redis 7
docker run -d --name sa-redis -p 6379:6379 redis:7

# Nacos 2.3 Standalone
docker run -d --name sa-nacos \
  -p 8848:8848 -p 9848:9848 \
  -e MODE=standalone \
  nacos/nacos-server:v2.3.2

# Elasticsearch 8.15（关闭安全认证，单节点）
docker run -d --name sa-es \
  -p 9200:9200 \
  -e discovery.type=single-node \
  -e xpack.security.enabled=false \
  -e ES_JAVA_OPTS="-Xms512m -Xmx512m" \
  docker.elastic.co/elasticsearch/elasticsearch:8.15.3
```

验证：

```bash
curl http://localhost:9200
curl http://localhost:8848/nacos   # 浏览器打开控制台
```

> Nacos 2.x 除了 8848 还需要放通 **9848**（gRPC），否则服务注册会超时。

---

## 3. 数据库初始化

连接 MySQL，创建并选择数据库：

```sql
CREATE DATABASE IF NOT EXISTS shadow_archive
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;

USE shadow_archive;
```

### 3.1 建表脚本

> 仓库当前未附带建表 SQL。以下 DDL 依据实体类与 Mapper 推导整理，可直接执行；如果你本地已有数据库，也可以执行 `mysqldump --no-data shadow_archive > docs/schema.sql` 导出一份随仓库提交。

```sql
-- 用户表
CREATE TABLE `user` (
  `id`          BIGINT       NOT NULL COMMENT '用户ID（时间戳+序列号生成）',
  `username`    VARCHAR(64)  NOT NULL,
  `password`    VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希',
  `phone`       VARCHAR(100) DEFAULT NULL COMMENT 'BCrypt 哈希',
  `avatar_url`  VARCHAR(512) DEFAULT NULL,
  `fav_genres`  JSON         DEFAULT NULL,
  `role`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0-普通用户 1-管理员',
  `status`      TINYINT      NOT NULL DEFAULT 0 COMMENT '0-正常 1-冻结 2-注销',
  `create_time` DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted`  TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 影片表
CREATE TABLE `movie` (
  `id`             BIGINT       NOT NULL COMMENT '雪花ID',
  `title`          VARCHAR(255) NOT NULL,
  `original_title` VARCHAR(255) DEFAULT NULL,
  `cover_url`      VARCHAR(512) DEFAULT NULL,
  `description`    TEXT,
  `ticket_count`   INT          DEFAULT 0,
  `director`       VARCHAR(255) DEFAULT NULL,
  `actors`         JSON         DEFAULT NULL,
  `genres`         JSON         DEFAULT NULL,
  `release_year`   INT          DEFAULT NULL,
  `update_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `duration`       INT          DEFAULT NULL,
  `language`       VARCHAR(64)  DEFAULT NULL,
  `region`         VARCHAR(64)  DEFAULT NULL,
  `is_deleted`     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_movie_update_time` (`update_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='影片表';

-- 影厅表（seat_layout 为座位模板 JSON）
CREATE TABLE `hall` (
  `id`          INT         NOT NULL AUTO_INCREMENT,
  `name`        VARCHAR(64) NOT NULL,
  `seat_layout` JSON        NOT NULL COMMENT '座位模板，见下文示例',
  `total_seats` INT         NOT NULL,
  `is_deleted`  TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_hall_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='影厅表';

-- 排片表
CREATE TABLE `movie_schedule` (
  `id`              INT          NOT NULL AUTO_INCREMENT,
  `movie_id`        BIGINT       NOT NULL,
  `date`            DATE         NOT NULL,
  `time`            TIME         NOT NULL,
  `price`           INT          NOT NULL,
  `hall_id`         INT          NOT NULL,
  `status`          TINYINT      NOT NULL DEFAULT 1 COMMENT '0-下架 1-待开售 2-售卖中 3-售罄/停售 4-已开场 5-已结束',
  `sale_start_time` DATETIME     DEFAULT NULL,
  `sale_end_time`   DATETIME     DEFAULT NULL COMMENT '停售时间=开场前15分钟',
  `create_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `update_time`     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_delete`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_movie_sale` (`movie_id`, `sale_end_time`),
  KEY `idx_sale_status` (`sale_end_time`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='排片表';

-- 排片归档表
CREATE TABLE `movie_schedule_archive` LIKE `movie_schedule`;

-- 座位占用表（只记录已锁定/已售出的座位）
CREATE TABLE `schedule_seat` (
  `id`               BIGINT      NOT NULL,
  `schedule_id`      INT         NOT NULL,
  `seat_id`          VARCHAR(16) NOT NULL,
  `status`           TINYINT     NOT NULL DEFAULT 2 COMMENT '2-锁定 1-已售出',
  `version`          INT         NOT NULL DEFAULT 0,
  `lock_expire_time` DATETIME    DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_schedule_seat` (`schedule_id`, `seat_id`),
  KEY `idx_schedule_status` (`schedule_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='排片座位占用表';

-- 订单表
CREATE TABLE `order_table` (
  `id`           BIGINT        NOT NULL,
  `order_num`    VARCHAR(64)   NOT NULL,
  `user_id`      BIGINT        NOT NULL,
  `movie_id`     BIGINT        NOT NULL,
  `schedule_id`  INT           NOT NULL,
  `seats`        JSON          NOT NULL COMMENT '座位号数组',
  `total_price`  DECIMAL(10,2) NOT NULL,
  `status`       TINYINT       NOT NULL DEFAULT 0 COMMENT '0-待支付 1-已支付 4-已失效',
  `create_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `pay_time`     DATETIME      DEFAULT NULL,
  `cancel_time`  DATETIME      DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_num` (`order_num`),
  KEY `idx_order_user` (`user_id`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- 订单归档表
CREATE TABLE `order_table_archive` LIKE `order_table`;

-- 评论评分表
CREATE TABLE `movie_comment` (
  `id`         BIGINT       NOT NULL,
  `movie_id`   BIGINT       NOT NULL,
  `user_id`    BIGINT       NOT NULL,
  `rating`     DOUBLE       NOT NULL,
  `comment`    TEXT,
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `is_deleted` TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_movie_user` (`movie_id`, `user_id`),
  KEY `idx_movie_deleted` (`movie_id`, `is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论评分表';
```

**几个索引是业务正确性的一部分，不要省略：**

- `schedule_seat (schedule_id, seat_id)` 唯一索引：数据库层防止同一座位重复占用，也是 `ON DUPLICATE KEY / DuplicateKeyException` 的兜底；
- `order_table (order_num)` 唯一索引：消费重试时的幂等兜底；
- `movie_comment (movie_id, user_id)` 唯一索引：评论 `INSERT ... ON DUPLICATE KEY UPDATE` 依赖它；
- `movie_schedule (sale_end_time, status)`、`order_table (user_id, id)`：预热扫描与游标分页的查询索引。

### 3.2 初始化基础数据

```sql
-- 影厅示例：2 行，每行 5 个座位；status=0 表示空闲
INSERT INTO hall (name, total_seats, seat_layout)
VALUES ('1号厅', 10, '[
  {"name":"A","seats":[{"id":"A1","status":0},{"id":"A2","status":0},{"id":"A3","status":0},{"id":"A4","status":0},{"id":"A5","status":0}]},
  {"name":"B","seats":[{"id":"B1","status":0},{"id":"B2","status":0},{"id":"B3","status":0},{"id":"B4","status":0},{"id":"B5","status":0}]}
]');
```

注册第一个用户后，可手动把 `role` 改为 1 以获得管理员权限：

```sql
UPDATE `user` SET role = 1 WHERE username = '你的用户名';
```

---

## 4. Elasticsearch 初始化

`film-service` 使用索引 `film_list`，实体上标注了 `dynamic = STRICT`，因此建议先显式创建 mapping：

```bash
curl -X PUT "http://localhost:9200/film_list" -H "Content-Type: application/json" -d '
{
  "mappings": {
    "dynamic": "strict",
    "properties": {
      "title":          { "type": "text" },
      "original_title": { "type": "text" },
      "cover_url":      { "type": "keyword", "index": false },
      "description":    { "type": "text" },
      "director":       { "type": "keyword" },
      "actors":         { "type": "keyword" },
      "genres":         { "type": "keyword" },
      "release_year":   { "type": "integer" },
      "duration":       { "type": "integer" },
      "rating":         { "type": "double" },
      "rate_count":     { "type": "long" },
      "ticket_count":   { "type": "integer" },
      "language":       { "type": "keyword", "index": false },
      "region":         { "type": "keyword" }
    }
  }
}'
```

> 中文检索建议安装 IK 分词插件，并把 `title`、`original_title`、`description` 的 `analyzer` 改为 `ik_max_word`、`search_analyzer` 改为 `ik_smart`。未安装插件时使用默认 `standard` 也能跑通。

初始化完成后可以导入一些影片数据，或者通过管理端接口 `POST /api/film/admin/addFilm` 新增（该接口需要 SMB 文件服务器）。

---

## 5. 各服务配置修改

所有配置文件均为明文，上传 GitHub 前请确认不要泄露真实密码与密钥。

### 5.1 auth-service

[application.yaml](../services/auth-service/src/main/resources/application.yaml)

```yaml
server:
  port: 8083
spring:
  application:
    name: auth-service          # Nacos 服务名，网关按此名称转发
  cloud:
    nacos:
      server-addr: 127.0.0.1:8848
  datasource:
    url: jdbc:mysql://localhost:3306/shadow_archive?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false
    username: root
    password: 123456
  data:
    redis:
      host: 127.0.0.1
      port: 6379
secretpass:
  user-sign:
    password: 9f1e304c-cfe3-4a7d-81d7-b72a0a634086   # 必须与网关 sign.key 一致
```

### 5.2 film-service（目录名 `fiml-service`）

[application.yaml](../services/fiml-service/src/main/resources/application.yaml)

```yaml
server:
  port: 8084
spring:
  application:
    name: film-service
  datasource:
    url: jdbc:mysql://localhost:3306/shadow_archive?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false
    username: root
    password: 123456
  elasticsearch:
    uris:
      - http://localhost:9200
  data:
    redis:
      host: 127.0.0.1
      port: 6379
smb:                              # 可选，仅封面上传使用
  host: localhost
  port: 445
  domain: .
  share-and-dir: FileService
  username: FileServiceUser
  password: 123456
file-listService:
  file-service-path: http://127.0.0.1:8086/Files/CoverImg/   # 静态图片访问地址
```

> 该服务未显式配置 `spring.cloud.nacos`，会使用 Spring Cloud Alibaba 默认地址 `127.0.0.1:8848`。如 Nacos 不在本机，请补充：

```yaml
spring:
  cloud:
    nacos:
      discovery:
        server-addr: 127.0.0.1:8848
```

### 5.3 social-service

[application.yaml](../services/social-service/src/main/resources/application.yaml)：端口 `8085`，服务名 `social-service`，修改 MySQL / Redis / Nacos 即可。

### 5.4 order-service

[application.yaml](../services/order-service/src/main/resources/application.yaml)：端口 `8087`，服务名 `order-service`。当前只配置了 MySQL，Redis 与 Nacos 使用默认值（`127.0.0.1:6379`、`127.0.0.1:8848`）。如使用远程中间件，请补充：

```yaml
spring:
  data:
    redis:
      host: 127.0.0.1
      port: 6379
  cloud:
    nacos:
      discovery:
        server-addr: 127.0.0.1:8848
```

### 5.5 gateway

[application.yaml](../geteway/src/main/resources/application.yaml)：端口 `80`，服务名 `gateway`。

- `secretpass.sign.key` 必须与 auth-service 的 `secretpass.user-sign.password` 保持一致，否则网关验签必然失败；
- 80 端口在 Windows 上可能被 IIS / 系统占用，可改成 `8080`，后续验证地址同步替换；
- 路由规则见 [application-rule.yaml](../geteway/src/main/resources/application-rule.yaml)，权限规则见 [application-role-mapper.yaml](../geteway/src/main/resources/application-role-mapper.yaml)。

```yaml
spring:
  cloud:
    nacos:
      server-addr: 127.0.0.1:8848
  data:
    redis:
      host: 127.0.0.1
      port: 6379
  datasource:
    url: jdbc:mysql://localhost:3306/shadow_archive?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false
    username: root
    password: 123456
secretpass:
  sign:
    key: 9f1e304c-cfe3-4a7d-81d7-b72a0a634086
```

---

## 6. 构建与启动

### 6.1 构建

在项目根目录执行：

```bash
mvn -DskipTests clean package
```

> `model` 是其他模块的公共依赖，必须通过根工程一起构建。不要在子模块目录单独执行 `mvn package`，否则可能找不到 `com.akdhu.mvc:model`。

产物：

```text
services/auth-service/target/auth-service-0.0.1-SNAPSHOT.jar
services/fiml-service/target/fiml-service-0.0.1-SNAPSHOT.jar
services/social-service/target/social-service-0.0.1-SNAPSHOT.jar
services/order-service/target/order-service-0.0.1-SNAPSHOT.jar
geteway/target/geteway-0.0.1-SNAPSHOT.jar
```

### 6.2 启动顺序

1. MySQL、Redis、Nacos、Elasticsearch；
2. `auth-service`；
3. `film-service`；
4. `social-service`；
5. `order-service`；
6. `gateway`（最后启动，确保能发现下游实例）。

```bash
java -jar services/auth-service/target/auth-service-0.0.1-SNAPSHOT.jar
java -jar services/fiml-service/target/fiml-service-0.0.1-SNAPSHOT.jar
java -jar services/social-service/target/social-service-0.0.1-SNAPSHOT.jar
java -jar services/order-service/target/order-service-0.0.1-SNAPSHOT.jar
java -jar geteway/target/geteway-0.0.1-SNAPSHOT.jar
```

也可以直接在 IDE 中运行各模块的主类：

- `com.akdhu.auth.AuthMainApplication`
- `com.akdhu.mvc.FilmServiceApplication`
- `com.akdhu.social.SocialServiceApplication`
- `com.akdhu.mvc.OrderServiceApplication`
- `com.akdhu.getway.GatewayMainApplication`

启动后打开 Nacos 控制台 `http://localhost:8848/nacos`，应能看到 `auth-service`、`film-service`、`social-service`、`order-service`、`gateway` 五个实例。

---

## 7. 接口验证

以下示例假设网关使用默认 `80` 端口。

### 7.1 注册 / 登录

```bash
curl -X POST "http://localhost/api/auth/signUp" \
  -H "Content-Type: application/json" \
  -d "{\"userName\":\"demo\",\"password\":\"123456\",\"phone\":\"13800000000\"}"

curl -X POST "http://localhost/api/auth/login" \
  -H "Content-Type: application/json" \
  -d "{\"userName\":\"demo\",\"password\":\"123456\"}"
```

登录成功后返回：

```json
{
  "accessToken": "xxx.yyy.zzz",
  "refreshToken": "xxx.yyy.zzz",
  "role": "0"
}
```

### 7.2 白名单接口（无需 Token）

```bash
curl "http://localhost/api/film/getFilmList?page=1"
```

### 7.3 需要登录的接口

```bash
curl "http://localhost/api/film/details?id=2099711502495973378" \
  -H "Authorization: Bearer <accessToken>"

curl "http://localhost/api/social/getComments?id=2099711502495973378&page=1" \
  -H "Authorization: Bearer <accessToken>"
```

### 7.4 场次与座位图

```bash
curl "http://localhost/api/film/session/getSession?movieId=2099711502495973378" \
  -H "Authorization: Bearer <accessToken>"
```

### 7.5 下单链路说明

`/api/order/buy` 依赖 Redis 中的场次预热数据：

- 场次需处于可售状态，且 `sale_start_time` 距当前不超过 5 分钟（或已开售）；
- `order-service` 启动后每 5 分钟由 `film-service` 的预热任务写入 `order:session:status:{scheduleId}` 与 `order:remain:seats:{scheduleId}`；
- 若缓存缺失，下单逻辑会自动加分布式锁并从数据库重建。

需要注意：当前 [OrderServiceImpl#placeAndOrder](../services/order-service/src/main/java/com/akdhu/mvc/service/impl/OrderServiceImpl.java) 中把订单投递到 Redis Stream 的代码是**注释状态**，因此直接调用 `/buy` 不会返回订单号。若要联调完整链路，需要：

1. 取消 `placeAndOrder` 中 `redisTemplate.opsForStream().add(...)` 相关注释；
2. 确认 `order-service` 已启动，`OrderHandler` 的消费组与补偿线程正常运行；
3. 准备一个已开售的场次并完成预热。

`/pay`、`/unpaid`、`/toBeUsed`、`/history` 不依赖上述投递逻辑，可直接用数据库中的订单数据验证。

---

## 8. 常见问题

| 现象 | 原因与处理 |
| --- | --- |
| 启动报 `UnsupportedClassVersionError` | JDK 不是 21，请切换 `JAVA_HOME` |
| Nacos 看不到实例 / `lb://` 转发 503 | 检查 8848 与 **9848** 是否放通，服务名是否与 `application-role/rule.yaml`、路由中的名称一致 |
| 网关 404 | 请求路径必须以 `/api/{服务}/` 开头；检查 `application-rule.yaml` 的 `RewritePath` |
| 网关 401 签名验证失败 | 网关 `secretpass.sign.key` 与 auth-service `secretpass.user-sign.password` 不一致 |
| 访问 `/api/film/admin/**` 返回权限不足 | 当前用户 `role` 小于 1，执行 `UPDATE user SET role = 1 ...` |
| ES 报 `strict_dynamic_mapping_exception` | 索引 mapping 缺少字段，按第 4 节完整创建 mapping，或删除索引后重建 |
| ES 连接失败 | 8.x 默认开启安全认证，本地需设置 `xpack.security.enabled=false`，并确认 9200 可访问 |
| MySQL 时区 / SSL 报错 | JDBC URL 追加 `serverTimezone=Asia/Shanghai&useSSL=false` |
| 上传封面报 SMB 连接失败 | 检查 SMB 地址、账号、共享目录 `FileService`；不使用该功能可忽略 |
| 封面 404 | `file-service-path` 指向的静态文件服务（默认 8086）未启动，或未把 SMB 目录映射到 `/Files/` |
| 80 端口启动失败 | 被 IIS / 系统占用，改 `server.port` 为 8080 |
| Lombok 报找不到 getter | IDE 开启 Annotation Processing，或确认 `mvn` 构建使用的是同一 JDK |
| `order-service` 启动报 Redis 连接失败 | 该服务未显式配置 Redis，默认连接 `127.0.0.1:6379`，远程 Redis 需补充配置 |

---

## 9. 上传到 GitHub

仓库已包含 `.gitignore`（忽略 `target/`、`.idea/`、`*.iml` 等）。在项目根目录执行：

```bash
git add .
git commit -m "docs: 添加项目介绍、环境搭建与面试文档"
git branch -M main
git remote add origin https://github.com/<your-name>/<repo-name>.git
git push -u origin main
```

如果远程仓库已存在：

```bash
git remote set-url origin https://github.com/<your-name>/<repo-name>.git
git push -u origin main
```

**上传前检查：**

- `application.yaml` 中的数据库密码、Redis 地址、SMB 账号、JWT 签名密钥均为明文，公开仓库建议改为环境变量占位；
- 不要提交 `.idea/`、`target/`、本地日志与数据库导出文件；
- 如果之前提交过密钥，仅删除文件不够，需要使用 `git filter-repo` 清理历史并更换密钥。
