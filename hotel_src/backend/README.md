# 民宿入住管理系统后端

## 项目简介
这是一个基于 Spring Boot + MyBatis-Plus + MySQL 开发的民宿入住管理系统后端。

## 技术栈
- Spring Boot: Java后端框架
- MyBatis-Plus: ORM框架
- MySQL: 关系型数据库
- Lombok: 简化Java代码
- Spring Boot DevTools: 开发时热更新

## 项目结构
```
backend/
├── src/
│   ├── main/
│   │   ├── java/com/hotel/management/
│   │   │   ├── controller/     # 控制器
│   │   │   ├── entity/         # 实体类
│   │   │   ├── mapper/         # Mapper接口
│   │   │   ├── service/        # 服务接口
│   │   │   │   └── impl/       # 服务实现类
│   │   │   └── HotelManagementApplication.java  # 启动类
│   │   └── resources/
│   │       ├── mapper/         # MyBatis XML文件
│   │       ├── application.yml # 配置文件
│   │       └── static/         # 静态资源
│   └── test/                   # 测试代码
├── pom.xml                     # Maven配置文件
└── README.md                   # 项目说明
```

## 安装与配置

### 环境要求
- JDK 17+
- Maven 3.6+
- MySQL 8.0+

### 配置数据库
1. 创建数据库：`hotel_management`
2. 导入初始化脚本：`init.sql`（位于项目根目录）
3. 修改 `application.yml` 中的数据库配置：
   ```yaml
   spring:
     datasource:
       url: jdbc:mysql://localhost:3306/hotel_management?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai
       username: root
       password: root
   ```

## 启动项目

### 方法一：Maven命令
```bash
# 在项目根目录执行
mvn spring-boot:run
```

### 方法二：IDE运行
直接运行 `HotelManagementApplication.java` 类中的 `main` 方法。

## API接口说明

### 用户相关
- `GET /api/users` - 获取所有用户
- `GET /api/users/{id}` - 根据ID获取用户
- `POST /api/users` - 新增用户
- `PUT /api/users/{id}` - 更新用户
- `DELETE /api/users/{id}` - 删除用户
- `POST /api/users/login` - 用户登录

### 民宿相关
- `GET /api/properties` - 获取所有民宿
- `GET /api/properties/{id}` - 根据ID获取民宿
- `POST /api/properties` - 新增民宿
- `PUT /api/properties/{id}` - 更新民宿
- `DELETE /api/properties/{id}` - 删除民宿

### 订单相关
- `GET /api/orders` - 获取所有订单
- `GET /api/orders/{id}` - 根据ID获取订单
- `POST /api/orders` - 新增订单
- `PUT /api/orders/{id}` - 更新订单
- `DELETE /api/orders/{id}` - 删除订单

## 注意事项
1. 确保数据库服务已经启动
2. 确保数据库连接配置正确
3. 初始管理员账号：admin/admin123