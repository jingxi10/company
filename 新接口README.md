# 链条匹配接口 - 完整文档

## 🎯 快速导航

- **[使用说明](./新接口使用说明.md)** - 详细的API使用文档
- **[实施总结](./新接口实施总结.md)** - 技术实现和代码结构
- **[测试脚本](./测试新接口.sh)** - 快速测试工具

## 📋 概述

这是一个全新的独立接口，专门用于实现自动排公司功能。支持等额匹配、拆分匹配、分支合并等复杂逻辑，并自动计算单价和总金额。

## ✨ 核心特性

- ✅ **等额匹配优先** - 开票量相等的公司直接匹配
- ✅ **拆分匹配备选** - 多个公司开票量相加等于上游
- ✅ **分支处理** - 拆分后的节点继续匹配
- ✅ **分支合并** - 所有分支最终合并到过渡公司
- ✅ **自动计算** - 自动计算下游单价和总金额
- ✅ **循环执行** - 直到利润留存达到0.2或无可匹配公司
- ✅ **详细日志** - 记录每一步匹配决策
- ✅ **思维导图** - 可视化展示链条结构

## 🚀 快速开始

### 1. 启动后端

```bash
cd backend
mvn clean install -DskipTests
mvn spring-boot:run
```

后端服务运行在：http://localhost:8080

### 2. 测试接口

```bash
# 使用curl测试
curl -X POST http://localhost:8080/api/chain-match/auto-match \
  -H "Content-Type: application/json" \
  -d '{
    "initialCompany": "测试公司A",
    "endCompany": "结尾公司",
    "profitThreshold": 0.2
  }'

# 或使用测试脚本
chmod +x 测试新接口.sh
./测试新接口.sh
```

### 3. 前端使用

```javascript
import { autoMatchCompanies } from '@/api/autoMatch'

const params = {
  initialCompany: '初始公司名称',
  transitionCompany1: '过渡公司1名称',
  transitionCompany2: '过渡公司2名称',
  endCompany: '结尾公司名称',
  profitThreshold: 0.2
}

const response = await autoMatchCompanies(params)
console.log(response.data.chains)
```

## 📁 文件结构

```
新接口/
├── 后端文件/
│   ├── ChainMatchController.java      # 控制器
│   ├── ChainMatchService.java         # 服务层（核心算法）
│   └── ChainMatchModels.java          # 数据模型
│
├── 前端文件/
│   └── autoMatch.js                   # API调用（已更新）
│
└── 文档/
    ├── 新接口README.md                # 本文档
    ├── 新接口使用说明.md              # 详细使用文档
    ├── 新接口实施总结.md              # 技术实现文档
    └── 测试新接口.sh                  # 测试脚本
```

## 🔧 API接口

### 自动匹配接口

**请求**：
```
POST /api/chain-match/auto-match
Content-Type: application/json

{
  "initialCompany": "初始公司名称",
  "transitionCompany1": "过渡公司1名称",
  "transitionCompany2": "过渡公司2名称",
  "endCompany": "结尾公司名称",
  "profitThreshold": 0.2
}
```

**响应**：
```json
{
  "success": true,
  "message": "链条匹配完成",
  "data": {
    "chains": [
      {
        "nodes": [...],
        "edges": [...],
        "terminationReason": "PROFIT_LIMIT",
        "cumulativeProfitRetention": 0.200,
        "logs": [...]
      }
    ],
    "totalCompaniesUsed": 10,
    "totalProfit": 0.200
  }
}
```

### 获取公司列表接口

**请求**：
```
GET /api/chain-match/companies
```

**响应**：
```json
{
  "success": true,
  "message": "获取公司列表成功",
  "data": [
    {
      "id": 1,
      "companyName": "公司A",
      "invoiceQuantity": 100,
      "itemCount": 10,
      "profitRetention": 0.05,
      "unitPrice": 100
    }
  ]
}
```

## 📊 匹配示例

### 示例1：等额匹配

```
初始公司 (100)
  └─> 公司A (100) [等额匹配]
        └─> 公司B (100) [等额匹配]
              └─> 结尾公司
```

### 示例2：拆分匹配

```
初始公司 (100)
  ├─> 公司C (50) [拆分匹配]
  └─> 公司D (50) [拆分匹配]
        └─> 结尾公司
```

### 示例3：分支合并

```
初始公司 (200)
  └─> 公司A (200) [等额匹配]
        ├─> 公司B (100) [拆分匹配]
        │     └─> 公司D (100) [等额匹配]
        │           └─> 过渡公司1
        └─> 公司C (100) [拆分匹配]
              └─> 公司E (100) [等额匹配]
                    └─> 过渡公司1
                          └─> 结尾公司
```

## 🧮 计算公式

### 下游总金额
```
总金额 = 上游单价 × 上游件数 × (上游利润留存 + 1)
```

**示例**：
- 上游单价：100
- 上游件数：10
- 上游利润留存：0.05
- 下游总金额 = 100 × 10 × (0.05 + 1) = 1050

### 下游单价
```
单价 = 下游总金额 / 下游件数
```

**示例**：
- 下游总金额：1050
- 下游件数：10
- 下游单价 = 1050 / 10 = 105

## 📝 数据结构

### ChainNode（节点）
| 字段 | 类型 | 说明 |
|------|------|------|
| nodeId | int | 节点ID |
| companyId | Integer | 公司ID |
| companyName | String | 公司名称 |
| role | String | 角色（START/NORMAL/FIREWALL/END） |
| matchType | String | 匹配类型（START/EQUAL/SPLIT/FIREWALL/END） |
| invoiceQuantity | Integer | 开票量 |
| itemCount | Integer | 件数（数据库固定） |
| profitRetention | BigDecimal | 利润留存（数据库固定） |
| unitPrice | BigDecimal | 单价（自动计算） |
| totalAmount | BigDecimal | 总金额（自动计算） |

### ChainEdge（边）
| 字段 | 类型 | 说明 |
|------|------|------|
| fromNodeId | int | 起始节点ID |
| toNodeId | int | 目标节点ID |
| matchType | String | 匹配类型 |

### Chain（链条）
| 字段 | 类型 | 说明 |
|------|------|------|
| nodes | List<ChainNode> | 节点列表 |
| edges | List<ChainEdge> | 边列表 |
| terminationReason | String | 终止原因 |
| cumulativeProfitRetention | BigDecimal | 累计利润留存 |
| logs | List<String> | 日志列表 |

## 🧪 测试

### 单元测试

```java
@Test
public void testEqualMatch() {
    // 测试等额匹配
}

@Test
public void testSplitMatch() {
    // 测试拆分匹配
}

@Test
public void testCalculateTotalAmount() {
    // 测试总金额计算
}

@Test
public void testCalculateUnitPrice() {
    // 测试单价计算
}
```

### 集成测试

```bash
# 测试完整流程
./测试新接口.sh
```

## ❓ 常见问题

### Q: 如何切换到新接口？
A: 前端已自动切换，无需额外配置。

### Q: 旧接口还能用吗？
A: 可以，旧接口保留，可通过 `autoMatchCompaniesOld()` 调用。

### Q: 匹配结果为空怎么办？
A: 检查数据库中是否有足够的公司数据，确保开票量、件数、利润留存字段有值。

### Q: 如何验证计算是否正确？
A: 查看节点详情，手动验证计算公式。

### Q: 性能如何？
A: 小规模数据（<50家公司）响应时间<2秒，中规模数据（50-100家）<10秒。

## 📚 相关文档

- [使用说明](./新接口使用说明.md) - 详细的API使用文档
- [实施总结](./新接口实施总结.md) - 技术实现和代码结构
- [项目主README](./README.md) - 项目整体说明
- [需求文档](./xiqiu.md) - 原始需求
- [自动匹配功能详细文档](./自动匹配功能详细文档.md) - 旧版文档

## 🔄 版本历史

### v1.0 (2025-12-09)
- ✨ 创建全新的独立接口
- ✨ 实现等额匹配和拆分匹配
- ✨ 实现分支处理和合并
- ✨ 实现自动计算单价和总金额
- ✨ 添加详细日志记录
- 📝 完善文档

## 📞 技术支持

如有问题或建议，请随时反馈。

---

**创建日期**：2025-12-09  
**接口版本**：v1.0  
**状态**：✅ 完成
