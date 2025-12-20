<template>
  <div class="chain-mindmap">
    <div class="mindmap-container" ref="containerRef">
      <div 
        v-for="(node, index) in chainNodes" 
        :key="node.id"
        class="mindmap-node"
        :style="getNodeStyle(node, index)"
      >
        <!-- 公司表格 -->
        <div class="company-card">
          <div class="company-header">
            <span class="company-name">{{ node.data.companyName}}</span>
          </div>
          <el-table
            :data="[node.data]"
            border
            size="small"
            class="company-table"
            :show-header="true"
          >
            <el-table-column prop="unitPrice" label="单价" width="120" align="center">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.unitPrice"
                  :precision="2"
                  :step="0.01"
                  :min="0"
                  size="small"
                  controls-position="right"
                  style="width: 100%"
                  @change="handleFieldChange(node, 'unitPrice', $event)"
                />
              </template>
            </el-table-column>
            <el-table-column prop="profitRetention" label="利润留存" width="140" align="center">
              <template #default="{ row }">
                <el-input
                  v-model="row.profitRetention"
                  size="small"
                  placeholder="请输入利润留存"
                  @blur="handleFieldChange(node, 'profitRetention', row.profitRetention)"
                />
              </template>
            </el-table-column>
            <el-table-column prop="quantity" label="件数" width="100" align="center">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.quantity"
                  :min="0"
                  size="small"
                  controls-position="right"
                  style="width: 100%"
                  @change="handleFieldChange(node, 'quantity', $event)"
                />
              </template>
            </el-table-column>
            <el-table-column prop="totalPrice" label="总金额" width="140" align="center">
              <template #default="{ row }">
                <el-input-number
                  v-model="row.totalPrice"
                  :precision="2"
                  :step="0.01"
                  :min="0"
                  size="small"
                  controls-position="right"
                  style="width: 100%"
                  @change="handleFieldChange(node, 'totalPrice', $event)"
                />
              </template>
            </el-table-column>
          </el-table>
        </div>
        
        <!-- 箭头指向下一个节点 -->
        <div 
          v-if="index < chainNodes.length - 1"
          class="arrow-connector"
          :style="getArrowStyle(node, index)"
        >
          <el-icon class="arrow-icon"><ArrowRight /></el-icon>
        </div>
      </div>
    </div>
    
    <!-- 保存按钮 -->
    <div class="mindmap-footer">
      <el-button type="primary" @click="handleSave" :loading="saving">
        保存修改
      </el-button>
      <el-button @click="handleCancel">取消</el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { ArrowRight } from '@element-plus/icons-vue'
import { getChainRecords } from '@/api/scheduling'
import { updateChainRecord } from '@/api/scheduling'

const props = defineProps({
  serverCode: {
    type: String,
    required: true
  },
  chainCode: {
    type: String,
    required: true
  },
  visible: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['refresh', 'close'])

const containerRef = ref(null)
const saving = ref(false)
const chainNodes = ref([])
const originalData = ref([])

// 构建链条节点
const buildChainNodes = async () => {
  try {
    // 获取链条所有记录（不分页）
    const response = await getChainRecords(props.serverCode, props.chainCode, {
      page: 1,
      pageSize: 1000
    })
    
    if (!response || !response.data) {
      chainNodes.value = []
      return
    }
    
    const records = response.data.list || response.data.records || []
    originalData.value = JSON.parse(JSON.stringify(records))
    
    // 构建公司关系链
    const companyMap = new Map()
    const edges = []
    // 存储每个公司对应的记录ID列表（一个公司可能有多条记录）
    const companyRecordsMap = new Map()
    
    records.forEach(record => {
      const mainCompany = record.mainCompany
      const partnerCompany = record.partnerCompany
      
      // 收集公司对应的记录ID
      if (!companyRecordsMap.has(mainCompany)) {
        companyRecordsMap.set(mainCompany, [])
      }
      if (!companyRecordsMap.has(partnerCompany)) {
        companyRecordsMap.set(partnerCompany, [])
      }
      companyRecordsMap.get(mainCompany).push(record.id)
      companyRecordsMap.get(partnerCompany).push(record.id)
      
      // 添加上游公司（使用第一条记录的数据）
      if (!companyMap.has(mainCompany)) {
        companyMap.set(mainCompany, {
          id: mainCompany,
          companyName: mainCompany,
          data: {
            id: record.id,
            unitPrice: record.unitPrice || 0,
            profitRetention: '', // 利润留存，用户自己添加
            quantity: record.quantity || 0,
            totalPrice: record.totalPrice || 0,
            recordId: record.id,
            recordIds: [record.id] // 存储所有相关记录ID
          },
          next: []
        })
      } else {
        // 如果公司已存在，添加记录ID到列表
        const node = companyMap.get(mainCompany)
        if (!node.data.recordIds.includes(record.id)) {
          node.data.recordIds.push(record.id)
        }
      }
      
      // 添加下游公司
      if (!companyMap.has(partnerCompany)) {
        companyMap.set(partnerCompany, {
          id: partnerCompany,
          companyName: partnerCompany,
          data: {
            id: record.id,
            unitPrice: record.unitPrice || 0,
            profitRetention: '',
            quantity: record.quantity || 0,
            totalPrice: record.totalPrice || 0,
            recordId: record.id,
            recordIds: [record.id]
          },
          next: []
        })
      } else {
        const node = companyMap.get(partnerCompany)
        if (!node.data.recordIds.includes(record.id)) {
          node.data.recordIds.push(record.id)
        }
      }
      
      // 建立关系
      const mainNode = companyMap.get(mainCompany)
      
      if (!mainNode.next.includes(partnerCompany)) {
        mainNode.next.push(partnerCompany)
        edges.push({ from: mainCompany, to: partnerCompany, record: record })
      }
    })
    
    // 构建链条顺序（找到起始节点，然后按顺序排列）
    const chainOrder = buildChainOrder(companyMap, edges)
    chainNodes.value = chainOrder.map(companyName => companyMap.get(companyName))
  } catch (error) {
    console.error('构建链条节点失败:', error)
    ElMessage.error('获取链条数据失败')
    chainNodes.value = []
  }
}

// 构建链条顺序
const buildChainOrder = (companyMap, edges) => {
  if (edges.length === 0) {
    // 如果没有边，返回所有公司
    return Array.from(companyMap.keys())
  }
  
  // 找到起始节点（没有作为下游的公司）
  const hasIncoming = new Set()
  edges.forEach(edge => {
    hasIncoming.add(edge.to)
  })
  
  const startNodes = Array.from(companyMap.keys()).filter(
    name => !hasIncoming.has(name)
  )
  
  if (startNodes.length === 0) {
    // 如果没有起始节点，使用第一个边的上游
    return [edges[0].from]
  }
  
  // 从起始节点开始，按顺序构建链条
  const order = []
  const visited = new Set()
  
  const traverse = (nodeName) => {
    if (visited.has(nodeName)) return
    visited.add(nodeName)
    order.push(nodeName)
    
    const node = companyMap.get(nodeName)
    if (node && node.next.length > 0) {
      node.next.forEach(nextName => {
        traverse(nextName)
      })
    }
  }
  
  // 从第一个起始节点开始遍历
  traverse(startNodes[0])
  
  // 如果还有未访问的节点，添加到末尾
  companyMap.forEach((node, name) => {
    if (!visited.has(name)) {
      order.push(name)
    }
  })
  
  return order
}

// 获取节点样式
const getNodeStyle = (node, index) => {
  return {
    display: 'flex',
    alignItems: 'center',
    marginRight: '40px'
  }
}

// 获取箭头样式
const getArrowStyle = (node, index) => {
  return {
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    width: '40px',
    height: '100%',
    marginRight: '20px'
  }
}

// 字段变化处理
const handleFieldChange = (node, field, value) => {
  node.data[field] = value
}

// 保存修改
const handleSave = async () => {
  saving.value = true
  try {
    // 收集所有需要更新的记录
    const recordMap = new Map()
    
    chainNodes.value.forEach(node => {
      const data = node.data
      if (!data.recordIds || data.recordIds.length === 0) {
        // 如果没有recordIds，使用recordId
        if (data.recordId) {
          if (!recordMap.has(data.recordId)) {
            recordMap.set(data.recordId, {
              recordId: data.recordId,
              unitPrice: data.unitPrice || 0,
              quantity: data.quantity || 0,
              totalPrice: data.totalPrice || 0,
              profitRetention: data.profitRetention || ''
            })
          }
        }
        return
      }
      
      // 更新该公司的所有相关记录
      data.recordIds.forEach(recordId => {
        if (!recordMap.has(recordId)) {
          recordMap.set(recordId, {
            recordId: recordId,
            unitPrice: data.unitPrice || 0,
            quantity: data.quantity || 0,
            totalPrice: data.totalPrice || 0,
            profitRetention: data.profitRetention || ''
          })
        } else {
          // 如果记录已存在，更新值（取最新的）
          const existing = recordMap.get(recordId)
          existing.unitPrice = data.unitPrice || existing.unitPrice
          existing.quantity = data.quantity || existing.quantity
          existing.totalPrice = data.totalPrice || existing.totalPrice
          existing.profitRetention = data.profitRetention || existing.profitRetention
        }
      })
    })
    
    // 批量更新
    const updatePromises = Array.from(recordMap.values()).map(async (updateData) => {
      // 构建更新数据对象（符合后端API格式）
      const recordData = {
        unitPrice: updateData.unitPrice,
        quantity: updateData.quantity,
        totalPrice: updateData.totalPrice,
        // 利润留存暂时保存到备注字段（如果后端不支持profitRetention字段）
        // 格式：如果原来有备注，保留原备注，追加利润留存信息
        remark: updateData.profitRetention ? `利润留存: ${updateData.profitRetention}` : undefined
      }
      
      // 调用更新API
      await updateChainRecord(
        props.serverCode,
        props.chainCode,
        updateData.recordId,
        recordData
      )
    })
    
    await Promise.all(updatePromises)
    ElMessage.success('保存成功')
    emit('refresh')
    emit('close')
  } catch (error) {
    console.error('保存失败:', error)
    ElMessage.error('保存失败: ' + (error.response?.data?.message || error.message))
  } finally {
    saving.value = false
  }
}

// 取消
const handleCancel = () => {
  // 恢复原始数据
  chainNodes.value = JSON.parse(JSON.stringify(originalData.value))
  emit('close')
}

// 监听visible变化，重新加载数据
watch(() => props.visible, (newVal) => {
  if (newVal) {
    buildChainNodes()
  }
}, { immediate: true })

onMounted(() => {
  if (props.visible) {
    buildChainNodes()
  }
})
</script>

<style scoped>
.chain-mindmap {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.mindmap-container {
  flex: 1;
  overflow-x: auto;
  overflow-y: hidden;
  padding: 20px;
  display: flex;
  align-items: center;
  min-height: 300px;
}

.mindmap-node {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.company-card {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  min-width: 400px;
}

.company-header {
  padding: 10px 15px;
  background: #f5f7fa;
  border-bottom: 1px solid #e4e7ed;
  font-weight: 600;
  color: #303133;
}

.company-name {
  font-size: 14px;
}

.company-table {
  width: 100%;
}

.company-table :deep(.el-table__body) {
  font-size: 12px;
}

.company-table :deep(.el-input-number) {
  width: 100%;
}

.company-table :deep(.el-input) {
  width: 100%;
}

.arrow-connector {
  display: flex;
  align-items: center;
  justify-content: center;
  color: #409eff;
  font-size: 24px;
  flex-shrink: 0;
}

.arrow-icon {
  font-size: 24px;
  color: #409eff;
}

.mindmap-footer {
  padding: 15px 20px;
  border-top: 1px solid #e4e7ed;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  background: #fff;
}
</style>

