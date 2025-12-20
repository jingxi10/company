# 报单排单计划表系统 - 后端

基于 Spring Boot 3 + MyBatis Plus + MySQL 构建的报单排单计划表管理系统后端。

## 技术栈

- Spring Boot 3.2.0 - 企业级应用开发框架
- MyBatis Plus 3.5.5 - 持久层框架
- MySQL 8.0+ - 关系型数据库
- Druid 1.2.20 - 数据库连接池
- SpringDoc OpenAPI 2.3.0 - API文档生成工具
- Lombok - 简化Java代码

## 项目结构

```
backend/
├── src/
│   └── main/
│       ├── java/com/example/ordersystem/
│       │   ├── controller/          # 控制器层
│       │   │   ├── CompanyController.java
│       │   │   └── OrderController.java
│       │   ├── service/             # 服务层
│       │   │   ├── CompanyService.java
│       │   │   └── impl/
│       │   │       └── CompanyServiceImpl.java
│       │   ├── mapper/              # 数据访问层
│       │   │   └── CompanyMapper.java
│       │   ├── entity/              # 实体类
│       │   │   └── Company.java
│       │   ├── dto/                 # 数据传输对象
│       │   │   ├── CompanyDTO.java
│       │   │   └── CompanyUpdateDTO.java
│       │   ├── vo/                  # 视图对象
│       │   │   └── CompanyVO.java
│       │   ├── common/              # 公共类
│       │   │   ├── Result.java
│       │   │   └── PageResult.java
│       │   ├── config/              # 配置类
│       │   │   ├── CorsConfig.java
│       │   │   └── SwaggerConfig.java
│       │   ├── exception/           # 异常处理
│       │   │   └── GlobalExceptionHandler.java
│       │   └── OrderSystemApplication.java
│       └── resources/
│           ├── mapper/              # MyBatis XML
│           │   └── CompanyMapper.xml
│           ├── application.yml      # 主配置文件
│           ├── application-dev.yml  # 开发环境配置
│           └── application-prod.yml # 生产环境配置
├── pom.xml                          # Maven 配置
└── README.md

```

## 核心功能

### 1. 公司管理模块

- **查询公司列表**：支持分页、按公司名称搜索、按新老用户和利润留存筛选
- **查询公司详情**：根据ID查询完整公司信息
- **新增公司**：创建新公司信息，公司名称唯一性校验
- **更新公司**：修改公司信息，支持部分字段更新
- **删除公司**：单个删除或批量删除

### 2. 报单计划表模块

- **报单公司列表**：默认按开票量降序排列
- **筛选功能**：支持按新老用户、利润留存筛选
- **实时编辑**：支持类目、备注、票额、转账限额字段实时更新

### 3. 数据库设计

#### 公司信息表 (company_invoice_data)

| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | BIGINT | 主键ID（自增）|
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

## 快速开始

### 1. 环境准备

- JDK 17+
- Maven 3.6+
- MySQL 8.0+

### 2. 数据库初始化

执行 `database/database.sql` 脚本创建数据库和表：

```bash
mysql -u root -p < database/database.sql
```

### 3. 修改配置

修改 `src/main/resources/application-dev.yml` 中的数据库配置：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/order_system?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: your_password
```

### 4. 启动项目

使用 Maven 启动：

```bash
mvn spring-boot:run
```

或者使用 IDE 运行 `OrderSystemApplication` 类。

### 5. 访问接口文档

启动成功后访问：

- Swagger UI: http://localhost:8080/swagger-ui.html
- API文档: http://localhost:8080/v3/api-docs
- Druid监控: http://localhost:8080/druid/ (admin/admin)

## API 接口

### 公司管理接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/companies` | GET | 查询公司列表 |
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

## 配置说明

### 应用配置

- **端口**：8080
- **数据库连接池**：Druid
- **日志级别**：DEBUG（开发环境）/ INFO（生产环境）

### MyBatis Plus 配置

- **主键策略**：自增（AUTO）
- **驼峰命名转换**：开启
- **SQL日志**：开发环境打印

### Druid 监控

- **访问地址**：http://localhost:8080/druid/
- **用户名**：admin
- **密码**：admin

## 开发规范

### 1. 代码分层

- **Controller**：接收请求，参数校验，调用Service
- **Service**：业务逻辑处理
- **Mapper**：数据访问层
- **Entity**：实体类，对应数据库表
- **DTO**：数据传输对象，用于接收前端参数
- **VO**：视图对象，用于返回前端数据

### 2. 统一响应格式

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {}
}
```

### 3. 分页响应格式

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "list": [],
    "total": 100,
    "page": 1,
    "pageSize": 10,
    "totalPages": 10
  }
}
```

### 4. 异常处理

全局异常处理器统一处理：

- 参数校验异常
- 业务异常
- 系统异常

## 打包部署

### 开发环境

```bash
mvn clean package -P dev
```

### 生产环境

```bash
mvn clean package -P prod
```

生成的jar包位于 `target/order-system-1.0.0.jar`

### 运行

```bash
java -jar order-system-1.0.0.jar --spring.profiles.active=prod
```

## 测试

运行单元测试：

```bash
mvn test
```

## 注意事项

1. 生产环境请修改数据库密码和 Druid 监控密码
2. 建议开启 MySQL 慢查询日志监控性能
3. 定期备份数据库
4. 建议配置日志文件轮转策略

## 后续开发计划

- [ ] 提额公司模块
- [ ] 排单计划表模块
- [ ] 系统设置模块
- [ ] 用户认证授权
- [ ] 操作日志记录
- [ ] 数据导入导出

## 技术支持

如有问题，请联系开发团队。

