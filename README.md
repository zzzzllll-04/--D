# 灵山圣境智慧景区数字人交互系统

> 以千年佛韵为魂，以智能科技为翼 —— 基于 AI 大模型 + 3D 数字人的智慧景区导游交互平台

## 项目简介

本项目是一个面向景区的智慧文旅数字人交互系统，将 **DeepSeek 大语言模型** 与 **VRM 3D 数字人技术** 深度结合，实现会说话、有表情、能互动的虚拟 AI 导游。游客可通过文本或语音与数字人实时对话，获取景点讲解、路线推荐等智能服务；管理员可通过后台管理形象、知识库和数据。

## 功能特性

### 游客端（C 端）

| 功能          | 说明                                                         |
| ------------- | ------------------------------------------------------------ |
| 3D 数字人渲染 | 基于 Three.js + VRM，支持多模型切换、待机呼吸微动作          |
| AI 智能对话   | RAG 检索增强生成，本地知识库优先 + DeepSeek 大模型兜底       |
| 口型语音同步  | 汉字拼音→口型映射，Web Speech API `onboundary` 毫秒级时序 |
| 表情自动切换  | 基于文本情感关键词分析，happy/sad/surprised/angry 五类表情   |
| 声线选择      | 多声线切换，语速/语调/音量参数化配置                         |
| 语音解说开关  | 无障碍键盘操作支持（Tab/Enter/Space）                        |
| 景点浏览      | 景点列表、详情展示、个性化路线推荐                           |

### 管理端（B 端）

| 功能       | 说明                                       |
| ---------- | ------------------------------------------ |
| 数据仪表盘 | ECharts 可视化统计图表                     |
| 形象管理   | VRM 模型上传、朝向/位置/手臂参数可视化校准 |
| 知识库管理 | 文档上传、问答配置                         |
| 汇报管理   | 接收与处理用户反馈                         |

## 技术栈

### 前端

- **Vue 3** (3.4) — Composition API 响应式框架
- **Vite 5** — 开发构建工具，HMR 热更新
- **Three.js** (0.162) — 3D 场景渲染
- **@pixiv/three-vrm** (3.5) — VRM 模型加载与骨骼/表情控制
- **Vue Router 4** — SPA 路由
- **Pinia** — 状态管理
- **Element Plus** — UI 组件库
- **ECharts** — 数据可视化
- **Web Speech API** — 语音合成（TTS）

### 后端

- **Spring Boot 3.2** (Java 17) — RESTful API 框架
- **Spring Data JPA** — 数据持久化（Hibernate）
- **Spring WebSocket** — 实时双向通信
- **MySQL** — 关系型数据库
- **DeepSeek AI** — 大语言模型 API
- **OkHttp** — HTTP 客户端
- **Apache POI** — Excel/Word 文档解析

## 项目结构

```
实验D/
├── client/                          # 前端（Vue3 + Vite）
│   ├── src/
│   │   ├── animations/            # 动画引擎
│   │   │   ├── animationController.js   # 骨骼动画控制器
│   │   │   ├── stateMachine.js          # 行为状态机
│   │   │   ├── motionLibrary.js          # 动作库（待机/说话/表情）
│   │   │   ├── speechSynthesis.js       # TTS语音合成+口型同步
│   │   │   ├── ExpressionSyncController.js  # 表情同步控制器
│   │   │   └── microMotion.js           # 微动作叠加层
│   │   ├── views/
│   │   │   ├── visitor/            # 游客端页面
│   │   │   │   ├── Chat.vue             # 数字人对话（核心）
│   │   │   │   ├── Spots.vue            # 景点列表
│   │   │   │   ├── SpotDetail.vue       # 景点详情
│   │   │   │   ├── Recommend.vue        # 路线推荐
│   │   │   │   └── QA.vue               # 常见问题
│   │   │   └── admin/              # 管理后台
│   │   │       ├── Dashboard.vue        # 数据仪表盘
│   │   │       ├── Avatar.vue           # 形象管理
│   │   │       ├── Knowledge.vue         # 知识库管理
│   │   │       └── Report.vue           # 汇报管理
│   │   ├── components/
│   │   │   └── VoiceSelector.vue        # 声线选择组件
│   │   ├── utils/
│   │   │   └── vrmPoseStandardizer.js  # VRM姿态标准化工具
│   │   ├── api/index.js               # API 请求层
│   │   └── router/index.js           # 路由配置
│   └── public/vrm-models/             # VRM 模型资源
│
├── server/                          # 后端（Spring Boot + Java 17）
│   └── src/main/java/com/lingshan/
│       ├── controller/              # 控制器
│       │   ├── ChatController.java       # 对话接口
│       │   ├── AuthController.java       # 认证接口
│       │   ├── AvatarController.java     # 形象管理接口
│       │   ├── UploadController.java     # 文件上传接口
│       │   └── ...
│       ├── service/                 # 业务服务
│       │   ├── AIChatService.java        # RAG智能对话引擎
│       │   ├── AvatarService.java        # 形象管理服务
│       │   ├── FileUploadService.java    # 文件上传服务
│       │   └── ...
│       ├── entity/                  # 数据实体
│       ├── repository/              # 数据访问层
│       ├── config/                  # 配置（拦截器/CORS/WebSocket）
│       └── ws/ChatWebSocketHandler.java  # WebSocket处理器
│
└── uploads/                         # 上传文件存储
    ├── avatars/                     # VRM 模型文件
    └── knowledge/                   # 知识库文档
```

## 快速开始

### 环境要求

| 依赖     | 版本   |
| -------- | ------ |
| Node.js  | >= 18  |
| Java JDK | 17     |
| Maven    | >= 3.6 |
| MySQL    | >= 8.0 |

### 1. 克隆项目

```bash
git clone <repository-url>
cd 实验D
```

### 2. 配置数据库

创建 MySQL 数据库：

```sql
CREATE DATABASE ai_01 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

修改 [application.yml](server/src/main/resources/application.yml) 中的数据库连接信息：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/ai_01?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8&allowPublicKeyRetrieval=true
    username: root
    password: your_password
```

配置 DeepSeek API Key：

```yaml
app:
  deepseek:
    api-key: your_deepseek_api_key
    api-url: https://api.deepseek.com/v1
    model: deepseek-chat
```

### 3. 启动后端

```bash
cd server
mvn spring-boot:run
```

后端服务启动在 `http://localhost:8088`

### 4. 启动前端

```bash
cd client
npm install
npm run dev
```

前端服务启动在 `http://localhost:5173`

### 5. 访问应用

| 入口       | 地址                              |
| ---------- | --------------------------------- |
| 首页       | http://localhost:5173/            |
| 数字人对话 | http://localhost:5173/chat        |
| 景点浏览   | http://localhost:5173/spots       |
| 管理后台   | http://localhost:5173/admin/login |

**默认管理员密钥**：`admin123456`

## 核心技术架构

### RAG 智能对话引擎

```
用户提问
  │
  ├─→ 本地知识库检索（CommonQA + ScenicSpot）
  │     ├─ 命中 → 直接返回
  │     └─ 未命中 ↓
  ├─→ 缓存查询
  │     ├─ 命中 → 返回缓存答案
  │     └─ 未命中 ↓
  └─→ DeepSeek 大模型生成
        ├─ 返回答案
        ├─ 写入缓存
        └─ 持久化对话记录
```

### 3D 数字人动画系统

```
AnimationController（骨骼动画控制器）
  ├── motionLibrary.js（动作库）
  │     ├── IDLE_BREATHING（待机呼吸）
  │     ├── TALK_GENTLE（平静讲述）
  │     ├── TALK_ENTHUSIASTIC（热情讲述）
  │     └── EMOTE_WELCOME / HAPPY / CURIOUS...
  ├── MicroMotionLayer（微动作叠加）
  └── BehaviorStateMachine（行为状态机）
        ├── IDLE → 待机呼吸 + 眨眼
        ├── TALKING → 口型同步 + 表情切换
        └── THINKING → 思考动画
```

### 口型同步流程

```
文本输入 → 汉字拼音分解 → 拼音→口型(a/i/u/e/o)映射
                                ↓
Web Speech API onboundary 事件（毫秒级时序）
                                ↓
requestAnimationFrame 驱动口型动画帧
```

## API 接口

### 公开接口

| 方法 | 路径                          | 说明             |
| ---- | ----------------------------- | ---------------- |
| GET  | `/api/public/spots`         | 获取景点列表     |
| GET  | `/api/public/spots/{id}`    | 获取景点详情     |
| GET  | `/api/public/qa`            | 获取常见问题     |
| GET  | `/api/public/avatar/active` | 获取当前激活形象 |

### 对话接口

| 方法 | 路径                  | 说明         |
| ---- | --------------------- | ------------ |
| POST | `/api/chat/send`    | 发送对话消息 |
| GET  | `/api/chat/history` | 获取对话历史 |

### 管理接口（需认证）

| 方法 | 路径                         | 说明          |
| ---- | ---------------------------- | ------------- |
| POST | `/api/admin/login`         | 管理员登录    |
| GET  | `/api/admin/avatar`        | 获取形象列表  |
| POST | `/api/admin/avatar`        | 创建形象      |
| POST | `/api/admin/avatar/upload` | 上传 VRM 模型 |
| GET  | `/api/admin/dashboard`     | 获取统计数据  |

## 构建部署

### 前端构建

```bash
cd client
npm run build
```

构建产物输出到 `client/dist/`，可直接部署到 Nginx 或其他静态服务器。

### 后端打包

```bash
cd server
mvn clean package -DskipTests
```

打包产物为 `server/target/smart-scenic-server-1.0.0.jar`。

### Nginx 配置示例

```nginx
server {
    listen 80;
    server_name your-domain.com;

    # 前端静态资源
    location / {
        root /path/to/client/dist;
        try_files $uri $uri/ /index.html;
    }

    # API 代理
    location /api/ {
        proxy_pass http://localhost:8088;
    }

    # 上传文件代理
    location /uploads/ {
        proxy_pass http://localhost:8088;
    }

    # WebSocket 代理
    location /ws/ {
        proxy_pass http://localhost:8088;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
    }
}
```

## 开发说明

### 添加新的 VRM 模型

1. 在后台管理 → 数字人形象管理页面点击"上传形象文件"
2. 上传 `.vrm` 文件
3. 通过朝向角度滑块、手臂校准开关调整姿态
4. 保存配置

### 扩展知识库

1. 在后台管理 → 知识库管理页面
2. 上传 `.docx` 文档或手动添加问答对
3. 系统自动将新知识纳入 RAG 检索范围

### 自定义动画

在 [motionLibrary.js](client/src/animations/motionLibrary.js) 中添加新的动画剪辑：

```javascript
export const CUSTOM_ANIMATION = {
  name: 'custom_animation',
  duration: 2.0,
  loop: false,
  category: 'emote',
  layers: [
    {
      bone: 'head',
      track: [
        { t: 0.0, rx: 0 },
        { t: 0.5, rx: 0.3 },
        { t: 1.0, rx: 0 },
      ],
    },
  ],
}
```

## License

本项目仅供学习和参考使用。
