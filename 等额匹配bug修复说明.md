# 等额匹配显示不一致Bug修复说明

## 问题描述

在链条图中，发现有些节点之间显示为"等额匹配"（绿色连接线），但实际开票量并不相等。

例如：
- 邑山：开票量 220
- 奥铁盛：开票量 420

这两个节点之间却显示为等额匹配。

## 问题根源

在 `ChainMatchService.java` 的第510-530行，有一个"强制合并"逻辑，当无法找到合适的匹配时，会**随机选择任意一个可用公司**进行匹配：

```java
// 找任意一个可用公司
List<CompanyInvoiceData> anyCompanies = candidatePool.stream()
        .filter(c -> !usedCompanyIds.contains(c.getId()))
        .filter(c -> c.getInvoiceQuantity() != null && c.getInvoiceQuantity() > 0)
        .limit(1)  // 只取第一个，不管开票量是否相等
        .collect(Collectors.toList());

if (!anyCompanies.isEmpty()) {
    // 创建了 "EQUAL" 类型的边，但实际上开票量可能不相等
    ChainNode anyNode = createNode(nodeIdSeq[0]++, anyCompany, "NORMAL", "EQUAL", singleNode);
    chain.getEdges().add(createEdge(singleNode.getNodeId(), anyNode.getNodeId(), "EQUAL"));
}
```

**问题：**
- 这个逻辑会找任意一个可用公司，不检查开票量是否相等
- 但却创建了 `"EQUAL"` 类型的边和节点
- 导致前端显示为绿色的等额匹配线

## 修复方案

### 1. 后端修复 (ChainMatchService.java)

在"任意匹配"逻辑中，增加开票量相等性检查：

```java
if (!anyCompanies.isEmpty()) {
    toForceMerge.remove(0);
    CompanyInvoiceData anyCompany = anyCompanies.get(0);
    
    // 判断是否真的等额，如果不等额则使用FALLBACK类型
    boolean isEqual = nodeQty.equals(anyCompany.getInvoiceQuantity());
    String matchType = isEqual ? "EQUAL" : "FALLBACK";
    String edgeType = isEqual ? "EQUAL" : "FALLBACK";
    
    ChainNode anyNode = createNode(nodeIdSeq[0]++, anyCompany, "NORMAL", matchType, singleNode);
    chain.getNodes().add(anyNode);
    chain.getEdges().add(createEdge(singleNode.getNodeId(), anyNode.getNodeId(), edgeType));
    usedCompanyIds.add(anyCompany.getId());
    profitHolder[0] = profitHolder[0].add(safeProfit(anyCompany.getProfitRetention()));
    
    chain.getLogs().add("【" + (isEqual ? "等额匹配" : "兜底匹配") + "】" + 
        singleNode.getCompanyName() + "(" + nodeQty + ") → " + 
        anyCompany.getCompanyName() + "(" + anyCompany.getInvoiceQuantity() + ")");
    forceMergeResults.add(anyNode);
    found = true;
}
```

### 2. 前端支持 (ChainMindMapV2.vue)

添加对 `FALLBACK` 类型的支持：

```javascript
// 标签类型映射
const getTagType = (node) => ({
  // ... 其他类型
  'FALLBACK': 'info'  // 兜底匹配显示为灰色
}[node.matchType] || 'success')

// 标签文本映射
const getTagLabel = (node) => ({
  // ... 其他类型
  'FALLBACK': '兜底'
}[node.matchType] || node.matchType)

// 匹配类型标签
const getMatchTypeLabel = (matchType) => ({
  // ... 其他类型
  'FALLBACK': '兜底匹配'
}[matchType] || matchType)
```

### 3. 增强日志输出

在等额匹配的日志中增加开票量信息，方便调试：

```java
chain.getLogs().add("【等额1/3】" + currentNode.getCompanyName() + 
    "(开票量:" + qty + ") → " + matchCompany.getCompanyName() + 
    "(开票量:" + matchCompany.getInvoiceQuantity() + ")");
```

## 修复效果

修复后：
- **真正的等额匹配**（开票量相等）：显示绿色连接线，标签为"等额"
- **兜底匹配**（开票量不等）：显示蓝色连接线，标签为"兜底"
- 日志中会明确标注是"等额匹配"还是"兜底匹配"，并显示双方的开票量
- 兜底匹配会在日志中显示 ⚠️ 警告标记

## 为什么会出现兜底匹配？

兜底匹配是一个**最后的保底机制**，只在以下情况触发：

1. 拆分后的小节点无法找到等额匹配
2. 多个小节点合并后仍然找不到匹配的公司
3. 候选池中的公司已经被用完，没有合适的开票量

**理想情况：** 应该优先合并小节点，而不是使用兜底匹配。

例如：
- F-50 (105) + E-50 (95) = 200
- 应该先合并这两个节点，然后用合并后的节点（200）去匹配

## 复用公司机制

为了避免兜底匹配（开票量不等），系统现在支持**复用已使用的公司**：

**匹配优先级：**
1. **第一优先**：从未使用的公司中找等额匹配
2. **第二优先**：从已使用的公司中找等额匹配（复用）
3. **最后兜底**：找任意未使用的公司（开票量可能不等）

**复用规则：**
- 只要开票量相等，就可以复用已经使用过的公司
- 复用的公司不会再次添加到 `usedCompanyIds`
- 日志中会标注"复用公司"

**示例：**
```
【单节点等额-复用】普通公司F-50(开票量:105) → 某公司(开票量:105) - 复用公司
```

这样可以确保：
- ✅ 等额匹配始终保持开票量相等
- ✅ 减少兜底匹配的使用
- ✅ 提高链条的合理性

## 优化建议

修复后，兜底匹配应该很少出现。如果仍然看到兜底匹配，说明：
1. 候选公司池中没有任何公司的开票量与目标匹配
2. 需要增加更多不同开票量的公司到数据库

## 测试建议

1. 重新生成链条，查看日志中的匹配类型
2. 检查绿色连接线两端的节点，确认开票量是否相等
3. 检查蓝色连接线中是否有"兜底"标签的节点

## 相关文件

- `company_project/backend/src/main/java/com/example/ordersystem/service/ChainMatchService.java`
- `company_project/frontend/src/components/ChainMindMapV2.vue`
