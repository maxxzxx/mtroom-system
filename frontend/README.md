# 前端项目启动指南

## 技术栈
- Vue 3.4.0 (Composition API)
- Vite 5.0 (构建工具)
- Element Plus 2.5.0 (UI组件库)
- Vue Router 4.2.5 (路由)
- Pinia 2.1.7 (状态管理)
- Axios 1.6.2 (HTTP客户端)

## 环境要求
- Node.js 16+ 
- npm 8+ 或 yarn 1.22+

## 安装步骤

### 1. 进入前端目录
```bash
cd frontend
```

### 2. 安装依赖
```bash
npm install
```

或使用 yarn:
```bash
yarn install
```

### 3. 启动开发服务器
```bash
npm run dev
```

或使用 yarn:
```bash
yarn dev
```

开发服务器将在 http://localhost:5173 启动

### 4. 构建生产版本
```bash
npm run build
```

构建输出在 `dist/` 目录

### 5. 预览生产构建
```bash
npm run preview
```

## 配置说明

### 后端 API 地址配置
在 `vite.config.js` 中配置代理：

```javascript
proxy: {
  '/api': {
    target: 'http://localhost:8080',  // 后端地址
    changeOrigin: true
  }
}
```

### 项目结构
```
frontend/
├── public/              # 静态资源
├── src/
│   ├── api/            # API接口定义
│   │   └── index.js
│   ├── router/         # 路由配置
│   │   └── index.js
│   ├── stores/         # Pinia状态管理
│   │   └── user.js
│   ├── utils/          # 工具函数
│   │   └── request.js  # Axios封装
│   ├── views/          # 页面组件
│   │   ├── Login.vue
│   │   ├── Layout.vue
│   │   ├── Room/       # 会议室管理
│   │   ├── Reservation/# 预约管理
│   │   ├── Approval/   # 审批管理
│   │   ├── Notification/# 通知
│   │   ├── Stats/      # 统计分析
│   │   └── User/       # 用户管理
│   ├── App.vue
│   └── main.js         # 入口文件
├── index.html
├── package.json
└── vite.config.js
```

## 功能模块

### 1. 用户认证
- 登录 (`/login`)
- 注册
- JWT Token 自动刷新

### 2. 会议室管理 (管理员)
- 会议室列表查询
- 创建/编辑/删除会议室
- 会议室状态管理

### 3. 预约管理
- 创建预约 (`/reservation/create`)
- 我的预约 (`/reservation/my-list`)
- 取消预约

### 4. 审批管理 (审批员/管理员)
- 待审批列表 (`/approval/list`)
- 审批通过/拒绝

### 5. 通知中心
- 消息列表 (`/notification/list`)
- 标记已读/全部已读

### 6. 统计分析 (管理员)
- 会议室使用统计 (`/stats/dashboard`)
- 预约趋势分析
- 审批通过率

### 7. 用户管理 (管理员)
- 用户列表 (`/user/list`)
- 用户状态管理

## 角色权限

### USER (普通用户)
- 浏览会议室
- 创建预约
- 查看我的预约
- 接收通知

### APPROVER (审批员)
- USER权限
- 审批预约申请

### ADMIN (管理员)
- 所有权限
- 会议室管理
- 用户管理
- 统计分析

## 开发调试

### 1. 确保后端服务已启动
后端服务应运行在 http://localhost:8080

### 2. 修改代码自动热更新
Vite 支持 HMR (Hot Module Replacement)，修改代码后浏览器自动刷新

### 3. 查看控制台日志
浏览器开发者工具 → Console 查看 API 请求和错误信息

### 4. 网络请求调试
浏览器开发者工具 → Network 查看 API 请求详情

## 常见问题

### Q: 登录后提示401未授权
A: 检查后端是否启动，JWT Token 是否正确配置

### Q: 页面空白或报错
A: 
1. 检查浏览器控制台错误信息
2. 确保 npm install 成功完成
3. 确认 Node.js 版本 >= 16

### Q: API 请求 404
A: 检查 vite.config.js 中的 proxy 配置是否正确

### Q: 跨域问题
A: 使用 Vite 代理配置，不要直接请求后端地址

## 生产部署

### 1. 构建生产版本
```bash
npm run build
```

### 2. 部署 dist 目录
可使用 Nginx、Apache 等 Web 服务器部署

### 3. Nginx 配置示例
```nginx
server {
    listen 80;
    server_name your-domain.com;
    root /path/to/dist;
    index index.html;
    
    location / {
        try_files $uri $uri/ /index.html;
    }
    
    location /api {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

## 默认登录账号

需要从后端数据库初始化脚本中获取，或注册新用户：
- 用户名：通过注册页面创建
- 密码：通过注册页面设置

## 技术支持

如遇问题，请检查：
1. 后端服务是否正常运行
2. 数据库连接是否正常
3. 浏览器控制台错误信息
4. Network 面板 API 响应内容
