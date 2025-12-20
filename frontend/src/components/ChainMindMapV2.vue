<template>
  <div class="chain-mindmap-v2">
    <!-- 树形链条容器 -->
    <div class="tree-container" v-if="levels.length > 0 || hasSpecialCompanies">
      <div class="tree-scroll" ref="scrollContainer">
        <div class="tree-content" ref="treeContent">
          <!-- SVG 连接线层 -->
          <svg class="connections-layer" ref="svgLayer">
            <defs>
              <!-- 蓝色箭头 - 普通连接 -->
              <marker id="arrowhead" markerWidth="12" markerHeight="12" refX="10" refY="6" orient="auto" markerUnits="userSpaceOnUse">
                <path d="M0,0 L12,6 L0,12 L3,6 Z" fill="#409eff" />
              </marker>
              <!-- 绿色箭头 - 合并连接 -->
              <marker id="arrowhead-merge" markerWidth="12" markerHeight="12" refX="10" refY="6" orient="auto" markerUnits="userSpaceOnUse">
                <path d="M0,0 L12,6 L0,12 L3,6 Z" fill="#67c23a" />
              </marker>
              <!-- 红色箭头 - 过渡连接 -->
              <marker id="arrowhead-transition" markerWidth="12" markerHeight="12" refX="10" refY="6" orient="auto" markerUnits="userSpaceOnUse">
                <path d="M0,0 L12,6 L0,12 L3,6 Z" fill="#f56c6c" />
              </marker>
            </defs>
            <!-- 连接线带箭头 -->
            <path 
              v-for="(line, idx) in connectionLines" 
              :key="'line-' + idx"
              :d="line.path"
              fill="none"
              :stroke="line.isTransition ? '#f56c6c' : (line.isMerge ? '#67c23a' : '#409eff')"
              stroke-width="2"
              :marker-end="line.isTransition ? 'url(#arrowhead-transition)' : (line.isMerge ? 'url(#arrowhead-merge)' : 'url(#arrowhead)')"
            />
          </svg>
          
          <!-- 节点层 - 按层级排列，结束节点在最右边 -->
          <div class="levels-container">
            <!-- 普通节点按层级排列 -->
            <div 
              v-for="(level, levelIdx) in levels" 
              :key="levelIdx" 
              class="level-column"
            >
              <div 
                v-for="node in level" 
                :key="node.nodeId"
                class="node-wrapper"
                :ref="el => setNodeRef(node.nodeId, el)"
              >
                <!-- 过渡和结束节点 -->
                <div 
                  v-if="node.matchType === 'FIREWALL' || node.matchType === 'END'"
                  class="node-circle"
                  :class="getNodeClass(node)"
                  @click="showNodeDetail(node)"
                >
                  <div class="node-inner">
                    <div class="company-name">{{ node.companyName }}</div>
                    <div class="node-info">
                      <div class="info-item">开票量: {{ node.invoiceQuantity }}</div>
                      <div class="info-item">件数: {{ node.itemCount }}</div>
                      <div class="info-item">利润: {{ node.profitRetention }}</div>
                      <div class="info-item highlight">单价: {{ formatNumber(node.unitPrice) }}</div>
                      <div class="info-item highlight">总额: {{ formatTotalAmount(node.totalAmount) }}</div>
                    </div>
                    <el-tag size="small" :type="getTagType(node)" class="node-tag">{{ getTagLabel(node) }}</el-tag>
                  </div>
                </div>
                
                <!-- 剩余未分配节点 -->
                <div 
                  v-else-if="node.matchType === 'REMAINING'"
                  class="node-remaining"
                  @click="showNodeDetail(node)"
                >
                  <div class="node-inner">
                    <div class="company-name">{{ node.companyName }}</div>
                    <div class="node-info">
                      <div class="info-item remaining-amount">剩余票额: {{ node.invoiceQuantity }}</div>
                    </div>
                    <el-tag size="small" type="danger" class="node-tag">未分配</el-tag>
                  </div>
                </div>
                
                <!-- 其他节点使用圆形 -->
                <div 
                  v-else
                  class="node-circle"
                  :class="getNodeClass(node)"
                  @click="showNodeDetail(node)"
                >
                  <div class="node-inner">
                    <div class="company-name">{{ node.companyName }}</div>
                    <div class="node-info">
                      <div class="info-item">开票量: {{ node.invoiceQuantity }}</div>
                      <div class="info-item">利润: {{ node.profitRetention }}</div>
                      <div class="info-item highlight">单价: {{ formatNumber(node.unitPrice) }}</div>
                      <div class="info-item highlight">总额: {{ formatTotalAmount(node.totalAmount) }}</div>
                    </div>
                    <el-tag size="small" :type="getTagType(node)" class="node-tag">{{ getTagLabel(node) }}</el-tag>
                  </div>
                </div>
              </div>
            </div>
            
            <!-- 右侧特殊公司区域：过渡公司 + 结束公司 -->
            <div class="level-column special-column" v-if="hasSpecialNodesInChain">
              <!-- 过渡公司1 -->
              <div 
                v-if="transition1NodeInChain"
                class="node-wrapper"
                :ref="el => setNodeRef(transition1NodeInChain.nodeId, el)"
              >
                <div class="node-circle role-firewall" @click="showNodeDetail(transition1NodeInChain)">
                  <div class="node-inner">
                    <div class="company-name">{{ transition1NodeInChain.companyName }}</div>
                    <div class="node-info">
                      <div class="info-item">开票量: {{ transition1NodeInChain.invoiceQuantity }}</div>
                      <div class="info-item">件数: {{ transition1NodeInChain.itemCount }}</div>
                      <div class="info-item">利润: {{ transition1NodeInChain.profitRetention }}</div>
                      <div class="info-item highlight">单价: {{ formatNumber(transition1NodeInChain.unitPrice) }}</div>
                      <div class="info-item highlight">总额: {{ formatTotalAmount(transition1NodeInChain.totalAmount) }}</div>
                    </div>
                    <el-tag size="small" type="warning" class="node-tag">过渡1</el-tag>
                  </div>
                </div>
              </div>
              <!-- 过渡公司2 -->
              <div 
                v-if="transition2NodeInChain"
                class="node-wrapper"
                :ref="el => setNodeRef(transition2NodeInChain.nodeId, el)"
              >
                <div class="node-circle role-firewall" @click="showNodeDetail(transition2NodeInChain)">
                  <div class="node-inner">
                    <div class="company-name">{{ transition2NodeInChain.companyName }}</div>
                    <div class="node-info">
                      <div class="info-item">开票量: {{ transition2NodeInChain.invoiceQuantity }}</div>
                      <div class="info-item">件数: {{ transition2NodeInChain.itemCount }}</div>
                      <div class="info-item">利润: {{ transition2NodeInChain.profitRetention }}</div>
                      <div class="info-item highlight">单价: {{ formatNumber(transition2NodeInChain.unitPrice) }}</div>
                      <div class="info-item highlight">总额: {{ formatTotalAmount(transition2NodeInChain.totalAmount) }}</div>
                    </div>
                    <el-tag size="small" type="warning" class="node-tag">过渡2</el-tag>
                  </div>
                </div>
              </div>
              <!-- 结束公司 -->
              <div 
                v-if="endNodeInChain"
                class="node-wrapper"
                :ref="el => setNodeRef(endNodeInChain.nodeId, el)"
              >
                <div class="node-circle role-end" @click="showNodeDetail(endNodeInChain)">
                  <div class="node-inner">
                    <div class="company-name">{{ endNodeInChain.companyName }}</div>
                    <div class="node-info">
                      <div class="info-item">开票量: {{ endNodeInChain.invoiceQuantity }}</div>
                      <div class="info-item">件数: {{ endNodeInChain.itemCount }}</div>
                      <div class="info-item">利润: {{ endNodeInChain.profitRetention }}</div>
                      <div class="info-item highlight">单价: {{ formatNumber(endNodeInChain.unitPrice) }}</div>
                      <div class="info-item highlight">总额: {{ formatTotalAmount(endNodeInChain.totalAmount) }}</div>
                    </div>
                    <el-tag size="small" type="danger" class="node-tag">结束</el-tag>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 空状态 -->
    <el-empty v-else description="暂无链条数据" :image-size="100" />

    <!-- 节点详情弹窗 -->
    <el-dialog v-model="detailVisible" title="节点详情" width="600px">
      <div v-if="selectedNode" class="node-detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="公司名称" :span="2">
            <strong>{{ selectedNode.companyName }}</strong>
          </el-descriptions-item>
          <el-descriptions-item label="角色">
            <el-tag :type="getRoleTypeTag(selectedNode.role)">{{ getRoleLabel(selectedNode.role) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="匹配类型">
            <el-tag :type="getMatchTypeTag(selectedNode.matchType)">{{ getMatchTypeLabel(selectedNode.matchType) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="开票量">{{ selectedNode.invoiceQuantity }}</el-descriptions-item>
          <el-descriptions-item label="件数">{{ selectedNode.itemCount }}</el-descriptions-item>
          <el-descriptions-item label="利润留存">{{ selectedNode.profitRetention }}</el-descriptions-item>
          <el-descriptions-item label="单价">
            <span class="highlight-value">{{ formatNumber(selectedNode.unitPrice) }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="总金额">
            <span class="highlight-value">{{ formatTotalAmount(selectedNode.totalAmount) }}</span>
          </el-descriptions-item>
        </el-descriptions>

        <!-- 合并节点显示父节点信息 -->
        <div v-if="selectedNode.matchType === 'MERGE'" class="merge-info">
          <el-divider content-position="left">合并来源</el-divider>
          <div class="merge-sources">
            <el-tag 
              v-for="parentId in getParentNodeIds(selectedNode.nodeId)" 
              :key="parentId"
              style="margin: 4px;"
            >
              {{ getNodeById(parentId)?.companyName }} ({{ getNodeById(parentId)?.invoiceQuantity }})
            </el-tag>
          </div>
        </div>

        <!-- 计算公式说明 -->
        <div class="calculation-formula" v-if="selectedNode.role !== 'START' && getCalculationDetails(selectedNode)">
          <el-divider content-position="left">计算过程</el-divider>
          <div class="calculation-details">
            <div class="calc-section">
              <h4>上游节点信息</h4>
              <div class="calc-info">
                <p><strong>公司：</strong>{{ getCalculationDetails(selectedNode).upstream.companyName }}</p>
                <p><strong>单价：</strong>{{ getCalculationDetails(selectedNode).upstream.unitPrice }}</p>
                <p><strong>件数：</strong>{{ getCalculationDetails(selectedNode).upstream.itemCount }}</p>
                <p><strong>利润留存：</strong>{{ getCalculationDetails(selectedNode).upstream.profitRetention }}</p>
              </div>
            </div>
            <div class="calc-section">
              <h4>1️⃣ 计算下游总金额</h4>
              <div class="calc-steps">
                <p class="formula-line"><span class="formula-label">公式：</span><span class="formula-content">下游总金额 = 上游单价 × 上游件数 × (上游利润留存 + 1)</span></p>
                <p class="formula-line"><span class="formula-label">代入：</span><span class="formula-content">{{ getCalculationDetails(selectedNode).totalAmount.formula }}</span></p>
                <p class="formula-line"><span class="formula-label">计算：</span><span class="formula-content">{{ getCalculationDetails(selectedNode).totalAmount.calculation }}</span></p>
                <p class="formula-line result"><span class="formula-label">结果：</span><span class="formula-content highlight">{{ getCalculationDetails(selectedNode).totalAmount.result }}</span></p>
              </div>
            </div>
            <div class="calc-section">
              <h4>2️⃣ 计算下游单价</h4>
              <div class="calc-steps">
                <p class="formula-line"><span class="formula-label">公式：</span><span class="formula-content">下游单价 = 下游总金额 ÷ 下游件数</span></p>
                <p class="formula-line"><span class="formula-label">代入：</span><span class="formula-content">{{ getCalculationDetails(selectedNode).unitPrice.formula }}</span></p>
                <p class="formula-line result"><span class="formula-label">结果：</span><span class="formula-content highlight">{{ getCalculationDetails(selectedNode).unitPrice.result }}</span></p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted } from 'vue'

const props = defineProps({
  chainData: { type: Object, required: true },
  // 特殊公司信息
  transitionCompany1: { type: Object, default: null },
  transitionCompany2: { type: Object, default: null },
  endCompany: { type: Object, default: null }
})

const detailVisible = ref(false)
const selectedNode = ref(null)
const scrollContainer = ref(null)
const treeContent = ref(null)
const svgLayer = ref(null)
const nodeRefs = ref({})
const connectionLines = ref([])

// 特殊公司节点
const transitionCompany1Node = computed(() => props.transitionCompany1)
const transitionCompany2Node = computed(() => props.transitionCompany2)
const endCompanyNode = computed(() => props.endCompany)
const hasSpecialCompanies = computed(() => 
  transitionCompany1Node.value || transitionCompany2Node.value || endCompanyNode.value
)

// 链条中的结束节点（从chainData中找到role=END的节点）
const endNodeInChain = computed(() => {
  if (!props.chainData?.nodes?.length) return null
  return props.chainData.nodes.find(n => n.role === 'END' || n.matchType === 'END')
})

// 链条中的过渡公司1节点
const transition1NodeInChain = computed(() => {
  if (!props.chainData?.nodes?.length) return null
  const nodes = props.chainData.nodes.filter(n => n.role === 'FIREWALL' || n.matchType === 'FIREWALL')
  return nodes.length > 0 ? nodes[0] : null
})

// 链条中的过渡公司2节点
const transition2NodeInChain = computed(() => {
  if (!props.chainData?.nodes?.length) return null
  const nodes = props.chainData.nodes.filter(n => n.role === 'FIREWALL' || n.matchType === 'FIREWALL')
  return nodes.length > 1 ? nodes[1] : null
})

// 是否有特殊节点在链条中
const hasSpecialNodesInChain = computed(() => {
  return endNodeInChain.value || transition1NodeInChain.value || transition2NodeInChain.value
})

// 节点映射
const nodeMap = ref(new Map())
const edgeMap = ref(new Map()) // toNodeId -> fromNodeId (单个)
const parentMap = ref(new Map()) // toNodeId -> [fromNodeId, ...] (多个父节点)

// 设置节点引用
const setNodeRef = (nodeId, el) => {
  if (el) nodeRefs.value[nodeId] = el
}

// 获取节点的所有父节点ID
const getParentNodeIds = (nodeId) => {
  return parentMap.value.get(nodeId) || []
}

// 根据ID获取节点
const getNodeById = (nodeId) => {
  return nodeMap.value.get(nodeId)
}

// 将链条数据转换为层级结构
const levels = computed(() => {
  if (!props.chainData?.nodes?.length) return []

  const nodes = props.chainData.nodes || []
  const edges = props.chainData.edges || []

  // 创建节点映射
  nodeMap.value = new Map()
  edgeMap.value = new Map()
  parentMap.value = new Map()
  
  nodes.forEach(node => nodeMap.value.set(node.nodeId, { ...node }))

  // 构建父子关系
  const parentToChildren = new Map()
  
  edges.forEach(edge => {
    // 记录第一个父节点（用于层级计算）
    if (!edgeMap.value.has(edge.toNodeId)) {
      edgeMap.value.set(edge.toNodeId, edge.fromNodeId)
    }
    
    // 记录所有父节点（用于合并节点显示）
    if (!parentMap.value.has(edge.toNodeId)) {
      parentMap.value.set(edge.toNodeId, [])
    }
    parentMap.value.get(edge.toNodeId).push(edge.fromNodeId)
    
    if (!parentToChildren.has(edge.fromNodeId)) parentToChildren.set(edge.fromNodeId, [])
    if (!parentToChildren.get(edge.fromNodeId).includes(edge.toNodeId)) {
      parentToChildren.get(edge.fromNodeId).push(edge.toNodeId)
    }
  })

  // 找到根节点
  const childNodeIds = new Set(edges.map(e => e.toNodeId))
  let rootNodeId = null
  nodes.forEach(node => {
    if (!childNodeIds.has(node.nodeId)) rootNodeId = node.nodeId
  })

  if (!rootNodeId) return []

  // BFS 按层级分组，合并节点放在其父节点的下一层
  const levelMap = new Map()
  const nodeLevel = new Map() // 记录每个节点的层级
  const visited = new Set()
  const queue = [{ nodeId: rootNodeId, level: 0 }]

  while (queue.length > 0) {
    const { nodeId, level } = queue.shift()
    if (visited.has(nodeId)) continue
    visited.add(nodeId)
    
    nodeLevel.set(nodeId, level)
    if (!levelMap.has(level)) levelMap.set(level, [])
    levelMap.get(level).push(nodeMap.value.get(nodeId))

    const children = parentToChildren.get(nodeId) || []
    children.forEach(childId => {
      if (!visited.has(childId)) {
        // 对于合并节点，需要等所有父节点都处理完才能确定层级
        const node = nodeMap.value.get(childId)
        const parents = parentMap.value.get(childId) || []
        
        if (node?.matchType === 'MERGE' && parents.length > 1) {
          // 合并节点：层级 = 所有父节点中最大层级 + 1
          const allParentsVisited = parents.every(p => visited.has(p))
          if (allParentsVisited) {
            const maxParentLevel = Math.max(...parents.map(p => nodeLevel.get(p) || 0))
            queue.push({ nodeId: childId, level: maxParentLevel + 1 })
          } else {
            // 重新加入队列末尾
            queue.push({ nodeId: childId, level: level + 1 })
          }
        } else {
          queue.push({ nodeId: childId, level: level + 1 })
        }
      }
    })
  }

  // 检查是否有节点没有被遍历到，如果有，将它们加入到最后一层
  nodes.forEach(node => {
    if (!visited.has(node.nodeId)) {
      const lastLevel = Math.max(...levelMap.keys(), 0) + 1
      if (!levelMap.has(lastLevel)) levelMap.set(lastLevel, [])
      levelMap.get(lastLevel).push(node)
      visited.add(node.nodeId)
    }
  })

  // 转换为数组，排除结束节点和过渡节点（它们单独显示在最右边）
  const result = []
  const maxLevel = Math.max(...levelMap.keys(), 0)
  for (let i = 0; i <= maxLevel; i++) {
    const levelNodes = (levelMap.get(i) || []).filter(n => 
      n.role !== 'END' && n.matchType !== 'END' &&
      n.role !== 'FIREWALL' && n.matchType !== 'FIREWALL'
    )
    if (levelNodes.length > 0) {
      result.push(levelNodes)
    }
  }
  return result
})

// 计算连接线（使用贝塞尔曲线）
const updateConnectionLines = () => {
  if (!props.chainData?.edges?.length) {
    connectionLines.value = []
    return
  }

  const lines = []
  const container = treeContent.value
  if (!container) return

  const containerRect = container.getBoundingClientRect()

  props.chainData.edges.forEach(edge => {
    const fromEl = nodeRefs.value[edge.fromNodeId]
    const toEl = nodeRefs.value[edge.toNodeId]

    if (fromEl && toEl) {
      const fromRect = fromEl.getBoundingClientRect()
      const toRect = toEl.getBoundingClientRect()

      // 计算相对于容器的坐标
      const x1 = fromRect.right - containerRect.left
      const y1 = fromRect.top + fromRect.height / 2 - containerRect.top
      // 终点留出箭头空间
      const x2 = toRect.left - containerRect.left - 5
      const y2 = toRect.top + toRect.height / 2 - containerRect.top

      // 判断是否是合并边
      const toNode = nodeMap.value.get(edge.toNodeId)
      const isMerge = edge.matchType === 'MERGE' || 
                      edge.matchType === 'TO_MERGE' || 
                      toNode?.matchType === 'MERGE'
      
      // 判断是否是过渡公司连接（红色线）
      const isTransition = edge.matchType === 'TRANSITION' || 
                          edge.matchType === 'TO_TRANSITION' ||
                          edge.matchType === 'FIREWALL' ||
                          toNode?.matchType === 'FIREWALL' ||
                          toNode?.matchType === 'TO_TRANSITION' ||
                          toNode?.role === 'FIREWALL' ||
                          toNode?.role === 'END' ||
                          toNode?.matchType === 'END'

      // 使用贝塞尔曲线
      const midX = (x1 + x2) / 2
      const path = `M ${x1} ${y1} C ${midX} ${y1}, ${midX} ${y2}, ${x2} ${y2}`

      lines.push({ path, isMerge, isTransition, fromNodeId: edge.fromNodeId, toNodeId: edge.toNodeId })
    }
  })

  connectionLines.value = lines
}

// 监听数据变化，更新连接线
watch(() => props.chainData, () => {
  nextTick(() => {
    // 多次尝试更新连接线，确保所有节点都渲染完成
    setTimeout(updateConnectionLines, 100)
    setTimeout(updateConnectionLines, 300)
    setTimeout(updateConnectionLines, 600)
  })
}, { deep: true, immediate: true })

onMounted(() => {
  setTimeout(updateConnectionLines, 300)
  setTimeout(updateConnectionLines, 600)
  // 窗口大小变化时重新计算
  window.addEventListener('resize', () => setTimeout(updateConnectionLines, 100))
})

// 显示节点详情
const showNodeDetail = (node) => {
  selectedNode.value = node
  detailVisible.value = true
}

// 获取上游节点
const getUpstreamNode = (node) => {
  const upstreamNodeId = edgeMap.value.get(node.nodeId)
  return upstreamNodeId ? nodeMap.value.get(upstreamNodeId) : null
}

// 计算详细步骤
const getCalculationDetails = (node) => {
  if (node.role === 'START') return null
  const upstream = getUpstreamNode(node)
  if (!upstream) return null

  const upstreamUnitPrice = Math.round(parseFloat(upstream.unitPrice) || 0)
  const upstreamItemCount = parseInt(upstream.itemCount) || 0
  const upstreamProfitRetention = parseFloat(upstream.profitRetention) || 0
  const currentItemCount = parseInt(node.itemCount) || 0

  const totalAmountCalc = Math.round(upstreamUnitPrice * upstreamItemCount * (upstreamProfitRetention + 1))
  const unitPriceCalc = currentItemCount > 0 ? Math.round(totalAmountCalc / currentItemCount) : 0

  return {
    upstream: { companyName: upstream.companyName, unitPrice: upstreamUnitPrice, itemCount: upstreamItemCount, profitRetention: upstreamProfitRetention },
    current: { itemCount: currentItemCount },
    totalAmount: {
      formula: `${upstreamUnitPrice} × ${upstreamItemCount} × (${upstreamProfitRetention} + 1)`,
      calculation: `${upstreamUnitPrice} × ${upstreamItemCount} × ${(upstreamProfitRetention + 1).toFixed(3)}`,
      result: totalAmountCalc
    },
    unitPrice: { formula: `${totalAmountCalc} ÷ ${currentItemCount}`, result: unitPriceCalc }
  }
}

// 格式化数字为整数（四舍五入）
// 注意：总金额需要从万转换为个位数（乘以10000）
const formatNumber = (v) => (v == null ? '0' : Math.round(parseFloat(v)))

// 格式化总金额：显示个位数（元），添加千位分隔符
const formatTotalAmount = (v) => {
  if (v == null || v === 0) return '0'
  const amount = parseFloat(v)
  // 数据库存储的就是元，直接显示，添加千位分隔符
  return Math.floor(amount).toLocaleString('zh-CN')
}

const getNodeClass = (node) => `role-${node.role?.toLowerCase()}`
const getTagType = (node) => ({ 'START': 'primary', 'SPLIT': 'warning', 'SPLIT_MATCH': 'warning', 'EQUAL_MATCH': 'success', 'TO_MERGE': 'success', 'TO_TRANSITION': 'danger', 'FIREWALL': 'info', 'END': 'danger', 'MERGE': 'success', 'REMAINING': 'danger' }[node.matchType] || 'success')
const getTagLabel = (node) => ({ 'START': '起始', 'SPLIT': '拆分', 'SPLIT_MATCH': '拆分', 'EQUAL_MATCH': '等额', 'TO_MERGE': '合并中', 'TO_TRANSITION': '→过渡', 'EQUAL': '等额', 'MERGE': '合并节点', 'FIREWALL': '过渡', 'END': '结束', 'REMAINING': '剩余' }[node.matchType] || node.matchType)
const getRoleLabel = (role) => ({ 'START': '初始公司', 'NORMAL': '普通公司', 'FIREWALL': '过渡公司', 'END': '结尾公司' }[role] || role)
const getRoleTypeTag = (role) => ({ 'START': 'primary', 'NORMAL': '', 'FIREWALL': 'warning', 'END': 'danger' }[role] || '')
const getMatchTypeLabel = (matchType) => ({ 'START': '起始', 'EQUAL': '等额匹配', 'EQUAL_MATCH': '等额匹配', 'SPLIT': '拆分匹配', 'SPLIT_MATCH': '拆分匹配', 'TO_MERGE': '合并到节点', 'TO_TRANSITION': '流向过渡公司', 'MERGE': '合并节点', 'FIREWALL': '过渡', 'END': '结束', 'REMAINING': '剩余未分配' }[matchType] || matchType)
const getMatchTypeTag = (matchType) => ({ 'START': 'primary', 'EQUAL': 'success', 'EQUAL_MATCH': 'success', 'SPLIT': 'warning', 'SPLIT_MATCH': 'warning', 'TO_MERGE': 'success', 'TO_TRANSITION': 'danger', 'MERGE': 'success', 'FIREWALL': 'info', 'END': 'danger', 'REMAINING': 'danger' }[matchType] || '')
</script>

<style scoped>
.chain-mindmap-v2 { width: 100%; min-height: 400px; }
.tree-container { width: 100%; background: #fff; border-radius: 8px; padding: 30px; overflow: hidden; }
.tree-scroll { overflow: auto; min-height: 400px; max-height: 800px; }
.tree-content { display: inline-block; min-width: 100%; position: relative; padding: 20px; }

.connections-layer {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  pointer-events: none;
  z-index: 1;
  overflow: visible;
}

/* 确保箭头marker正确显示 */
.connections-layer path {
  stroke-linecap: round;
  stroke-linejoin: round;
}

.levels-container {
  display: flex;
  flex-direction: row;
  gap: 100px;
  position: relative;
  z-index: 2;
}

.level-column {
  display: flex;
  flex-direction: column;
  gap: 30px;
  justify-content: center;
  align-items: center;
  min-width: 160px;
}

/* 结束节点列 - 固定在最右边，与初始节点水平对齐 */
.level-column.end-column {
  justify-content: flex-start;
  padding-top: 0;
  margin-left: 50px;
  border-left: 2px dashed #f56c6c;
  padding-left: 50px;
}

.node-wrapper { position: relative; }

/* 圆形节点 */
.node-circle {
  width: 140px;
  height: 140px;
  border-radius: 50%;
  background: #fff;
  border: 3px solid #67c23a;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 2px 12px rgba(0,0,0,0.1);
  transition: all 0.3s;
}
.node-circle:hover {
  transform: scale(1.05);
  box-shadow: 0 4px 16px rgba(0,0,0,0.15);
}
.node-circle.role-start { border-color: #409eff; background: #ecf5ff; }
.node-circle.role-firewall { border-color: #e6a23c; background: #fdf6ec; }
.node-circle.role-end { border-color: #f56c6c; background: #fef0f0; }

/* 菱形节点 */
.node-diamond {
  width: 150px;
  height: 150px;
  background: #f0f9eb;
  border: 3px solid #67c23a;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 2px 12px rgba(103, 194, 58, 0.3);
  transform: rotate(45deg);
  transition: all 0.3s;
}
.node-diamond:hover {
  transform: rotate(45deg) scale(1.05);
  box-shadow: 0 4px 16px rgba(103, 194, 58, 0.4);
}
.diamond-inner { transform: rotate(-45deg); text-align: center; padding: 5px; }

.node-inner { text-align: center; padding: 8px; }
.company-name { font-weight: 600; font-size: 11px; color: #303133; margin-bottom: 4px; line-height: 1.3; }
.node-info { margin: 4px 0; }
.info-item { font-size: 9px; color: #606266; line-height: 1.3; }
.info-item.highlight { color: #409eff; font-weight: 600; }
.node-tag { margin-top: 4px; transform: scale(0.85); }

/* 节点详情样式 */
.node-detail { padding: 10px 0; }
.highlight-value { color: #409eff; font-weight: 600; font-size: 16px; }
.merge-info { margin-top: 15px; }
.merge-sources { padding: 10px; background: #f0f9eb; border-radius: 4px; }
.calculation-formula { margin-top: 20px; }
.calculation-details { background: #f5f7fa; padding: 20px; border-radius: 4px; border-left: 4px solid #409eff; }
.calc-section { margin-bottom: 20px; }
.calc-section:last-child { margin-bottom: 0; }
.calc-section h4 { color: #303133; font-size: 15px; margin-bottom: 10px; font-weight: 600; }
.calc-info { background: #fff; padding: 12px; border-radius: 4px; margin-bottom: 10px; }
.calc-info p { margin: 6px 0; color: #606266; font-size: 13px; }
.calc-steps { background: #fff; padding: 12px; border-radius: 4px; }
.formula-line { margin: 8px 0; display: flex; align-items: flex-start; font-size: 13px; line-height: 1.6; }
.formula-label { color: #909399; font-weight: 500; min-width: 50px; flex-shrink: 0; }
.formula-content { color: #606266; flex: 1; }
.formula-line.result { margin-top: 12px; padding-top: 12px; border-top: 1px dashed #dcdfe6; }
.formula-content.highlight { color: #409eff; font-weight: 700; font-size: 16px; }

.tree-scroll::-webkit-scrollbar { width: 8px; height: 8px; }
.tree-scroll::-webkit-scrollbar-track { background: #f1f1f1; border-radius: 4px; }
.tree-scroll::-webkit-scrollbar-thumb { background: #409eff; border-radius: 4px; }
.tree-scroll::-webkit-scrollbar-thumb:hover { background: #66b1ff; }

/* 特殊公司固定显示区域 */
.special-companies-row {
  display: flex;
  flex-direction: row;
  gap: 30px;
  padding: 20px;
  background: linear-gradient(135deg, #fff5f5 0%, #fff0e6 100%);
  border: 2px dashed #f56c6c;
  border-radius: 8px;
  margin-bottom: 20px;
  justify-content: flex-start;
  align-items: center;
}

.special-companies-row::before {
  content: '固定公司区';
  position: absolute;
  top: -12px;
  left: 20px;
  background: #fff;
  padding: 0 10px;
  color: #f56c6c;
  font-size: 12px;
  font-weight: 600;
}

.special-node {
  position: relative;
}

/* 剩余票额节点样式 */
.node-remaining {
  width: 140px;
  height: 140px;
  border-radius: 50%;
  background: #fff5f5;
  border: 3px dashed #f56c6c;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 2px 12px rgba(245, 108, 108, 0.2);
}

.remaining-amount {
  color: #f56c6c;
  font-weight: 700;
  font-size: 14px;
}
</style>
