<template>
  <div class="tree-node">
    <!-- 当前节点 -->
    <div class="node-box">
      <!-- 合并节点使用菱形 -->
      <div 
        v-if="node.matchType === 'MERGE'"
        class="node-diamond"
        @click="handleClick"
      >
        <div class="diamond-inner">
          <div class="company-name">{{ node.companyName }}</div>
          <div class="node-info">
            <div class="info-item">件数: {{ node.itemCount }}</div>
            <div class="info-item">利润: {{ node.profitRetention }}</div>
            <div class="info-item highlight">单价: {{ formatNumber(node.unitPrice) }}</div>
            <div class="info-item highlight">总额: {{ formatTotalAmount(node.totalAmount) }}</div>
          </div>
          <el-tag size="small" type="success" class="node-tag">合并节点</el-tag>
        </div>
      </div>
      
      <!-- 其他节点使用圆形 -->
      <div 
        v-else
        class="node-circle"
        :class="getNodeClass()"
        @click="handleClick"
      >
        <div class="node-inner">
          <div class="company-name">{{ node.companyName }}</div>
          <div class="node-info">
            <div class="info-item">件数: {{ node.itemCount }}</div>
            <div class="info-item">利润: {{ node.profitRetention }}</div>
            <div class="info-item highlight">单价: {{ formatNumber(node.unitPrice) }}</div>
            <div class="info-item highlight">总额: {{ formatTotalAmount(node.totalAmount) }}</div>
          </div>
          <el-tag size="small" :type="getTagType()" class="node-tag">{{ getTagLabel() }}</el-tag>
        </div>
      </div>
    </div>

    <!-- 有子节点时显示连接线和子节点 -->
    <template v-if="displayChildren.length > 0">
      <!-- 水平连接线 -->
      <div class="h-connector"></div>
      
      <!-- 子节点区域 -->
      <div class="children-container">
        <!-- 垂直连接线（多个子节点时） -->
        <div v-if="displayChildren.length > 1" class="v-connector"></div>
        
        <!-- 子节点 -->
        <div 
          v-for="child in displayChildren" 
          :key="child.nodeId + '-' + (child.skipChildren ? 'skip' : 'full')" 
          class="child-wrapper"
        >
          <div class="child-h-line"></div>
          <!-- 如果是skipChildren的节点，只显示节点本身，不递归 -->
          <template v-if="child.skipChildren">
            <div class="tree-node">
              <div class="node-box">
                <div 
                  v-if="child.matchType === 'MERGE'"
                  class="node-diamond"
                  @click="$emit('node-click', child)"
                >
                  <div class="diamond-inner">
                    <div class="company-name">{{ child.companyName }}</div>
                    <div class="node-info">
                      <div class="info-item">件数: {{ child.itemCount }}</div>
                      <div class="info-item">利润: {{ child.profitRetention }}</div>
                      <div class="info-item highlight">单价: {{ formatNumber(child.unitPrice) }}</div>
                      <div class="info-item highlight">总额: {{ formatTotalAmount(child.totalAmount) }}</div>
                    </div>
                    <el-tag size="small" type="success" class="node-tag">合并节点</el-tag>
                  </div>
                </div>
                <div 
                  v-else
                  class="node-circle"
                  :class="getNodeClassFor(child)"
                  @click="$emit('node-click', child)"
                >
                  <div class="node-inner">
                    <div class="company-name">{{ child.companyName }}</div>
                    <div class="node-info">
                      <div class="info-item">件数: {{ child.itemCount }}</div>
                      <div class="info-item">利润: {{ child.profitRetention }}</div>
                      <div class="info-item highlight">单价: {{ formatNumber(child.unitPrice) }}</div>
                      <div class="info-item highlight">总额: {{ formatTotalAmount(child.totalAmount) }}</div>
                    </div>
                    <el-tag size="small" :type="getTagTypeFor(child)" class="node-tag">{{ getTagLabelFor(child) }}</el-tag>
                  </div>
                </div>
              </div>
            </div>
          </template>
          <!-- 正常递归渲染 -->
          <TreeNode v-else :node="child" @node-click="$emit('node-click', $event)" />
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  node: { type: Object, required: true }
})

const emit = defineEmits(['node-click'])
const handleClick = () => emit('node-click', props.node)

const uniqueChildren = computed(() => {
  if (!props.node.children?.length) return []
  const seen = new Set()
  return props.node.children.filter(c => {
    if (seen.has(c.nodeId)) return false
    seen.add(c.nodeId)
    return true
  })
})

// 显示的子节点（包括需要显示连接线但不递归的节点）
const displayChildren = computed(() => {
  if (!props.node.children?.length) return []
  // 不去重，因为合并节点需要在多个父节点下都显示
  return props.node.children
})

const formatNumber = (v) => (v == null ? '0' : Math.round(parseFloat(v)))

// 格式化总金额：显示个位数（元），添加千位分隔符
const formatTotalAmount = (v) => {
  if (v == null || v === 0) return '0'
  const amount = parseFloat(v)
  // 数据库存储的就是元，直接显示，添加千位分隔符
  return Math.floor(amount).toLocaleString('zh-CN')
}

const getNodeClass = () => {
  const role = props.node.role?.toLowerCase()
  return `role-${role}`
}

const getNodeClassFor = (node) => {
  const role = node.role?.toLowerCase()
  return `role-${role}`
}

const getTagType = () => {
  const map = { 'START': 'primary', 'SPLIT': 'warning', 'FIREWALL': 'info', 'END': 'danger' }
  return map[props.node.matchType] || 'success'
}

const getTagTypeFor = (node) => {
  const map = { 'START': 'primary', 'SPLIT': 'warning', 'FIREWALL': 'info', 'END': 'danger' }
  return map[node.matchType] || 'success'
}

const getTagLabel = () => {
  const map = { 'START': '起始', 'SPLIT': '拆分匹配', 'EQUAL': '等额匹配', 'FIREWALL': '过渡', 'END': '结束' }
  return map[props.node.matchType] || props.node.matchType
}

const getTagLabelFor = (node) => {
  const map = { 'START': '起始', 'SPLIT': '拆分匹配', 'EQUAL': '等额匹配', 'FIREWALL': '过渡', 'END': '结束', 'MERGE': '合并节点' }
  return map[node.matchType] || node.matchType
}
</script>

<style scoped>
.tree-node {
  display: inline-flex;
  align-items: center;
}

.node-box {
  flex-shrink: 0;
}

/* 圆形节点 */
.node-circle {
  width: 150px;
  height: 150px;
  border-radius: 50%;
  background: #fff;
  border: 3px solid #67c23a;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}
.node-circle.role-start { border-color: #409eff; }
.node-circle.role-firewall { border-color: #e6a23c; }
.node-circle.role-end { border-color: #f56c6c; }

/* 菱形节点 */
.node-diamond {
  width: 160px;
  height: 160px;
  background: #fff;
  border: 3px solid #67c23a;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
  transform: rotate(45deg);
}
.diamond-inner {
  transform: rotate(-45deg);
  text-align: center;
  padding: 5px;
}

.node-inner { text-align: center; padding: 5px; }
.company-name { font-weight: 600; font-size: 12px; color: #303133; margin-bottom: 4px; }
.node-info { margin: 4px 0; }
.info-item { font-size: 10px; color: #606266; line-height: 1.4; }
.info-item.highlight { color: #409eff; font-weight: 600; }
.node-tag { margin-top: 4px; transform: scale(0.9); }

/* 水平连接线 */
.h-connector {
  width: 50px;
  height: 3px;
  background: #409eff;
  flex-shrink: 0;
}

/* 子节点容器 */
.children-container {
  display: inline-flex;
  flex-direction: column;
  gap: 60px;
  position: relative;
  padding: 30px 0;
}

/* 垂直连接线 */
.v-connector {
  position: absolute;
  left: 0;
  top: 30px;
  bottom: 30px;
  width: 3px;
  background: #409eff;
}

/* 子节点行 */
.child-wrapper {
  display: inline-flex;
  align-items: center;
}

.child-h-line {
  width: 50px;
  height: 3px;
  background: #409eff;
  flex-shrink: 0;
}
</style>
