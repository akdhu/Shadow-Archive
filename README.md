# Shadow Archive

> 一个基于 Spring Boot 3 + Spring Cloud Alibaba + Vue 2 的电影购票系统，覆盖"浏览影片 → 选场次选座 → 下单支付 → 订单查询 → 评论评分"的完整业务闭环。

Shadow Archive 不是简单的 CRUD 演示：核心链路围绕**高并发选座不超卖**、**缓存治理**、**消息异步落库与补偿**、**超时订单自动释放**展开，后端按业务边界拆分为网关与四个微服务，前端为独立的 Vue 单页应用。

---

## 功能特性

### 用户端

- 注册 / 登录 / 登出，AccessToken + RefreshToken 双 Token 与自动续期
- 影片列表、关键词联想、多字段检索、影片详情与评论
- 查看场次与座位图，选择座位后下单
- 待支付订单查询与支付、待使用订单、历史订单（游标分页）
- 发表评论与评分，评分异步聚合回写 Elasticsearch

### 管理端

- 影片新增（封面文件上传至 SMB 文件服务器）与影片列表维护
- 排片新增、查询、删除
- 基于角色的网关鉴权（普通用户 / 管理员）

### 技术侧

- Redis + Lua 原子预占座：余票校验、座位校验、座位锁定、库存扣减一次完成
- Redis Stream 消费组异步落库：ACK、Pending 巡检、`XCLAIM` 消息转移补偿
- 超时未支付订单自动取消：ZSet 记录支付截止时间，定时巡检条件更新并释放座位
- 缓存三件套治理：空值缓存防穿透、分段锁 + 二次确认防击穿、TTL 抖动防雪崩
- 场次开售前定时预热，Elasticsearch 增量同步与评分事件驱动更新
- 冷数据按月批量归档、订单游标分页、低峰期索引整理

---

## 技术栈

### 后端

| 分类 | 技术 |
| --- | --- |
| 语言 / 运行时 | Java 21 |
| 基础框架 | Spring Boot 3.3.4 |
| 微服务 | Spring Cloud 2023.0.3、Spring Cloud Alibaba 2023.0.3.2 |
| 注册发现 | Nacos |
| 网关 | Spring Cloud Gateway |
| 持久层 | MyBatis-Plus 3.5.9、Druid 1.2.28、MySQL Connector/J |
| 数据库 | MySQL 8 |
| 缓存 / 消息 | Redis（String/Hash/ZSet、Lua、Stream） |
| 搜索 | Elasticsearch（Spring Data Elasticsearch） |
| 鉴权 | Hutool JWT（HS256）、JBCrypt |
| 文件 | Spring Integration SMB（CIFS 共享目录） |
| 工具 | Hutool、Lombok |

### 前端

| 分类 | 技术 |
| --- | --- |
| 框架 | Vue 2.6 |
| 路由 | Vue Router 3 |
| UI | Element UI 2.15 |
| 请求 | Axios（请求/响应拦截器 + Token 自动刷新） |
| 构建 | Vue CLI 5 / Babel / ESLint |

---

## 系统架构

```mermaid
flowchart TB
    subgraph Client
        W[Vue Web :8080]
    end

    subgraph Gateway
        G[gateway :80<br/>JWT 验签 + RBAC]
    end

    subgraph Services
        A[auth-service :8083]
        F[film-service :8084]
        S[social-service :8085]
        O[order-service :8087]
    end

    subgraph Middleware
        N[(Nacos :8848)]
        R[(Redis :6379)]
        M[(MySQL :3306)]
        E[(Elasticsearch :9200)]
        FS[(SMB 文件服务器 :445)]
    end

    W -->|/api/**| G
    G -->|/api/auth/**| A
    G -->|/api/film/**| F
    G -->|/api/social/**| S
    G -->|/api/order/**| O
    G -.服务发现.-> N
    A & F & S & O -.注册.-> N
    A & F & S & O --> M
    A & F & S & O --> R
    F --> E
    F --> FS
```

### 服务职责

| 服务 | 端口 | 职责 | 依赖 |
| --- | --- | --- | --- |
| gateway | 80 | 统一入口、路由重写、JWT 验签、角色校验、白名单 | Nacos、Redis、MySQL |
| auth-service | 8083 | 注册、登录、Token 签发/刷新/注销 | MySQL、Redis |
| film-service | 8084 | 影片检索、详情、排片、场次座位图、场次预热、ES 同步 | MySQL、Redis、ES、SMB |
| social-service | 8085 | 评论分页、评论发布、评分事件投递 | MySQL、Redis |
| order-service | 8087 | 预占座、下单、支付、订单查询、超时释放、冷数据归档 | MySQL、Redis |

---

## 核心设计

### 1. 高并发选座不超卖

四层防线：

1. **Lua 原子预占**：`Preemption.lua` 在一次脚本中完成 Key 校验、场次时间窗口判断、余票校验、座位状态校验、锁定座位、扣减余票，并写入支付截止时间；
2. **缓存缺失重建**：脚本返回 `-4/-5/-6` 时，用 Redis 分布式锁收敛重建，其他线程自旋重试，最多 15 秒；
3. **数据库兜底**：`schedule_seat(schedule_id, seat_id)` 唯一索引防止重复落库；
4. **支付条件更新**：订单 `status=0 → 1`、座位 `status=2 → 1`，影响行数不符即回滚。

### 2. 消息异步落库与补偿

```mermaid
flowchart LR
    P[预占成功 XADD] --> Q[(order:queue:)]
    Q --> CW[OrderConsumerWorker<br/>XREADGROUP BLOCK 10s]
    CW --> H[StreamMsgHandler]
    H --> TP[orderThreadPool<br/>4 线程 / 1000 队列]
    TP --> DB[OrderInsertDBImpl<br/>幂等 + 事务落库]
    DB -->|成功| ACK[XACK]
    DB -->|失败| PEND[(Pending)]
    PEND -->|每 2 分钟巡检<br/>XCLAIM 空闲 5 分钟| CP[CompensateWork]
    CP --> H
```

- 读取线程与落库线程池分离，避免慢 SQL 阻塞 Stream 消费；
- 队列满使用 `CallerRunsPolicy` 形成背压，不丢消息；
- 消费端以 `order_num` 做 Redis 幂等，并用数据库唯一索引兜底；
- 失败不 ACK，由补偿任务转移消息所有权后重放。

### 3. 超时未支付自动释放

```mermaid
flowchart LR
    L[Preemption.lua 预占成功] --> Z[ZADD order:status<br/>score = 支付截止时间]
    Z --> T[每 5 分钟巡检]
    T --> Q1{ZRANGEBYSCORE<br/>取出到期订单}
    Q1 --> U[条件更新 status 0 → 2]
    U -->|影响行数=0| R1[已支付/不存在<br/>ZREM 清理]
    U -->|影响行数>0| R2[删除 schedule_seat]
    R2 --> R3[ReleaseSeat.lua<br/>HDEL 座位 + INCRBY 余票 + ZREM]
```

条件更新保证已支付订单不会被误取消，座位与余票在数据库、Redis 两侧同时回补。

### 4. 缓存治理

| 问题 | 方案 |
| --- | --- |
| 穿透 | 空结果短 TTL 缓存 |
| 击穿 | 分段锁 + 二次查缓存 + 自旋等待 |
| 雪崩 | TTL 随机抖动 |
| 热点场次 | 开售前每 5 分钟扫描并 Pipeline 预热 |
| 重建兜底 | Redis 分布式锁 + 查库重建 |

### 5. 网关统一鉴权

- 网关校验 JWT 签名、有效期与 `jti` 黑名单后，向下游注入 `X-User-Id / X-User-Name / X-User-Role`；
- 角色规则按 AntPath 最长匹配，配置在 `application-role-mapper.yaml`；
- 下游服务不重复解析 Token，只信任网关传递的身份头。

---

## 目录结构

```text
merge project/
├── README.md                     # 项目总览（本文件）
├── server/                       # 后端多模块 Maven 工程
│   ├── pom.xml                   # 聚合 POM（Java 21 / Spring Boot 3.3.4）
│   ├── model/                    # 公共模型：Result、业务码、通用 DTO
│   ├── geteway/                  # 网关：路由、JWT 过滤器、角色过滤器
│   ├── services/
│   │   ├── auth-service/         # 认证服务
│   │   ├── fiml-service/         # 影片服务
│   │   ├── social-service/       # 评论服务
│   │   └── order-service/        # 订单服务
│   └── docs/
│       ├── INTERVIEW.md          # 面试讲解文档
│       └── Table Structure/      # MySQL 表结构 SQL
└── web/                          # Vue 2 前端
    ├── vue.config.js             # 开发服务器与 /api 代理
    └── src/                      # 页面、组件、路由、请求封装
```

> 说明：模块目录名 `geteway`、`fiml-service` 为仓库现有拼写，运行配置与包名保持一致，未做重命名。

---

## 快速开始

完整步骤见各目录下的环境搭建文档：

- 后端：[server/README.md](server/README.md)
- 前端：[web/README.md](web/README.md)
- 接口与设计深挖：[server/docs/INTERVIEW.md](server/docs/INTERVIEW.md)

最小启动流程：

```bash
# 1. 准备 MySQL / Redis / Nacos；影片检索还需 Elasticsearch
# 2. 初始化数据库并执行 server/docs/Table Structure 下的建表 SQL
# 3. 构建后端
cd server
mvn clean install -DskipTests

# 4. 依次启动（建议 IDE 直接运行各启动类）
#    gateway -> auth-service -> film-service -> social-service -> order-service

# 5. 启动前端
cd web
npm install
npm run serve        # http://localhost:8080
```

---

## 接口一览

所有请求经网关 `http://localhost:80`，前端统一使用 `/api` 前缀。

### 认证 `/api/auth`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/signUp` | 注册 |
| GET | `/getVerifyCode` | 获取验证码 |
| POST | `/login` | 登录，返回 AccessToken / RefreshToken |
| DELETE | `/logout` | 注销，`jti` 写入黑名单 |
| POST | `/refresh` | 刷新 Token |

### 影片 `/api/film`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/getFilmList?page=` | 影片分页列表（白名单） |
| GET | `/details?id=` | 影片详情 |
| GET | `/filmKeyWord?keyWord=` | 关键词联想 |
| GET | `/searchFilms?q=&page=` | 多字段检索 |
| GET | `/schedule/searchFilms?q=&page=` | 可排片影片检索 |
| GET | `/session/getSession?movieId=` | 场次与座位图 |
| GET | `/admin/schedule/getScheduleds?movieId=` | 排片详情（管理员） |
| POST | `/admin/schedule/addSchedule` | 新增排片（管理员） |
| DELETE | `/admin/schedule/delete?scheduleID=` | 删除排片（管理员） |
| POST | `/admin/addFilm` | 新增影片（管理员） |
| GET | `/admin/schedule/getFilmList?page=` | 可排片影片列表（管理员） |

### 评论 `/api/social`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/getComments?id=&page=` | 评论分页 |
| POST | `/putComment` | 发表评论 / 评分 |

### 订单 `/api/order`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/buy` | 选座下单（预占座 + 异步落库） |
| POST | `/pay` | 支付 |
| POST | `/unpaid` | 待支付订单（游标分页） |
| POST | `/toBeUsed` | 待使用订单 |
| POST | `/history` | 历史订单 |

---

## 数据模型

表结构位于 [server/docs/Table Structure](server/docs/Table%20Structure/anonymous/shadow_archive)。

| 表 | 作用 | 关键约束 |
| --- | --- | --- |
| `user` | 用户 | `username`、`phone` 唯一 |
| `movie` | 影片 | 标题 / 原文标题索引、全文索引 |
| `hall` | 影厅 | `seat_layout` JSON 座位模板 |
| `movie_schedule` | 排片 | `(sale_end_time, status)` 等索引 |
| `schedule_seat` | 座位占用 | `(schedule_id, seat_id)` 唯一 |
| `order_table` | 订单 | `order_num` 唯一、`(status, create_time)` |
| `movie_comment` | 评论评分 | `(user_id, movie_id)` 唯一 |
| `movie_schedule_archive` | 排片归档 | 与热表同构 |
| `order_table_archive` | 订单归档 | 与热表同构 |

Redis Key 设计（场次状态、余票、座位状态、幂等键、订单超时 ZSet、各类缓存）详见 [INTERVIEW.md](server/docs/INTERVIEW.md) 第 8 节。

---

## 文档索引

| 文档 | 内容 |
| --- | --- |
| [README.md](README.md) | 项目总览、功能、架构、接口 |
| [server/README.md](server/README.md) | 后端环境搭建、配置说明、启动与排错 |
| [web/README.md](web/README.md) | 前端环境搭建、代理配置、构建部署 |
| [server/docs/INTERVIEW.md](server/docs/INTERVIEW.md) | 面试讲解：架构、并发、缓存、消息、鉴权、不足与改进 |
| [server/docs/Table Structure](server/docs/Table%20Structure/anonymous/shadow_archive) | MySQL 建表 SQL |

---

## 已知边界与后续规划

- 预占成功与 `XADD` 非原子，极端情况下可能锁座但无订单，规划用本地消息表 / Outbox + 对账补齐；
- 补偿任务暂无最大重试次数与死信队列，计划增加重试计数与人工处理入口；
- 查询类缓存重建使用 JVM 分段锁，多实例下会重复重建（幂等但可收敛），规划统一切换分布式锁；
- 可观测性待完善，计划接入 Prometheus + Grafana、Sentinel 限流与链路追踪；
- 计划补充一键建库脚本与 `docker-compose.yml`，降低复现成本。
