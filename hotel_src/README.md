# 🏨 民宿入住管理系统

> 基于 **Electron + Vue3 + Spring Boot + MyBatis-Plus + MySQL** 开发的全功能民宿入住管理平台

## ✨ 项目特色

- 🎨 **莫兰迪紫色调 UI** - 优雅现代的用户界面设计，玻璃态卡片效果
- 🖥️ **跨平台桌面应用** - 支持 Windows、macOS、Linux
- 🔐 **多角色权限管理** - 管理员、房东、普通用户三种角色
- 📅 **智能房态日历** - 价格日历 + 库存日历双重管理
- 🌤️ **热门城市天气** - 城市季节图片 + 实时天气展示
- 📍 **用户位置定位** - 自动获取用户位置并展示附近房源
- 🤖 **AI智能客服** - 基于通义千问，支持预订信息查询和房源咨询
- 🛡️ **AI评论审核** - 基于规则的评论内容风险识别，支持人工复审
- 🔔 **实时通知系统** - 订单状态、评论回复、审核结果等实时推送

---

## 🛠️ 技术栈

### 前端
| 技术 | 说明 |
|------|------|
| Vue 3 | 前端核心框架（Composition API） |
| Vite 5 | 快速构建工具 |
| Element Plus | UI组件库（深度定制主题） |
| Pinia | 状态管理 |
| Vue Router | 路由管理 |
| Axios | HTTP请求 |
| Electron 27 | 桌面应用框架 |

### 后端
| 技术 | 说明 |
|------|------|
| Java 21 | 编程语言 |
| Spring Boot 3.1 | 核心框架 |
| Spring Security 6 | 安全框架 |
| MyBatis-Plus 3.5 | ORM框架 |
| JWT | 身份认证 |
| MySQL 8.0 | 关系型数据库 |
| 阿里云 OSS | 图片存储 |
| 通义千问 | AI大模型（qwen3-max） |

---

## 📁 项目结构

```
hotel2备份2/
├── backend/                    # 后端项目
│   ├── src/main/java/com/hotel/management/
│   │   ├── controller/         # 控制器层（18个）
│   │   ├── service/            # 服务层（14个）
│   │   ├── mapper/             # 数据访问层
│   │   ├── entity/             # 实体类（13个）
│   │   ├── config/             # 配置类
│   │   ├── filter/             # JWT过滤器
│   │   ├── audit/              # 评论审核模块
│   │   ├── client/             # AI客户端
│   │   ├── dto/                # 数据传输对象
│   │   ├── annotation/         # 自定义注解
│   │   ├── aspect/             # AOP切面
│   │   └── utils/              # 工具类
│   ├── src/main/resources/
│   │   ├── mapper/             # MyBatis XML
│   │   └── application.yml     # 配置文件
│   └── pom.xml
│
├── frontend/                   # 前端项目
│   ├── electron/               # Electron配置
│   ├── src/
│   │   ├── api/                # API接口（13个模块）
│   │   ├── components/         # 公共组件（6个）
│   │   ├── views/              # 页面组件（22个）
│   │   ├── router/             # 路由配置
│   │   ├── stores/             # 状态管理
│   │   └── utils/              # 工具函数
│   ├── package.json
│   └── vite.config.js
│
├── init_complete.sql           # 数据库初始化脚本
├── 技术文档.md                 # 详细技术文档
└── README.md                   # 项目说明
```

---

## 🚀 快速开始

### 环境要求

| 环境 | 版本要求 |
|------|----------|
| Node.js | ≥ 16.0 |
| JDK | ≥ 17 |
| MySQL | ≥ 8.0 |
| Maven | ≥ 3.6 |

### 1. 数据库初始化

```sql
-- 创建数据库
CREATE DATABASE hotel_management DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 导入初始化脚本
mysql -u root -p hotel_management < init_complete.sql
```

### 2. 启动后端服务

```bash
cd backend

# 修改数据库配置 src/main/resources/application.yml

# 启动服务
mvn spring-boot:run
```

后端服务运行在：`http://localhost:92/api`

### 3. 启动前端应用

```bash
cd frontend

# 安装依赖
npm install

# 开发模式
npm run dev

# Electron桌面模式
npm run electron:dev
```

前端访问地址：`http://localhost:5173`

---

## 👥 默认账号

| 角色 | 用户名 | 密码 | 说明 |
|------|--------|------|------|
| 管理员 | admin | admin123 | 系统全部权限 |
| 普通用户 | user1 | password123 | 浏览预订权限 |
| 房东 | landlord1 | password123 | 房源管理权限 |

---

## 📦 功能模块

### 用户端功能
- 🏠 浏览民宿房源
- 🔍 搜索筛选（城市、日期、人数、价格）
- ❤️ 收藏房源
- 📝 在线预订
- 💳 模拟支付
- ⭐ 订单评价（多维度评分、图片上传）
- 📋 我的评论管理（修改、删除）
- 👤 个人中心
- 🤖 AI智能客服

### 房东端功能
- 🏡 发布房源
- 📅 价格日历管理
- 📊 房态库存管理
- 📋 订单管理（确认/拒绝）
- 💬 评论回复
- 🔔 实时通知（新评论、评论修改/删除）

### 管理员功能
- 👥 用户管理（启用/禁用）
- 🏢 房源审核（上线/下线）
- 📝 评论审核（AI审核 + 人工复审）
- 📊 数据统计（订单、收入、趋势）
- 🔧 系统监控
- 📜 审计日志

---

## 🛡️ 评论审核系统

### AI自动审核
- 高风险词库（辱骂、威胁等）→ 直接拒绝
- 中低风险词库（涉嫌违规）→ 推送人工复审
- 正常评论 → 自动通过

### 人工复审
- 管理员可查看待审核评论
- 审核通过/拒绝并发送通知给用户
- 完整审核记录追溯

---

## 🔔 通知系统

| 通知类型 | 触发场景 | 接收者 |
|----------|----------|--------|
| NEW_REVIEW | 用户发表新评论 | 房东 |
| REVIEW_UPDATED | 用户修改评论 | 房东 |
| REVIEW_DELETED | 用户删除评论 | 房东 |
| REVIEW_APPROVED | 评论审核通过 | 用户 |
| REVIEW_REJECTED | 评论审核拒绝 | 用户 |
| payment | 订单支付成功 | 房东 |
| cancel | 订单取消 | 房东 |
| refund | 退款申请 | 房东 |

---

## 🎨 界面设计

系统采用 **莫兰迪紫色调** 设计风格：
- 主色调：`#6D6A85` `#928DAB` `#B8A9C9`
- 玻璃态卡片效果（backdrop-filter: blur）
- 渐变按钮设计
- 平滑过渡动画

---

## 📝 开发命令

### 前端
```bash
npm run dev          # 开发模式
npm run build        # 生产构建
npm run electron:dev # Electron开发
npm run electron:build # Electron打包
```

### 后端
```bash
mvn spring-boot:run  # 开发运行
mvn clean package    # 打包
mvn test             # 运行测试
```

---

## 📄 相关文档

- [技术文档.md](./技术文档.md) - 详细的技术架构和API说明
- [init_complete.sql](./init_complete.sql) - 数据库结构和初始数据

---

## 📜 License

MIT License
