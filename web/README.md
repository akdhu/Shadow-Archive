# Shadow Archive 前端环境搭建与运行指南

> 适用于 `web/` 目录下的 Vue 2 单页应用。本文覆盖依赖安装、开发运行、接口代理、生产构建与常见问题。

---

## 1. 环境要求

| 组件 | 建议版本 | 说明 |
| --- | --- | --- |
| Node.js | 16.x / 18.x LTS | Vue CLI 5 与 webpack 5 的稳定组合 |
| npm | 8.x+ | 随 Node 安装 |
| 后端服务 | 已完成部署 | 前端依赖网关 `http://localhost:80` |

检查版本：

```bash
node -v
npm -v
```

> 不建议使用过新的非 LTS Node 主版本，可能出现依赖编译告警；如遇 `ERR_OSSL_EVP_UNSUPPORTED`，优先切换到 Node 18 LTS。

---

## 2. 安装依赖

在 `web/` 目录执行：

```bash
npm install
```

如果下载缓慢，可切换镜像源：

```bash
npm config set registry https://registry.npmmirror.com
npm install
```

> 仓库包含 `package-lock.json`，建议使用 `npm install` 保持依赖版本一致；如确需完全复现可改用 `npm ci`。

---

## 3. 启动开发服务器

```bash
npm run serve
```

默认行为（见 [vue.config.js](vue.config.js)）：

- 访问地址：`http://localhost:8080`
- 启动后自动打开浏览器
- 所有 `/api` 请求代理到 `http://localhost:80`（网关）

因此启动前端前，请确保后端网关已运行，否则接口会返回 502 / `ECONNREFUSED`。

### 3.1 修改后端地址

如果后端不在本机或网关端口不是 80，修改 [vue.config.js](vue.config.js) 中的代理目标：

```js
devServer: {
  port: 8080,
  open: true,
  proxy: {
    '/api': {
      target: 'http://localhost:80',
      changeOrigin: true
    }
  }
}
```

### 3.2 可用的 npm 脚本

| 命令 | 作用 |
| --- | --- |
| `npm run serve` | 启动开发服务器（热更新） |
| `npm run build` | 生产构建，输出到 `dist/` |
| `npm run lint` | ESLint 检查与自动修复 |

---

## 4. 生产构建与部署

```bash
npm run build
```

产物位于 `web/dist/`，为纯静态文件，可部署到 Nginx、对象存储或任意静态服务器。

由于前端使用 `/api` 相对路径请求，生产环境需要在反向代理层转发到网关。Nginx 示例：

```nginx
server {
    listen 80;
    server_name your-domain.com;

    root /usr/share/nginx/html/shadow-archive;
    index index.html;

    # 单页应用路由回退
    location / {
        try_files $uri $uri/ /index.html;
    }

    # 转发到 Spring Cloud Gateway
    location /api/ {
        proxy_pass http://127.0.0.1:80/api/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header Authorization $http_authorization;
    }
}
```

> 若网关与静态站点部署在同一台机器的 80 端口，需要错开监听端口，避免冲突。

---

## 5. 目录结构

```text
web/
├── public/                     # 静态资源模板
├── src/
│   ├── assets/                 # 图片等资源
│   ├── components/             # 通用组件：头部、分页、选座、欢迎页
│   ├── routeComponents/        # 首页子路由与订单相关组件
│   ├── views/                  # 页面级组件：登录、注册、详情、购票、支付、订单
│   ├── router/
│   │   ├── index.js            # 路由表与登录拦截
│   │   └── request.js          # Axios 封装、Token 注入、401 自动刷新
│   ├── authStore.js            # 登录状态与 Token 本地存储
│   ├── App.vue
│   └── main.js
├── babel.config.js
├── jsconfig.json
├── package.json
└── vue.config.js               # 开发端口与 /api 代理
```

### 5.1 主要路由

| 路径 | 页面 | 是否需要登录 |
| --- | --- | --- |
| `/login` | 登录 | 否 |
| `/signUp` | 注册 | 否 |
| `/` | 首页 / 影片列表 | 否 |
| `/filmDetail/:id` | 影片详情 | 否 |
| `/searchAll` | 搜索结果 | 否 |
| `/purchasePage` | 选座购票 | 是 |
| `/paymentPage` | 支付 | 是 |
| `/order` | 我的订单 | 是 |
| `/filmManagement` | 影片管理 | 是 |
| `/filmSchedule` | 排片管理 | 是 |

路由守卫逻辑见 [src/router/index.js](src/router/index.js)：无 `accessToken` 时跳转登录页。

### 5.2 请求与登录态

- [src/router/request.js](src/router/request.js) 统一设置 `baseURL = '/api'`，请求拦截器自动注入 `Authorization`；
- 响应为 401 且 `businessCode === 40104` 时，用 `refreshToken` 发起刷新，期间后续请求进入队列，刷新成功后带上新 Token 重放；
- 其他 401 提示"登录状态已失效"并跳转登录页；刷新失败会清除本地 Token；
- Token 存储在 `localStorage`，键为 `accessToken`、`refreshToken`。

---

## 6. 常见问题

| 现象 | 原因与处理 |
| --- | --- |
| `npm install` 卡住或失败 | 切换 npm 镜像；删除 `node_modules` 与 `package-lock.json` 后重装 |
| 8080 端口被占用 | 修改 `vue.config.js` 的 `devServer.port`，或结束占用进程 |
| 页面接口 502 / `ECONNREFUSED` | 网关未启动或代理 target 配置错误，确认 `http://localhost:80` 可访问 |
| 所有接口 401 | Token 过期或签名密钥不一致，重新登录；后端检查 gateway 与 auth-service 密钥是否相同 |
| 刷新 Token 后仍 401 | auth-service 刷新接口与签发算法不一致时会失败，需后端统一为 HS256 |
| 页面刷新后 404 | 生产环境未配置 `try_files ... /index.html` |
| 控制台 CORS 报错 | 开发环境应通过 `/api` 代理访问，不要直连后端端口 |
| 构建内存溢出 | 使用 Node 18 LTS，或设置 `NODE_OPTIONS=--max_old_space_size=4096` 后重试 |

---

## 7. 相关文档

- [项目总览](../README.md)
- [后端环境搭建](../server/README.md)
