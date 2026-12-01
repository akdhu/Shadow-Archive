# Shadow Archive · 电影购票系统

一个基于 **Spring Boot 3 + Spring Cloud Alibaba** 的微服务电影购票系统后端，覆盖影片检索、排片选座、下单支付、评论评分、统一鉴权与数据归档等完整链路。

项目重点实践了三类典型的高并发场景：

- **高并发选座下单**：Redis + Lua 原子预占座，解决超卖与重复下单；
- **缓存一致性**：缓存穿透 / 击穿 / 雪崩治理，热点场次预热与多级锁重建；
- **异步削峰与可靠消费**：Redis Stream 消费组 + ACK + Pending 补偿，将下单落库与主链路解耦。

> 目录名说明：`geteway` 为 gateway 的历史拼写，`fiml-service` 为 film-service 的历史拼写，均已保留以兼容现有配置与提交记录，不影响运行。

---

## 目录

- [功能概览](#功能概览)
- [技术栈](#技术栈)
- [系统架构](#系统架构)
- [模块说明](#模块说明)
- [核心设计](#核心设计)
- [接口一览](#接口一览)
- [目录结构](#目录结构)
- [快速开始](#快速开始)
- [项目状态与后续规划](#项目状态与后续规划)

---

## 功能概览

**用户端**

- 注册、登录、Token 刷新、退出登录
- 影片列表、关键字搜索、搜索建议、影片详情
- 影片排片查询、场次座位图查询
- 选座下单（Redis 预占座）、支付、订单列表（游标分页）
- 影片评论与评分，评分异步聚合回写 Elasticsearch

**管理端**

- 新增影片（封面上传至 SMB 文件服务器，同步写入 MySQL 与 ES）
- 排片新增、删除、查询
- MySQL → Elasticsearch 增量同步

**平台能力**

- Spring Cloud Gateway 统一入口与路由
- 网关层 JWT 验签 + RBAC 权限校验
- 统一响应结构、全局异常处理
- 定时任务：场次预热、排场状态流转、数据归档、索引整理

---

## 技术栈

| 分类 | 技术 | 版本 |
| --- | --- | --- |
| 语言 | Java | 21 |
| 基础框架 | Spring Boot | 3.3.4 |
| 微服务 | Spring Cloud / Spring Cloud Alibaba | 2023.0.3 / 2023.0.3.2 |
| 注册中心 | Nacos | 2.x |
| 网关 | Spring Cloud Gateway | 3.1.9 |
| 持久层 | MyBatis-Plus | 3.5.9 |
| 数据库 | MySQL | 8.x |
| 缓存 / 消息 | Redis（Lettuce + Stream） | 6.x / 7.x |
| 搜索引擎 | Elasticsearch | 8.x |
| 连接池 | Druid | 1.2.28 |
| 工具库 | Hutool（JWT / BCrypt / BeanUtil） | 5.8.46 |
| 文件存储 | Spring Integration SMB（CIFS/Samba） | 7.1.1 |

---

## 系统架构

```mermaid
flowchart LR
    C["客户端 / Web / App"] --> G["API 网关 geteway :80"]

    G -->|"/api/auth/**"| A["auth-service :8083"]
    G -->|"/api/film/**"| F["film-service :8084"]
    G -->|"/api/social/**"| S["social-service :8085"]
    G -->|"/api/order/**"| O["order-service :8087"]

    G -. 服务发现 .-> N[("Nacos :8848")]
    A -. 注册/发现 .-> N
    F -. 注册/发现 .-> N
    S -. 注册/发现 .-> N
    O -. 注册/发现 .-> N

    A --> DB[("MySQL shadow_archive")]
    F --> DB
    S --> DB
    O --> DB

    A --> RD[("Redis")]
    F --> RD
    S --> RD
    O --> RD

    F --> ES[("Elasticsearch film_list")]
    F --> SMB["SMB 文件服务器"]
```

**请求链路**

1. 请求统一进入网关 `:80`，由 `JwtAuthenticationGlobalFilter` 完成白名单判断、JWT 验签、黑名单校验与过期校验；
2. `RoleAuthGlobalFilter` 基于 `application-role-mapper.yaml` 做路径级 RBAC 校验；
3. 网关将用户信息写入 `X-User-Id / X-User-Name / X-User-Role` 请求头，再通过 `lb://` 转发到目标服务；
4. 各服务只信任网关注入的身份头，不重复解析 Token。

---

## 模块说明

| 模块 | 服务名 | 端口 | 职责 |
| --- | --- | --- | --- |
| `geteway` | gateway | 80 | 统一路由、JWT 鉴权、RBAC、白名单 |
| `services/auth-service` | auth-service | 8083 | 注册、登录、Token 签发与刷新、退出登录 |
| `services/fiml-service` | film-service | 8084 | 影片列表/搜索/详情、排片、座位图、影片同步、场次预热 |
| `services/social-service` | social-service | 8085 | 评论分页查询、评论发布、评分事件投递 |
| `services/order-service` | order-service | 8087 | 预占座、下单、支付、订单查询、归档 |
| `model` | - | - | 公共 DTO、统一响应 `Result`、业务码、Redis 常量 |

---

## 核心设计

### 1. 高并发选座：Redis + Lua 原子预占

下单链路位于 [OrderServiceImpl.java](services/order-service/src/main/java/com/akdhu/mvc/service/impl/OrderServiceImpl.java)，核心脚本为 [Preemption.lua](services/order-service/src/main/resources/Preemption.lua)。

```mermaid
sequenceDiagram
    autonumber
    participant U as 客户端
    participant G as 网关
    participant O as order-service
    participant R as Redis
    participant S as Redis Stream
    participant M as MySQL

    U->>G: POST /api/order/buy
    G->>G: JWT 验签 + RBAC
    G->>O: 转发 /buy（携带 X-User-Id）
    O->>R: SETNX 幂等键（用户+影片+场次）
    O->>R: 执行 Preemption.lua（原子校验 + 占座 + 扣减余票）
    alt 场次信息 / 余座 / 座位状态缺失
        O->>R: 分布式锁 + 查询 DB 重建缓存
    end
    O->>R: 生成订单号
    O->>S: XADD 订单消息
    O-->>U: 返回订单号
    S->>O: 消费组拉取消息
    O->>M: 事务写 order_table + schedule_seat
    O->>S: ACK
    U->>G: POST /api/order/pay
    G->>O: 转发 /pay
    O->>M: 条件更新（订单未支付 + 座位已锁定）
```

**一次 Lua 调用内完成 6 件事，避免"检查—修改"竞态：**

1. 校验余座 Key、座位状态 Key、场次信息 Key 是否存在；
2. 校验场次状态与开售/停售时间；
3. 校验余座是否充足；
4. 校验所选座位是否已被占用（座位状态采用懒加载，只记录已占用座位）；
5. 将所选座位状态置为 `2`（锁定）；
6. `DECRBY` 扣减余座。

脚本返回码：`1` 成功、`0` 余票不足、`-1` 座位已锁、`-2` 未开售、`-3` 停售、`-4` 未预热、`-5` 余座 Key 缺失、`-6` 座位状态 Key 缺失。后三种触发兜底缓存重建。

### 2. 缓存重建与一致性

| 问题 | 处理方式 | 代码位置 |
| --- | --- | --- |
| 缓存穿透 | 空结果写入短 TTL，登录失败也缓存空值 | [FilmDetailsImpl.java](services/fiml-service/src/main/java/com/akdhu/mvc/service/movielist/search/getfilm/impl/FilmDetailsImpl.java)、[LoginServiceImpl.java](services/auth-service/src/main/java/com/akdhu/auth/service/impl/LoginServiceImpl.java) |
| 缓存击穿 | 分段锁（Striped Lock）+ 二次确认 + 自旋等待重建 | [ESSearchPaging.java](services/fiml-service/src/main/java/com/akdhu/mvc/service/movielist/search/paging/impl/ESSearchPaging.java) |
| 缓存雪崩 | TTL 增加随机抖动 | 各查询实现类 |
| 热点场次 | 每 5 分钟扫描 5 分钟内开售场次，Pipeline 批量预热 | [PreHeatSession.java](services/fiml-service/src/main/java/com/akdhu/mvc/component/PreHeatSession.java) |
| 缓存缺失兜底 | Redis 分布式锁 + 15 秒自旋 + 二次查询 DB 重建 | [OrderServiceImpl.java](services/order-service/src/main/java/com/akdhu/mvc/service/impl/OrderServiceImpl.java) |
| ES 与 MySQL | 定时增量同步 + 评分事件驱动同步（最终一致） | [FilmSynchorizes.java](services/fiml-service/src/main/java/com/akdhu/mvc/service/mission/FilmSynchorizes.java)、[FilmRateConsumer.java](services/fiml-service/src/main/java/com/akdhu/mvc/component/FilmRateConsumer.java) |

### 3. 异步落库与可靠消费

`order-service` 使用 **Redis Stream + Consumer Group** 承载订单落库：

- `OrderConsume` 循环阻塞读取，提交给固定大小线程池处理，处理成功后 `ACK`；
- `Compensate` 每 2 分钟巡检 Pending 列表，将超过 5 分钟未确认的消息 `claim` 到补偿消费者重新处理；
- 消费端按 `order_num` 做二次幂等，数据库层通过唯一索引兜底。

实现见 [OrderHandler.java](services/order-service/src/main/java/com/akdhu/mvc/component/OrderHandler.java) 与 [OrderInsertDBImpl.java](services/order-service/src/main/java/com/akdhu/mvc/component/impl/OrderInsertDBImpl.java)。

### 4. 认证与授权

- AccessToken 有效期 1 小时，RefreshToken 有效期 3 天并存入 Redis，刷新时轮换；
- 密码使用 BCrypt 加盐存储；
- 退出登录时将 `jti` 写入黑名单（TTL 为 AccessToken 剩余时间），实现无状态 Token 的即时失效；
- 网关按"最长前缀匹配"选择最精确的权限规则。

### 5. 数据归档

订单与排片数据按月归档到 `*_archive` 表：小批量（500 条）、主键删除、循环处理，避免大事务与 `DELETE` 锁表；同时定期执行 `OPTIMIZE TABLE` 整理碎片。实现见 [MovieSchedule.java](services/order-service/src/main/java/com/akdhu/mvc/archive/MovieSchedule.java)。

---

## 接口一览

> 以下路径均为网关地址（默认 `http://localhost`），`/api/{服务}` 会被 `RewritePath` 去掉前缀后转发。

### 认证服务

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/signUp` | 注册并签发 Token |
| POST | `/api/auth/login` | 登录 |
| POST | `/api/auth/refresh` | 刷新 Token（请求头 `refresh-token`） |
| DELETE | `/api/auth/logout` | 退出登录（请求头 `Authorization`） |
| GET | `/api/auth/getVerifyCode` | 获取验证码 |

### 影片服务

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/film/getFilmList?page=1` | 影片列表（ES 分页） |
| GET | `/api/film/details?id={id}` | 影片详情（Redis 缓存） |
| GET | `/api/film/filmKeyWord?keyWord=xx` | 搜索建议 |
| GET | `/api/film/searchFilms?q=xx&page=1` | 关键字搜索 |
| GET | `/api/film/session/getSession?movieId={id}` | 场次与座位图 |
| GET | `/api/film/admin/schedule/getScheduleds?movieId={id}` | 排片查询（管理员） |
| POST | `/api/film/admin/schedule/addSchedule` | 新增排片（管理员） |
| DELETE | `/api/film/admin/schedule/delete?scheduleID={id}` | 下架排片（管理员） |
| POST | `/api/film/admin/addFilm` | 新增影片，`multipart/form-data`（管理员） |

### 社交服务

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/social/getComments?id={movieId}&page=1` | 评论分页 |
| POST | `/api/social/putComment` | 发布/更新评论评分 |

### 订单服务

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/order/buy` | 选座下单（预占座） |
| POST | `/api/order/pay` | 支付 |
| POST | `/api/order/unpaid` | 待支付订单（游标分页） |
| POST | `/api/order/toBeUsed` | 待使用订单 |
| POST | `/api/order/history` | 历史订单 |

---

## 目录结构

```text
Shadow Archive/
├── pom.xml                     # Maven 聚合工程
├── model/                      # 公共模型：Result / 业务码 / 常量 / 用户 DTO
├── geteway/                    # API 网关（Spring Cloud Gateway）
│   └── src/main/resources/
│       ├── application.yaml
│       ├── application-rule.yaml
│       └── application-role-mapper.yaml
└── services/
    ├── auth-service/           # 认证服务
    ├── fiml-service/           # 影片服务（film）
    ├── social-service/         # 评论服务
    └── order-service/          # 订单服务
        └── src/main/resources/
            ├── Preemption.lua  # 原子预占座脚本
            ├── Unlock.lua      # 分布式锁安全释放脚本
            └── mapper/
```

---

## 快速开始

完整的中间件安装、建表、配置与启动步骤见 **[docs/SETUP.md](docs/SETUP.md)**。

最短路径：

```bash
# 1. 准备 JDK 21、Maven 3.9+、MySQL、Redis、Nacos、Elasticsearch
# 2. 创建数据库 shadow_archive 并导入表结构
# 3. 修改各服务 application.yaml 中的连接信息
# 4. 构建
mvn -DskipTests clean package

# 5. 按顺序启动：auth → film → social → order → gateway
java -jar services/auth-service/target/auth-service-0.0.1-SNAPSHOT.jar
java -jar services/fiml-service/target/fiml-service-0.0.1-SNAPSHOT.jar
java -jar services/social-service/target/social-service-0.0.1-SNAPSHOT.jar
java -jar services/order-service/target/order-service-0.0.1-SNAPSHOT.jar
java -jar geteway/target/geteway-0.0.1-SNAPSHOT.jar
```

---

## 项目状态与后续规划

项目核心链路与并发方案已基本完成，以下为当前已知的待完善项（也作为后续演进方向）：

- 下单主链路中，订单消息投递到 Redis Stream 的代码目前保留为注释状态（见 `OrderServiceImpl#placeAndOrder`），消费端与补偿机制已实现；启用投递后即可完成异步落库闭环。
- 预占座成功后若用户长期不支付，目前依赖场次 TTL 自然过期，尚未实现"超时未支付自动释放座位"的延迟补偿任务。
- 幂等键在预占失败时未主动删除，用户可能需要等待 TTL 结束才能重试，可改为失败即释放。
- 缓存重建使用 JVM 内分段锁，适用于单实例；多实例部署需统一切换为 Redis/Redisson 分布式锁。
- Token 刷新接口的验签算法与签发算法需要统一（当前签发为 HS256，刷新处使用 HmacMD5 验签）。
- 仓库暂未附带建表 SQL，建议后续补充 `docs/schema.sql`。

---

## 说明

本项目为个人学习与实践项目，用于展示微服务拆分、缓存治理、并发控制与异步消息等后端工程能力，欢迎交流与指正。
