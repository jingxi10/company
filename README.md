# 报单排单计划表系统

一个基于 Vue 3 + Spring Boot + MySQL 的报单排单计划表管理系统。

## 项目概述

本系统用于管理公司的报单和排单计划，主要功能包括公司信息管理、报单计划表展示、提额管理等。

## 技术栈

### 前端
- Vue 3 - 渐进式 JavaScript 框架
- Vite - 新一代前端构建工具
- Element Plus - 基于 Vue 3 的组件库
- Vue Router - 路由管理
- Pinia - 状态管理
- Axios - HTTP 客户端

### 后端
- Spring Boot 3.2.0 - 企业级应用开发框架
- MyBatis Plus 3.5.5 - 持久层框架
- MySQL 8.0+ - 关系型数据库
- Druid 1.2.20 - 数据库连接池
- SpringDoc OpenAPI - API 文档

## 项目结构

```
报单计划表项目/
├── frontend/              # 前端项目
│   ├── src/
│   │   ├── api/          # API 接口
│   │   ├── components/   # 公共组件
│   │   ├── views/        # 页面组件
│   │   ├── router/       # 路由配置
│   │   ├── utils/        # 工具函数
│   │   ├── App.vue       # 根组件
│   │   └── main.js       # 入口文件
│   ├── package.json
│   └── vite.config.js
│
├── backend/              # 后端项目
│   ├── src/
│   │   └── main/
│   │       ├── java/com/example/ordersystem/
│   │       │   ├── controller/    # 控制器
│   │       │   ├── service/       # 服务层
│   │       │   ├── mapper/        # 数据访问
│   │       │   ├── entity/        # 实体类
│   │       │   ├── dto/           # 数据传输对象
│   │       │   ├── vo/            # 视图对象
│   │       │   ├── common/        # 公共类
│   │       │   ├── config/        # 配置类
│   │       │   └── exception/     # 异常处理
│   │       └── resources/
│   │           ├── mapper/        # MyBatis XML
│   │           └── application.yml
│   └── pom.xml
│
├── database/             # 数据库脚本
│   └── database.sql
│
├── xiqiu.md             # 需求文档
└── README.md            # 项目说明

```

## 核心功能

### 0. 用户登录
- 甜美风格的登录页面
- 账号密码登录
- 记住我功能
- 登录状态持久化
- 退出登录

### 1. 公司管理
- 公司信息的增删改查
- 支持按公司名称搜索
- 支持批量删除
- 完整的字段校验

### 2. 报单计划表
- 报单公司列表展示
- 支持按新老用户、利润留存筛选
- 默认按开票量降序排列
- 支持类目、备注、票额、转账限额实时编辑
- 查看公司详细信息

### 3. 提额公司（待开发）
- 功能与报单公司一致

### 4. 排单计划表（待开发）
- 排单规则配置
- 排单状态展示

### 5. 系统设置（待开发）
- 系统参数配置
- 利润留存选项管理

## 快速开始

### 环境要求

- Node.js 16+
- JDK 17+
- Maven 3.6+
- MySQL 8.0+

### 1. 数据库初始化

```bash
# 执行数据库脚本
mysql -u root -p < database/database.sql
```

### 2. 启动后端

```bash
cd backend

# 修改 src/main/resources/application-dev.yml 中的数据库配置

# 启动项目
mvn spring-boot:run
```

后端服务将运行在 http://localhost:8080

访问 Swagger 文档：http://localhost:8080/swagger-ui.html

### 3. 启动前端

```bash
cd frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev
```

前端服务将运行在 http://localhost:5173

## 接口文档

启动后端后，访问以下地址查看完整的 API 文档：

- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **API 文档**: http://localhost:8080/v3/api-docs
- **Druid 监控**: http://localhost:8080/druid/ (admin/admin)

## 主要接口

### 公司管理接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/companies` | GET | 查询公司列表（支持分页、筛选）|
| `/api/companies/{id}` | GET | 查询公司详情 |
| `/api/companies` | POST | 新增公司 |
| `/api/companies/{id}` | PUT | 更新公司 |
| `/api/companies/{id}` | DELETE | 删除公司 |
| `/api/companies/batch` | DELETE | 批量删除 |

### 报单计划表接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/order/companies` | GET | 查询报单公司列表 |
| `/api/order/companies/{id}` | PUT | 更新报单公司字段 |

## 数据库设计

### 公司信息表 (company_invoice_data)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键ID |
| company_name | VARCHAR(50) | 公司名称（唯一）|
| user_type | VARCHAR(20) | 新老用户 |
| invoice_amount | DECIMAL(10,2) | 开票量 |
| profit_retention | VARCHAR(20) | 利润留存 |
| category | VARCHAR(50) | 类目 |
| remark | TEXT | 备注 |
| ticket_amount | DECIMAL(10,2) | 票额（万）|
| transfer_limit | DECIMAL(10,2) | 转账限额（万）|
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |

## 开发规范

### 前端
- 使用 Vue 3 Composition API
- 使用 Element Plus 组件库
- 统一使用 Axios 封装的请求方法
- 组件命名使用 PascalCase

### 后端
- 遵循 RESTful API 设计规范
- 统一的响应格式
- 完善的参数校验
- 全局异常处理

## 构建部署

### 前端构建

```bash
cd frontend
npm run build
```

生成的静态文件位于 `frontend/dist/` 目录

### 后端打包

```bash
cd backend
mvn clean package -P prod
```

生成的 jar 包位于 `backend/target/` 目录

### 运行生产环境

```bash
# 运行后端
java -jar backend/target/order-system-1.0.0.jar --spring.profiles.active=prod

# 使用 Nginx 部署前端静态文件
```

## 开发进度

- [x] 公司管理模块（增删改查）
- [x] 报单公司模块（列表展示 + 实时编辑）
- [ ] 提额公司模块
- [ ] 排单计划表模块
- [ ] 系统设置模块
- [ ] 用户认证授权
- [ ] 操作日志

## 测试

### 后端测试

```bash
cd backend
mvn test
```

### 前端测试

```bash
cd frontend
npm run test
```

## 浏览器支持

- Chrome（推荐）
- Firefox
- Edge
- Safari

## 注意事项

1. 生产环境请修改数据库密码
2. 生产环境请修改 Druid 监控密码
3. 建议开启 HTTPS
4. 定期备份数据库
5. 前端构建后需要配置 Nginx 路由

## 许可证

本项目仅供学习和研究使用。

## 技术支持

如有问题，请联系开发团队。

---

**开发时间**: 2025年
**文档版本**: v1.0.0

