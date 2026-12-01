# Shadow Archive 面试讲解文档

> 用途：面试前快速复习、项目介绍话术、深挖问题准备。
> 建议阅读顺序：第 1 节背话术 → 第 3 节记架构 → 第 4/5/6 节吃透并发与缓存 → 第 10 节准备"不足与改进" → 第 11 节自测。

---

## 1. 项目介绍话术

### 1.1 一分钟版本

> Shadow Archive 是一个电影购票系统的后端，采用 Spring Boot 3 + Spring Cloud Alibaba 的微服务架构，拆分为网关、认证、影片、评论、订单五个服务，使用 Nacos 做注册发现，MySQL 存业务数据，Redis 做缓存、分布式锁和消息队列，Elasticsearch 做影片检索。
>
> 项目里我重点做了两件事：一是高并发选座下单，用 Redis + Lua 把"查余票、查座位、锁定座位、扣减库存"合并成一次原子操作，再用 Redis Stream 把落库异步化；二是缓存治理，针对穿透、击穿、雪崩分别做了空值缓存、分段锁重建、TTL 抖动，并对热点场次做定时预热。此外还有网关统一 JWT 鉴权、评分异步聚合回写 ES、按月归档冷数据等。

### 1.2 三分钟版本（按"业务 → 架构 → 难点 → 结果"展开）

1. **业务**：用户浏览影片、选择场次和座位、下单支付、发表评论；管理员维护影片和排片。
2. **架构**：网关统一鉴权与路由，五个服务通过 Nacos 发现，数据层 MySQL + Redis + Elasticsearch 分工。
3. **难点**：
   - 同一个座位在瞬时并发下只能卖给一个人；
   - 影厅座位是典型热点数据，缓存失效瞬间容易被打穿；
   - 下单链路长，数据库写入不能阻塞主流程。
4. **方案**：Redis + Lua 原子预占 → 异步落库 → 支付时数据库条件更新兜底；缓存侧用预热 + 分段锁 + 二次确认 + 随机 TTL；消息侧用 Redis Stream 消费组 + ACK + Pending 补偿。
5. **结果**：提供 25000 线程并发抢座用例，可用于复现验证不超卖；核心查询接口在缓存命中时不再访问 MySQL / ES；订单查询使用游标分页，避免深分页。

---

## 2. 业务闭环

```mermaid
flowchart LR
    A[注册/登录] --> B[浏览影片]
    B --> C[搜索/筛选]
    C --> D[查看详情/评论]
    D --> E[选择场次与座位]
    E --> F[预占座/下单]
    F --> G[支付]
    G --> H[订单列表/历史订单]
    H --> I[发表评论评分]
    I --> J[评分聚合回写 ES]
```

系统按业务边界拆成五个服务：

| 服务 | 职责 | 关键依赖 |
| --- | --- | --- |
| gateway | 统一入口、JWT 验签、RBAC、白名单 | Redis（黑名单）、Nacos |
| auth-service | 注册、登录、Token 签发/刷新/注销 | MySQL、Redis |
| film-service | 影片检索、详情、排片、座位图、预热、同步 | MySQL、Redis、ES、SMB |
| social-service | 评论分页、评论发布、评分事件 | MySQL、Redis Stream |
| order-service | 预占座、下单、支付、订单查询、归档 | MySQL、Redis、Redis Stream |

---

## 3. 架构设计

### 3.1 总体架构

```mermaid
flowchart TB
    subgraph Client
        U[Web / App]
    end

    subgraph Gateway
        G[Spring Cloud Gateway :80<br/>JWT + RBAC]
    end

    subgraph Services
        A[auth-service :8083]
        F[film-service :8084]
        S[social-service :8085]
        O[order-service :8087]
    end

    subgraph Middleware
        N[(Nacos)]
        R[(Redis)]
        M[(MySQL)]
        E[(Elasticsearch)]
        FILES[(SMB 文件服务器)]
    end

    U --> G
    G -->|/api/auth/**| A
    G -->|/api/film/**| F
    G -->|/api/social/**| S
    G -->|/api/order/**| O
    G -.服务发现.-> N
    A & F & S & O -.注册.-> N
    A & F & S & O --> M
    A & F & S & O --> R
    F --> E
    F --> FILES
```

### 3.2 为什么这样拆

- **按业务边界拆**：认证、影片、评论、订单的读写特征与扩容需求不同。影片是读多写少、适合 ES；订单是写多且要求强一致；评论有突发写入与异步聚合。
- **网关统一鉴权**：避免每个服务重复实现 Token 解析与权限判断，网关验签后通过 `X-User-Id / X-User-Name / X-User-Role` 向下游传递身份。
- **MySQL + ES 分工**：MySQL 负责事务与明细数据，ES 负责多字段模糊检索、分页与评分排序；两者通过定时增量 + 事件驱动保持最终一致。
- **Redis 一专多能**：缓存、分布式锁、幂等键、Redis Stream 消息队列，减少中间件种类，适合个人项目成本。

### 3.3 技术选型问答

| 问题 | 回答要点 |
| --- | --- |
| 为什么用 Nacos 不用 Eureka？ | Nacos 同时提供注册发现与配置中心，支持 AP/CP 切换，Spring Cloud Alibaba 生态整合成本低。 |
| 为什么搜索用 ES 不用 MySQL LIKE？ | 需要多字段（片名、原名、演员、导演、类型、年份）组合匹配、相关度排序与分页；`LIKE %x%` 无法走索引，数据量大时性能不可接受。 |
| 为什么消息用 Redis Stream 不用 Kafka/RocketMQ？ | 项目规模下不引入额外中间件，Stream 已具备消费组、ACK、Pending、消息转移能力；不足是缺少死信队列、延迟消息与事务消息，生产环境会考虑 RocketMQ。 |
| 为什么缓存用 Redis 不用本地缓存？ | 多实例需要共享状态；预占座、幂等、分布式锁都要求跨实例一致。Caffeine 可作为一级缓存进一步降低 Redis 压力。 |

---

## 4. 核心场景一：高并发选座下单

### 4.1 要解决的问题

1. **不超卖**：座位数固定，任何并发下同一座位只能成功一次；
2. **防重复下单**：用户连点、网络重试、消息重投都不能产生重复订单；
3. **高性能**：热点场次瞬时 QPS 高，不能把压力全部打到 MySQL 行锁；
4. **可恢复**：缓存丢失、服务重启后，库存与座位状态能重建；
5. **最终一致**：Redis 预占成功与数据库落库之间允许短暂延迟，但不能丢单。

### 4.2 方案对比

| 方案 | 做法 | 问题 |
| --- | --- | --- |
| 数据库悲观锁 | `SELECT ... FOR UPDATE` 锁座位行 | 热点行排队，连接池耗尽，吞吐低 |
| 数据库乐观锁 | `version` 条件更新 | 高冲突下大量失败重试，用户体验差 |
| 分布式锁 | 每个场次/座位加 Redis 锁 | 锁粒度过大或过小都难平衡；多次 Redis 往返，仍需处理锁超时 |
| **Redis + Lua** | 校验与扣减放在一次脚本执行 | 需要处理缓存缺失、集群多 Key、最终一致 |
| 消息队列削峰 | 请求先入队再异步扣减 | 响应变慢，且库存判断仍需原子操作 |

最终选择：**Redis + Lua 做原子预占**，数据库做最终兜底，消息队列做异步落库。

### 4.3 完整链路

```mermaid
sequenceDiagram
    autonumber
    participant U as 用户
    participant O as order-service
    participant R as Redis
    participant DB as MySQL
    participant ST as Redis Stream
    participant C as 消费者

    U->>O: POST /buy {userId, scheduleId, seats}
    O->>R: SETNX order:idem:{user+movie+schedule}
    alt 幂等键已存在
        O-->>U: 409 订单正在处理中
    end
    O->>R: EVAL Preemption.lua
    alt 返回 1
        R-->>O: 预占成功
    else 返回 -4 / -5 / -6
        O->>R: SETNX order:preheat:lock:{scheduleId}
        O->>DB: 查询场次/余座/座位状态
        O->>R: 重建缓存后重试（最多 15 秒）
    else 返回 0 / -1 / -2 / -3
        O-->>U: 冲突/未开售/售罄
    end
    O->>O: 生成订单号
    O->>ST: XADD order:queue: 订单消息
    O-->>U: 返回订单号
    ST->>C: 消费组读取
    C->>DB: 事务插入 schedule_seat + order_table
    C->>ST: ACK
    U->>O: POST /pay
    O->>DB: UPDATE order_table SET status=1 WHERE status=0
    O->>DB: UPDATE schedule_seat SET status=1 WHERE status=2
```

### 4.4 逐层拆解

#### 第一步：场次预热

[PreHeatMission.java](../services/fiml-service/src/main/java/com/akdhu/mvc/service/mission/PreHeatMission.java) 每 5 分钟触发一次 [PreHeatSession.java](../services/fiml-service/src/main/java/com/akdhu/mvc/component/PreHeatSession.java)：

- 查询 `sale_start_time` 落在 `[NOW(), NOW()+5min]` 的场次；
- 用 Pipeline 批量写入两类 Key：
  - `order:session:status:{scheduleId}`：场次状态、开售时间、停售时间；
  - `order:remain:seats:{scheduleId}`：总座位数。
- TTL 设为 `停售时间 - 当前时间 + 60 秒`，场次结束后自动清理。

**设计取舍**：预热只写场次与总座位，不写座位状态。座位状态采用懒加载，只有发生过占用的座位才会出现在 Hash 中，减少内存占用；代价是首次下单可能触发一次座位状态重建。

#### 第二步：幂等校验

```java
long idemKey = orderDTO.getUserId() + orderDTO.getMovieId() + orderDTO.getScheduleId();
redisTemplate.opsForValue().setIfAbsent(
    "order:idem:" + idemKey, scheduleId, 5~10 分钟);
```

- 用 `SET NX EX` 保证只有一个请求进入预占逻辑；
- TTL 加随机值，避免大量订单同时过期；
- 消费端还有一层 `order:idem:db:{orderNum}` 幂等，防止消息重复消费。

#### 第三步：Lua 原子预占

核心脚本 [Preemption.lua](../services/order-service/src/main/resources/Preemption.lua) 在**一次 Redis 命令**中完成：

```lua
-- 1. Key 存在性检查
if redis.call("EXISTS", remain_status_key) == 0 then return -6 end
if redis.call("EXISTS", remain_seat_key)   == 0 then return -5 end
if redis.call("EXISTS", session_status_key)== 0 then return -4 end

-- 2. 场次状态与时间窗口
local status    = redis.call("HGET", session_status_key, "status")
local saleStart = tonumber(redis.call("HGET", session_status_key, "saleStartTime") or 0)
local saleEnd   = tonumber(redis.call("HGET", session_status_key, "saleEndTime") or 0)
if saleStart > 0 and now < saleStart then return -2 end
if saleEnd   > 0 and now > saleEnd   then redis.call("DEL", session_status_key); return -3 end

-- 3. 余票校验
local remain = tonumber(redis.call("GET", remain_seat_key) or 0)
if remain <= 0 or need_count > remain then return 0 end

-- 4. 座位状态校验（懒加载：查得到即已被占用）
local statusList = redis.call("HMGET", remain_status_key, unpack(seatIds))
for i = 1, need_count do
  if statusList[i] ~= false then return -1 end
end

-- 5. 锁定座位 + 扣减余票
for i = 1, need_count do
  redis.call("HSET", remain_status_key, seatIds[i], "2")
end
redis.call("DECRBY", remain_seat_key, need_count)
return 1
```

**为什么不会超卖：**

- Redis 单线程执行命令，Lua 脚本执行期间不会插入其他命令，读到的余票与写回的扣减是一个不可分割的整体；
- 余票判断与 `DECRBY` 之间不存在其他客户端修改的机会；
- 座位判断与 `HSET` 同理，多个请求同时抢同一座位时，只有一个能把 `HMGET` 全部读成 `false`；
- 即使 Redis 状态丢失并重建，数据库 `schedule_seat(schedule_id, seat_id)` 唯一索引仍能防止重复落库。

**返回值与处理：**

| 返回 | 含义 | 处理 |
| --- | --- | --- |
| `1` | 抢座成功 | 生成订单号，进入异步落库 |
| `0` | 余票不足 | 直接返回售罄 |
| `-1` | 座位已被锁定 | 返回冲突，提示换座 |
| `-2` | 未到开售时间 | 返回未开售 |
| `-3` | 已停止售票 | 删除场次 Key，返回停售 |
| `-4` | 场次未预热 | 分布式锁 + 查库重建场次与余座 |
| `-5` | 余座 Key 缺失 | 分布式锁 + `COUNT` 重建余座 |
| `-6` | 座位状态 Key 缺失 | 分布式锁 + 查库重建座位 Hash |

#### 第四步：缓存缺失的兜底重建

当脚本返回 `-4/-5/-6`，说明缓存被删除、过期或尚未初始化。此时：

1. 用 `SET NX EX 300` 抢 `order:preheat:lock:{scheduleId}`；
2. 抢到锁的线程查询数据库并重建缓存；
3. 没抢到锁的线程 `sleep 2s` 后重新执行 Lua；
4. 整个过程最多自旋 15 秒，超时返回"请稍后重试"，避免请求无限堆积；
5. 重建后再次执行 Lua，由脚本重新判断库存与座位。

**为什么用分布式锁而不是本地锁？** 重建涉及数据库查询，多实例同时重建会造成数据库压力；本地锁只能约束单实例，所以用 Redis 锁把重建收敛到一个实例。

**锁释放的安全性**：[Unlock.lua](../services/order-service/src/main/resources/Unlock.lua) 先比较锁的持有者再删除，避免线程 A 的锁过期后被线程 B 获取，A 恢复后误删 B 的锁。

#### 第五步：异步落库

生产者：

```java
orderDTO.setOrderNum(orderNum);
redisTemplate.opsForStream().add("order:queue:", Map.of("orderDTO", json));
```

> 说明：当前仓库中这段投递代码处于注释状态，消费端与补偿逻辑已完整实现；取消注释即可打通闭环。详见第 10 节。

消费者 [OrderHandler.java](../services/order-service/src/main/java/com/akdhu/mvc/component/impl/OrderHandler.java)：

- 启动时创建消费组 `order-group`（已存在则忽略）；
- `OrderConsume` 以 `XREADGROUP BLOCK 10000` 阻塞读取，消息提交给 4 线程、队列 1000 的线程池；
- 处理成功 `XACK`，失败不 ACK，留给补偿线程；
- `Compensate` 扫描 Pending 列表，把空闲超过 5 分钟的消息 `XCLAIM` 给补偿消费者重新处理。

消费者 [OrderInsertDBImpl.java](../services/order-service/src/main/java/com/akdhu/mvc/component/impl/OrderInsertDBImpl.java)：

- 先按 `order_num` 做 Redis 幂等；
- 在同一个数据库事务中插入 `schedule_seat`（状态 2）与 `order_table`；
- 捕获 `DuplicateKeyException`，由唯一索引兜底重复座位/重复订单。

#### 第六步：支付与最终一致性

[OrderServiceImpl#pay](../services/order-service/src/main/java/com/akdhu/mvc/service/impl/OrderServiceImpl.java)：

```sql
-- 订单条件更新：只有待支付才能变成已支付
UPDATE order_table SET status = 1, pay_time = NOW()
WHERE order_num = ? AND status = 0;

-- 座位条件更新：只有锁定状态才能变成已售出
UPDATE schedule_seat SET status = 1
WHERE schedule_id = ? AND seat_id IN (...) AND status = 2;
```

- 订单更新影响行数为 0 → 重复支付，返回 409；
- 座位更新行数少于选座数 → 座位已被别人买走，抛异常回滚整个事务；
- 两次更新在同一数据库事务中，保证订单与座位状态一致；
- Redis 侧的余票在预占时已经扣减，支付阶段不再重复扣减。

### 4.5 正确性分析（面试重点）

**问题：如何保证不超卖？**

四层防线：

1. **Lua 原子性**：余票校验与扣减不可分割；
2. **座位 Hash 原子性**：座位校验与占用不可分割；
3. **数据库唯一索引**：`schedule_seat(schedule_id, seat_id)` 兜底；
4. **支付条件更新**：`status=2` 才能变 `status=1`，防止重复支付。

**问题：如何保证不重复下单？**

1. 请求侧：`SETNX` 幂等键，TTL 5~10 分钟；
2. 消费侧：`order_num` 幂等键，TTL 5 分钟；
3. 数据库：`order_num` 唯一索引；
4. 支付侧：`status=0` 条件更新。

**问题：Redis 预占成功但消息丢了怎么办？**

这是当前方案的**一致性缺口**：预占成功与 `XADD` 不是原子的。如果服务在两者之间崩溃，座位会被锁定但没有订单。生产级方案有两种：

- **本地消息表 / Outbox**：预占成功后先写一条消息记录到数据库，再由投递任务发送，保证"预占成功必有消息"；
- **定时对账**：扫描 Redis 中锁定超过 N 分钟、数据库中不存在的座位，回补余票并释放座位。

**问题：Redis 宕机怎么办？**

- 缓存层可降级为直接查数据库，但预占座必须依赖 Redis；
- 生产环境应使用 Redis Cluster / 哨兵，并开启 AOF；
- 降级策略：Redis 不可用时直接拒绝下单（保护数据库），而不是放行。

### 4.6 并发压测

项目提供 [preeSeatTest.java](../services/order-service/src/test/java/preeSeatTest.java)：

- 25000 个线程，两级 `CountDownLatch` 同时放行；
- 每个线程不同 `userId`、不同座位，共用同一 `scheduleId`；
- 统计成功/失败数、总耗时、QPS、平均/最大延迟。

**面试表述建议（跑过用例后再这样讲）：**

> 我用 CountDownLatch 做过 2.5 万线程的同场次并发抢座，验证了在余票范围内不会超卖，超出部分全部返回冲突或售罄。这个用例主要验证正确性，真实压测会用 JMeter/wrk 控制并发梯度，并观察 Redis CPU、Lua 耗时和数据库连接池。

> 注意：25000 个平台线程本身会带来较大调度与内存开销，属于正确性验证而非标准性能测试。

### 4.7 高频追问

| 追问 | 回答 |
| --- | --- |
| Lua 脚本执行太久会阻塞 Redis 吗？ | 会。脚本只做 O(座位数) 的 Hash 操作，座位数很小；生产上要控制脚本复杂度，避免 `KEYS *`、大 Hash 全量遍历。 |
| Redis Cluster 下这个脚本能跑吗？ | 当前三个 Key 没有相同 hash tag，可能落在不同槽位，Cluster 会报 CROSSSLOT。应改为 `order:{scheduleId}:remain` 这类带 `{scheduleId}` 的 Key，保证同槽。 |
| 为什么不用 `DECR` 而用 `DECRBY`？ | 一次购买多个座位，需要按数量扣减；且扣减前已校验 `need_count <= remain`。 |
| 为什么座位状态用 Hash 不用 Bitmap？ | Bitmap 需要连续座位编号且容量固定；Hash 只存已占用座位，适合座位编号带行列字母、且大量空闲的场景，内存更省。 |
| 预占后用户不支付，座位会一直锁着吗？ | 当前依赖场次 TTL 自然过期，尚未实现超时释放。生产上应增加延迟任务：超时未支付则删除座位 Hash、回补余票、关闭订单。 |
| 多个实例同时重建缓存会怎样？ | Redis 分布式锁保证只有一个实例重建，其他实例自旋重试；重建动作是幂等的（覆盖写 Key），重复执行不会产生错误数据。 |
| 锁的 value 用线程 ID 有什么问题？ | 不同 JVM 的线程 ID 可能重复，极端情况下会误删别人的锁；应改为 UUID + 实例 ID + 请求 ID，或用 Redisson 的看门狗机制。 |
| 幂等键为什么用字符串拼接？ | 简单但有碰撞风险（如 `1+23` 与 `12+3`）；应使用分隔符或哈希，例如 `order:idem:{userId}:{movieId}:{scheduleId}`。 |
| 订单号怎么生成？ | `epochSecond << 16 | userId`，思路是时间戳 + 用户维度；但 userId 位宽较大，实际唯一性依赖数据库唯一索引，生产上建议用雪花 ID 或号段模式。 |
| 支付时 Redis 需要同步吗？ | 不需要再扣库存，预占时已扣；支付只做数据库状态流转。但支付失败/超时后需要补偿 Redis，否则座位永久锁定。 |

---

## 5. 核心场景二：缓存重建与一致性

### 5.1 三类缓存问题与项目中的处理

| 问题 | 现象 | 项目中的处理 | 代码 |
| --- | --- | --- | --- |
| 缓存穿透 | 查询不存在的数据，每次都打到 DB | 空结果缓存 2~3 分钟；登录失败也缓存空值 | [FilmDetailsImpl.java](../services/fiml-service/src/main/java/com/akdhu/mvc/service/movielist/search/getfilm/impl/FilmDetailsImpl.java) |
| 缓存击穿 | 热点 Key 过期瞬间大量请求打 DB | 分段锁 + 二次确认 + 自旋等待 | [ESSearchPaging.java](../services/fiml-service/src/main/java/com/akdhu/mvc/service/movielist/search/paging/impl/ESSearchPaging.java) |
| 缓存雪崩 | 大量 Key 同时过期 | TTL 加 1~9 分钟随机抖动 | 各缓存写入处 |
| 热点预热 | 开售瞬间缓存为空 | 每 5 分钟扫描即将开售场次，Pipeline 预热 | [PreHeatSession.java](../services/fiml-service/src/main/java/com/akdhu/mvc/component/PreHeatSession.java) |
| 重建兜底 | 缓存被误删/过期 | Redis 分布式锁 + 查库重建 + 15 秒自旋 | [OrderServiceImpl.java](../services/order-service/src/main/java/com/akdhu/mvc/service/impl/OrderServiceImpl.java) |

### 5.2 标准读取流程

```mermaid
flowchart TD
    A[接收请求] --> B{查 Redis}
    B -->|命中| C[反序列化返回]
    B -->|未命中| D{尝试获取分段锁}
    D -->|获取成功| E{二次查 Redis}
    E -->|命中| C
    E -->|未命中| F[查 MySQL / ES]
    F --> G[写缓存 + 随机 TTL]
    G --> C
    D -->|获取失败| H[自旋等待并重查 Redis]
    H -->|命中| C
    H -->|超时| I[返回空/降级]
```

**为什么要二次确认？** 线程 A 释放锁之前，线程 B 可能在第一次查缓存时未命中，但 B 拿到锁后 A 已经重建完成，此时 B 再查一次缓存就能直接命中，避免重复查库。

**为什么用分段锁？** 如果整个服务共用一把锁，不同影片/关键字的查询会互相阻塞。`key.hashCode() % 64` 把请求分散到 64 把 `ReentrantLock`，只有哈希冲突的请求才竞争，兼顾了并发度与内存占用。

**为什么还要自旋 15 秒？** `tryLock(2s)` 失败的线程不能直接返回空数据，否则用户会看到"查不到"；让它在 15 秒窗口内反复查缓存，等重建线程写完后直接返回。

### 5.3 锁方案对比

| 方案 | 并发度 | 跨实例 | 适用场景 | 项目中的使用 |
| --- | --- | --- | --- | --- |
| `synchronized` | 低（锁整个方法/对象） | 否 | 单实例简单场景 | 早期方案，已替换 |
| 分段锁 Striped Lock | 中（按 key 哈希分散） | 否 | 单实例热点 key 重建 | 影片详情、搜索分页、评论分页 |
| Redis 分布式锁 | 中 | 是 | 多实例重建、定时任务、归档 | 场次重建、数据同步、归档 |
| Redisson 看门狗 | 中 | 是 | 需要自动续期的长任务 | 尚未引入 |

**项目现状与取舍**：查询类的缓存重建使用 JVM 分段锁，部署单实例时性能最好；但多实例部署时，每个实例都会重建一次，属于"重复但幂等"的操作，可以接受。如果要求严格收敛，应统一切换为 Redis 分布式锁。

### 5.4 缓存一致性策略

项目整体采用 **Cache-Aside（旁路缓存）**：

- **读**：先读缓存，未命中查库并回填；
- **写**：先写数据库，再删除缓存（当前实现多为依赖短 TTL 过期，未显式删除）。

**这套策略的边界：**

- 评论发布后没有删除评论分页缓存，最多 stale 5~9 分钟；
- 新增影片后没有删除影片列表缓存，最多 stale 10 分钟；
- 下单/支付后没有删除用户订单列表缓存，最多 stale 2~10 分钟；
- 这类数据是"读多写少、短时间不一致可接受"，所以用 TTL 兜底；如果业务要求强一致，应改为"更新 DB 后删除缓存 + 延迟双删 + 订阅 binlog 补偿"。

**为什么是删除缓存而不是更新缓存？**

- 更新缓存需要保证多个缓存 Key（列表、详情、分页）同时更新，成本高；
- 并发写时更新缓存可能写入旧值（A 写 DB 后暂停，B 写 DB 并更新缓存，A 再更新缓存覆盖为旧值）；
- 删除缓存更简单，下次读自然回源。

### 5.5 ES 与 MySQL 的同步

两条链路：

1. **全量/增量同步**：[FilmSynchorizes.java](../services/fiml-service/src/main/java/com/akdhu/mvc/service/mission/FilmSynchorizes.java) 每小时执行，按 `update_time > lastSyncTime` 查 MySQL，`bulk` 写入 ES，`lastSyncTime` 存 Redis；用 Redis 锁防止多实例重复同步。
2. **评分事件同步**：[FilmRateConsumer.java](../services/fiml-service/src/main/java/com/akdhu/mvc/component/FilmRateConsumer.java) 消费 Redis Stream `movie-rate-event-queue`，按 `movieId` 聚合平均分与评分人数，局部更新 ES 文档的 `rating` 与 `rate_count`。

**一致性级别**：最终一致。MySQL 是事实来源，ES 是检索副本；允许秒级到分钟级延迟。生产上可用 Canal/Debezium 订阅 binlog 替代定时扫描，降低延迟并避免漏同步。

### 5.6 高频追问

| 追问 | 回答 |
| --- | --- |
| 为什么不用 `@Cacheable`？ | 需要自定义空值 TTL、随机抖动、分段锁、ES 查询与分页结构，手写更可控；Spring Cache 抽象适合简单 KV。 |
| TTL 抖动解决什么问题？ | 避免同一批缓存同时过期，把数据库压力摊平；抖动范围要结合业务容忍度。 |
| 空值缓存会不会占内存？ | 会，所以空值 TTL 设为 2~3 分钟，比正常数据短；还可加布隆过滤器前置拦截。 |
| 布隆过滤器为什么没用？ | 影片 ID 是数值型且数据量可控，空值缓存已足够；布隆过滤器更适合海量 ID 且允许误判的场景。 |
| 缓存和数据库不一致的窗口有多大？ | 当前依赖 TTL，最大为缓存 TTL；对评论、列表这类数据可接受，对库存则不能依赖缓存一致性，必须用 Lua 原子操作。 |
| 分段锁的哈希冲突怎么办？ | 冲突只会降低并发度，不影响正确性；锁数量 64/128 是并发度与内存的折中。 |
| 多实例下本地锁失效怎么办？ | 要么接受重复重建（幂等），要么换 Redis 分布式锁；项目里订单重建已经用 Redis 锁。 |

---

## 6. 核心场景三：Redis Stream 异步削峰

### 6.1 为什么用 Redis Stream

| 方案 | 消费组 | ACK | 消息回溯 | 阻塞读 | 适用性 |
| --- | --- | --- | --- | --- | --- |
| List（LPUSH/BRPOP） | 否 | 否 | 否 | 是 | 简单队列，消息取出即丢 |
| Pub/Sub | 否 | 否 | 否 | 否 | 在线广播，断线丢消息 |
| **Stream** | **是** | **是** | **是** | **是** | 需要可靠消费的项目内队列 |
| Kafka/RocketMQ | 是 | 是 | 是 | 是 | 大规模、事务消息、延迟消息 |

项目选择 Stream 的核心理由：**不引入额外中间件，同时具备消费组、ACK、Pending 与消息转移能力**，足以支撑个人项目的异步落库。

### 6.2 消费组模型

```mermaid
flowchart LR
    P[生产者 XADD] --> Q[(order:queue:)]
    Q --> G1[order-group]
    G1 --> C1[order-consumer-A]
    G1 --> C2[order-consumer-B]
    C1 -->|成功| ACK[XACK]
    C2 -->|失败/宕机| PEND[(Pending List)]
    PEND -->|XCLAIM 超过5分钟| CC[order-convert-consumer]
    CC -->|重试成功| ACK
```

**关键点：**

- 同一消费组内，一条消息只会被一个消费者读取，天然支持多实例水平扩展；
- `XACK` 之前消息留在 Pending 列表，消费者宕机后可由其他消费者 `XCLAIM` 接管；
- 消费逻辑必须幂等，因为 Stream 是 **at-least-once** 语义。

### 6.3 可靠性设计

1. **消费幂等**：`order:idem:db:{orderNum}` + 数据库唯一索引；
2. **线程池隔离**：4 个消费线程 + 有界队列 1000 + `CallerRunsPolicy`，队列满时由消费线程自己执行，形成背压而不是丢消息；
3. **补偿巡检**：定期扫描 Pending，转移超时消息；
4. **失败不 ACK**：处理异常时保留消息，等待下次补偿；
5. **消费者命名**：`order-consumer-{instanceHash}`，便于区分实例。

### 6.4 高频追问

| 追问 | 回答 |
| --- | --- |
| 消息会重复吗？ | 会。at-least-once + 补偿重试都会导致重复，所以消费端必须幂等。 |
| 消息会丢吗？ | 消费者未 ACK 不会丢；但生产者在预占成功后、XADD 之前宕机会丢，这是需要 Outbox/对账解决的缺口。 |
| 消息积压怎么办？ | 先看消费线程是否被慢 SQL 拖住；可水平扩容消费者（同组）、提高线程池、批量处理；Stream 内存有限，积压严重会改用 Kafka。 |
| 为什么不用 `@Async` 直接异步落库？ | 进程内异步没有持久化，服务重启会丢任务；Stream 有持久化、ACK 与补偿。 |
| 为什么队列满用 CallerRunsPolicy？ | 让消费线程自己执行，降低读取速度，形成背压；`AbortPolicy` 会丢消息，`DiscardPolicy` 会静默丢消息。 |
| 补偿线程真的在跑吗？ | 当前实现存在一个缺陷：`Compensate` 是 `new` 出来的内部类，不是 Spring Bean，`@Scheduled` 不会生效，补偿只在启动时执行一次。应把定时方法移到 `OrderHandler` 上或注册为 Bean。 |

---

## 7. 认证与鉴权

### 7.1 设计

- **AccessToken**：HS256 签名，1 小时过期，载荷含 `userId / userName / role / jti`；
- **RefreshToken**：3 天有效，存 Redis `user:token:{userName}`，刷新时轮换；
- **注销**：把 `jti` 写入 `user:jti:{jti}` 黑名单，TTL 为 AccessToken 剩余时间；
- **密码**：BCrypt 加盐哈希；
- **网关**：
  - `JwtAuthenticationGlobalFilter`（Order=0）：白名单 → 取 Header → 剥 Bearer → 验签 → 黑名单 → 过期校验 → 注入用户头；
  - `RoleAuthGlobalFilter`（Order=1）：AntPath 最长匹配 → 比较 `X-User-Role` → 放行/拒绝。

### 7.2 为什么这样设计

- **无状态**：服务不保存 Session，天然支持水平扩容；
- **网关统一处理**：下游服务只读 Header，减少重复代码；
- **黑名单解决注销**：纯 JWT 无法主动失效，用短 TTL 黑名单兼顾性能与安全；
- **Refresh 轮换**：旧 RefreshToken 使用后立即删除，降低泄露风险。

### 7.3 追问

| 追问 | 回答 |
| --- | --- |
| JWT 和 Session 怎么选？ | 多实例、无状态、跨端优先 JWT；需要强会话控制、单点踢人优先 Session/Redis。 |
| JWT 泄露怎么办？ | 短 AccessToken + Refresh 轮换 + jti 黑名单 + HTTPS；严重时全量吊销用户 Token。 |
| 网关被绕过怎么办？ | 服务部署在内网，只暴露网关；服务间可用 mTLS 或内部签名。 |
| 角色权限写死在 YAML 合理吗？ | 个人项目够用；生产应存数据库/配置中心，支持动态刷新与细粒度资源权限。 |
| 为什么用 `X-User-Id` 而不是再解析一次 Token？ | 避免下游重复验签，网关是唯一可信入口；前提是下游不可被外部直接访问。 |

---

## 8. 数据模型与 Key 设计

### 8.1 核心表

| 表 | 作用 | 关键字段/索引 |
| --- | --- | --- |
| `user` | 用户 | `username` 唯一 |
| `movie` | 影片 | `update_time`（增量同步） |
| `hall` | 影厅 | `seat_layout` JSON 座位模板 |
| `movie_schedule` | 排片 | `(movie_id, sale_end_time)`、`(sale_end_time, status)` |
| `schedule_seat` | 座位占用 | `(schedule_id, seat_id)` 唯一 |
| `order_table` | 订单 | `order_num` 唯一、`(user_id, id)` |
| `movie_comment` | 评论 | `(movie_id, user_id)` 唯一 |
| `*_archive` | 冷数据 | 与热表同构 |

### 8.2 Redis Key 一览

| Key | 类型 | 作用 | TTL |
| --- | --- | --- | --- |
| `order:session:status:{id}` | Hash | 场次状态/开售/停售时间 | 停售 + 60s |
| `order:remain:seats:{id}` | String | 余票数 | 停售 + 60s |
| `order:remain:status:{id}` | Hash | 座位状态（只存已占用） | 当前未设置（待优化） |
| `order:preheat:lock:{id}` | String | 缓存重建分布式锁 | 5 min |
| `order:idem:{user+movie+schedule}` | String | 请求幂等 | 5~10 min |
| `order:idem:db:{orderNum}` | String | 消费幂等 | 5 min |
| `order:queue:` | Stream | 订单消息 | 持久化 |
| `order:get:{status}:{userId}` | String | 订单列表缓存 | 2~10 min |
| `details:{movieId}` | String | 影片详情 | 5 min + 抖动 |
| `search:result:{kw}:{from}:` | String | 搜索结果分页 | 10 min + 抖动 |
| `schedule:get-list:{movieId}` | String | 排片列表 | 1~5 min |
| `session:get:{movieId}` | String | 场次座位图 | 3~7 min |
| `social-service:comment:{id}:{page}` | String | 评论分页 | 3~9 min |
| `user:token:{userName}` | String | RefreshToken | 3 天 |
| `user:jti:{jti}` | String | AccessToken 黑名单 | 剩余有效期 |
| `film:last:sync:time:` | String | ES 增量同步水位 | 永久 |
| `movie-rate-event-queue` | Stream | 评分事件 | 持久化 |

**Key 设计原则：**

- 统一前缀区分业务域（`order:`、`film:`、`user:`）；
- 把查询条件拼进 Key，保证缓存粒度与查询一致；
- 热点 Key 加随机 TTL，避免同时失效；
- 集群环境应使用 hash tag（`{scheduleId}`）保证多 Key 同槽。

---

## 9. 工程化亮点

1. **统一响应**：`Result<T>` 封装状态、成功标识与业务数据，Controller 直接映射 HTTP 状态；
2. **全局异常**：`BusinessException` + `GlobalExceptionHandler` 输出 `businessCode + msg`；
3. **业务码规范**：`BusinessCodeConstant` 统一 40001/40101/40901 等业务码；
4. **类型处理器**：`DBJsonTypeHandler`、`DBSeatLayoutSerialize` 把 JSON 列映射为对象/集合；
5. **游标分页**：订单列表用 `id < nextCursor ORDER BY id DESC LIMIT 10`，避免 `OFFSET` 深分页；
6. **批量归档**：500 条一批、先归档再按主键删除，避免大事务锁表；
7. **索引整理**：低峰期 `OPTIMIZE TABLE` 回收碎片；
8. **定时任务分布式锁**：同步、状态流转、归档均加 Redis 锁，避免多实例重复执行。

---

## 10. 当前实现边界与改进路线（面试加分项）

> 面试官问"这个项目有什么不足"时，不要空泛地说"并发不够"，直接给出可定位、可落地的点。

| # | 现状 | 风险 | 改进方案 |
| --- | --- | --- | --- |
| 1 | `placeAndOrder` 中订单投递 Stream 的代码被注释 | `/buy` 无法完成落库闭环 | 打开投递；用 Outbox 或本地消息表保证"预占成功必有消息" |
| 2 | 预占后无超时释放 | 未支付订单永久占座，余票虚减 | 延迟消息/定时扫描：超时删除座位 Hash、回补余票、关闭订单 |
| 3 | 幂等键在预占失败时未删除 | 用户失败后需等待 5~10 分钟才能重试 | 失败分支主动 `DEL`，或缩短 TTL |
| 4 | 幂等键字符串拼接 | 存在键碰撞可能 | 改为 `order:idem:{userId}:{movieId}:{scheduleId}` |
| 5 | 订单号 `时间戳<<16 | userId` | userId 位宽过大，唯一性依赖索引 | 改用雪花 ID / 号段 / Redis 自增 |
| 6 | 本地分段锁 | 多实例重复重建 | 统一用 Redis/Redisson 分布式锁 |
| 7 | `order:remain:status` 未设置 TTL | 场次结束后残留 | 与场次 TTL 对齐，或定时清理 |
| 8 | `Compensate` 不是 Spring Bean | `@Scheduled` 不生效，补偿只跑一次 | 把定时方法放到 `OrderHandler` 或注册 Bean |
| 9 | 归档方法整体 `@Transactional` | 分批失去意义，长事务 | 去掉方法级事务，按批提交 |
| 10 | 刷新接口验签算法不一致 | 签发 HS256，刷新用 HmacMD5 校验，刷新必失败 | 统一为 HmacSHA256 |
| 11 | 订单价格来自客户端 `totalPrice` | 存在篡改风险 | 服务端按场次价格 × 座位数重算 |
| 12 | 缺少监控/限流/链路追踪 | 生产可观测性不足 | Micrometer + Prometheus + Grafana；Sentinel 限流；SkyWalking |
| 13 | 无建表 SQL 与容器编排 | 复现成本高 | 补充 `docs/schema.sql`、`docker-compose.yml` |

**回答话术示例：**

> 这个项目我最清楚的一个缺口是"预占成功到消息投递"之间不是原子的。如果进程在这中间挂掉，Redis 会锁座但没有订单。我的改进方案是本地消息表：预占成功后先在订单库写一条待投递记录，再由定时任务投递并更新状态；同时加一个对账任务扫描 Redis 锁定超时但数据库无订单的座位，做回补。这样就把"缓存预占 + 异步落库"的最终一致性补完整了。

---

## 11. 高频面试题速答

**Q1：你这个项目最大的难点是什么？**
A：高并发选座的一致性与性能平衡。最终用 Redis + Lua 做原子预占，数据库唯一索引与支付条件更新做兜底，再用 Stream 异步落库，避免同步写库成为瓶颈。

**Q2：为什么 Lua 能保证原子性？**
A：Redis 执行命令是单线程的，Lua 脚本作为一个整体执行，期间不会插入其他客户端的命令，所以脚本内的读-判断-写不会被并发打断。

**Q3：Redis 挂了怎么办？**
A：缓存可降级查库，但预占不可用。下单入口直接拒绝，保护数据库；基础设施上用 Cluster/哨兵 + AOF，并做故障演练。

**Q4：如何防止缓存穿透？**
A：空结果写短 TTL（2~3 分钟），登录失败也缓存空值；数据量特别大时前置布隆过滤器。

**Q5：如何防止缓存击穿？**
A：热点 Key 用分段锁 + 二次确认 + 自旋等待；开售场次提前预热；必要时用逻辑过期 + 异步重建。

**Q6：如何防止缓存雪崩？**
A：TTL 加随机抖动，避免同时过期；Redis 集群与熔断降级；数据库限流。

**Q7：缓存和数据库如何保持一致？**
A：采用 Cache-Aside，读多写少场景靠短 TTL 兜底；强一致要求下用"更新 DB + 删除缓存 + 延迟双删 + binlog 补偿"。

**Q8：消息重复消费怎么处理？**
A：消费端幂等。项目里用 `order_num` 的 Redis SETNX + 数据库唯一索引双重兜底。

**Q9：消息丢失怎么处理？**
A：消费端未 ACK 会留在 Pending，可 `XCLAIM` 重试；生产端与预占之间的缺口用本地消息表/Outbox 解决。

**Q10：为什么用 Redis Stream 不用 Kafka？**
A：项目规模不需要额外中间件；Stream 已满足消费组、ACK、Pending。规模变大、需要事务消息/延迟消息/死信队列时再迁移。

**Q11：分布式锁怎么实现？**
A：`SET key value NX EX` 加锁，Lua 比较 value 后删除释放；value 用 UUID 避免误删；长任务用看门狗续期（项目目前是固定 5 分钟）。

**Q12：为什么座位状态用 Hash？**
A：只存已占用座位，空闲座位不占内存；Bitmap 适合编号连续且容量固定的场景，Hash 更灵活。

**Q13：订单列表为什么用游标分页？**
A：`OFFSET` 越翻越慢且数据变动会重复/漏项；游标用上一页最后一条 ID 作为条件，稳定且能走索引。

**Q14：归档怎么做？**
A：按月把冷数据搬到归档表，500 条一批、先插入归档再按主键删除，避免大事务和锁表；低峰期 `OPTIMIZE TABLE`。

**Q15：JWT 怎么注销？**
A：把 `jti` 写入 Redis 黑名单，TTL 设为 Token 剩余有效期；网关验签后查黑名单。RefreshToken 同时从 Redis 删除。

**Q16：如果让你重构，你会先做什么？**
A：先补齐"预占—投递—落库"的一致性闭环（Outbox + 对账），再加超时未支付释放；然后把本地锁统一为分布式锁，最后补监控与压测基线。

---

## 12. 简历写法参考

> 按"做了什么 + 用了什么 + 解决了什么 + 结果"写，数字按真实情况替换。

- 基于 Spring Boot 3 + Spring Cloud Alibaba 搭建电影购票微服务后端，拆分网关、认证、影片、评论、订单五个服务，使用 Nacos 注册发现与 Gateway 统一 JWT/RBAC 鉴权。
- 设计 Redis + Lua 原子预占座方案，将余票校验、座位占用、库存扣减合并为单次脚本执行，配合数据库唯一索引与支付条件更新，解决同场次并发超卖与重复下单问题，并用 2.5 万线程压测验证。
- 设计多级缓存治理方案：空值缓存防穿透、分段锁 + 二次确认防击穿、TTL 抖动防雪崩，热点场次提前预热；使用 Redis Stream 消费组 + ACK + Pending 补偿实现下单异步落库，主链路响应与数据库写入解耦。

---

## 13. 白板演示顺序（5 分钟）

1. 画五个服务 + 网关 + 三个存储，讲清请求怎么走；
2. 画下单时序：幂等 → Lua → 重建 → Stream → 落库 → 支付；
3. 展开 Lua 的三个 Key 与返回码，强调原子性；
4. 讲四层防超卖：Lua、座位 Hash、唯一索引、支付条件更新；
5. 讲缓存三件套与预热；
6. 主动说一个不足（Outbox/超时释放），再给改进方案。

> 面试时"主动暴露边界 + 给出方案"通常比"声称完美"更加分。
