# 民宿入住管理系统前端

## 项目简介
这是一个基于 Electron + Vite + Vue3 开发的民宿入住管理系统前端。

## 技术栈
- Electron: 用于构建桌面应用
- Vite: 前端构建工具
- Vue 3: 前端框架
- Vue Router: 路由管理
- Pinia: 状态管理
- Element Plus: UI组件库
- Axios: HTTP请求库

## 项目结构
```
frontend/
├── electron/          # Electron相关文件
│   ├── main.js        # 主进程
│   └── preload.js     # 预加载脚本
├── src/
│   ├── assets/        # 静态资源
│   ├── components/    # 公共组件
│   ├── views/         # 页面视图
│   ├── router/        # 路由配置
│   ├── store/         # 状态管理
│   ├── api/           # API请求
│   ├── utils/         # 工具函数
│   ├── App.vue        # 根组件
│   └── main.js        # 入口文件
├── public/            # 公共静态资源
├── index.html         # HTML模板
├── package.json       # 项目配置
├── vite.config.js     # Vite配置
└── README.md          # 项目说明
```

## 安装依赖

```bash
# 安装依赖
npm install
```

## 开发环境运行

```bash
# 启动Vite开发服务器
npm run dev

# 启动Electron开发模式（需要先启动Vite服务器）
npm run electron:dev
```

## 构建打包

```bash
# 构建前端项目
npm run build

# 构建Electron应用
npm run electron:build
```

## 注意事项
1. 确保Node.js版本在16.x以上
2. 开发前需要先启动后端服务
3. 后端API地址默认为：http://localhost:8080/api

## 登录账号
- 用户名：admin
- 密码：admin123