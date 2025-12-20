<template>
  <div class="scheduling-plan">
    <el-card>
      <template #header>
        <div class="card-header">
          <div style="display: flex; align-items: center; gap: 10px;">
            <span class="title">排单计划表</span>
            <el-tag v-if="filters.productName" type="success" size="small">
              筛选品名: {{ filters.productName }}
            </el-tag>
          </div>
          <div class="header-info">
            <el-button 
              type="success" 
              size="default" 
              class="header-button"
              @click="handleGenerateContracts"
              :disabled="!selectedChainCode || tableData.length === 0"
              :loading="generatingContracts"
            >
              <el-icon><Document /></el-icon>
              一键生成合同
            </el-button>
            <el-button 
              type="primary" 
              size="default" 
              class="header-button"
              @click="handleViewChain"
              :disabled="!selectedChainCode"
            >
              查看链条
            </el-button>
            <el-tag type="info" size="small">服务器: {{ currentServerName }}</el-tag>
          </div>
        </div>
      </template>

      <!-- 链条选择 -->
      <div class="chain-selector">
        <el-select
          v-model="selectedChainCode"
          placeholder="请选择链条"
          style="width: 200px"
          @change="handleChainChange"
        >
          <el-option
            v-for="chain in chains"
            :key="chain.code"
            :label="chain.name"
            :value="chain.code"
          />
        </el-select>
      </div>

      <!-- 筛选栏 -->
      <div class="filter-bar" v-if="selectedChainCode">
        <el-input
          v-model="filters.mainCompany"
          placeholder="请输入上游名称"
          clearable
          style="width: 200px"
          @input="handleFilter"
          @clear="handleFilter"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>

        <el-input
          v-model="filters.partnerCompany"
          placeholder="请输入下游名称"
          clearable
          style="width: 200px"
          @input="handleFilter"
          @clear="handleFilter"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>

        <el-select
          v-model="filters.category"
          placeholder="请选择类目"
          clearable
          style="width: 180px"
          @change="handleFilter"
        >
          <el-option
            v-for="category in categories"
            :key="category"
            :label="category"
            :value="category"
          />
        </el-select>

        <el-input
          v-model="filters.productName"
          placeholder="请输入品名"
          clearable
          style="width: 180px"
          @input="handleFilter"
          @clear="handleFilter"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>

        <el-button @click="handleReset">重置</el-button>
      </div>

      <!-- 表格 -->
      <el-table
        :data="tableData"
        v-loading="loading"
        style="width: 100%; margin-top: 20px"
      >
        <el-table-column prop="mainCompany" label="上游" width="180" />
        <el-table-column prop="partnerCompany" label="下游" width="180" />
        <el-table-column prop="quantity" label="件数" width="100" sortable />
        <el-table-column prop="unitPrice" label="单价" width="120" sortable>
          <template #default="{ row }">
            {{ formatNumber(row.unitPrice) }}
          </template>
        </el-table-column>
        <el-table-column prop="totalPrice" label="总价" width="120" sortable>
          <template #default="{ row }">
            {{ formatNumber(row.totalPrice) }}
          </template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" width="120" sortable>
          <template #default="{ row }">
            {{ formatNumber(row.amount) }}
          </template>
        </el-table-column>
        <el-table-column prop="profit" label="利润" width="120" sortable>
          <template #default="{ row }">
            <span class="profit-value">{{ formatNumber(row.profit) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="category" label="类目" width="150" />
        <el-table-column prop="productName" label="品名" width="150">
          <template #default="{ row }">
            <el-tag v-if="row.productName" type="primary" size="small">{{ row.productName }}</el-tag>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="productModel" label="产品型号" width="200">
          <template #default="{ row }">
            <span v-if="row.productModel" style="color: #606266;">{{ row.productModel }}</span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="bizDate" label="业务日期" width="120">
          <template #default="{ row }">
            {{ formatDate(row.bizDate) }}
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="200">
          <template #default="{ row }">
            <div class="remark-cell" :class="{ 'has-content': row.remark }">
              {{ row.remark || '无' }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              type="primary"
              size="small"
              :loading="row._generating"
              @click="handleGenerateSingleContract(row)"
            >
              生成合同
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
        v-if="selectedChainCode"
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        style="margin-top: 20px; justify-content: flex-end"
        />
      </el-card>

      <!-- 查看链条思维导图弹窗 -->
      <el-dialog
        v-model="chainMindMapVisible"
        title="链条思维导图"
        width="90%"
        :close-on-click-modal="false"
        :close-on-press-escape="true"
        class="chain-mindmap-dialog"
      >
        <ChainMindMap
          :server-code="serverCode"
          :chain-code="selectedChainCode"
          :visible="chainMindMapVisible"
          @refresh="handleMindMapRefresh"
          @close="chainMindMapVisible = false"
        />
      </el-dialog>
    </div>
  </template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Document } from '@element-plus/icons-vue'
import { getServers, getChains, getChainRecords, getCategories } from '@/api/scheduling'
import { generateContracts, downloadContracts } from '@/api/contract'
import ChainMindMap from '@/components/ChainMindMap.vue'

const route = useRoute()

// 当前服务器代码和名称
const serverCode = computed(() => route.params.serverCode || 'server01')
const currentServerName = ref('')

// 链条列表
const chains = ref([])
const selectedChainCode = ref('')

// 筛选条件
const filters = reactive({
  mainCompany: '',
  partnerCompany: '',
  category: '',
  productName: ''  // 品名筛选
})

// 类目列表
const categories = ref([])

// 表格数据
const tableData = ref([])
const loading = ref(false)

// 分页
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

// 合同生成
const generatingContracts = ref(false)

// 链条思维导图弹窗
const chainMindMapVisible = ref(false)

// 格式化数字（整数，四舍五入）
const formatNumber = (value) => {
  if (value === null || value === undefined || value === '') return '0'
  const num = parseFloat(value)
  if (isNaN(num)) return '0'
  return Math.round(num).toLocaleString('zh-CN')
}

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr || dateStr === '') return '-'
  try {
    const date = new Date(dateStr)
    if (isNaN(date.getTime())) return dateStr
    return date.toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' })
  } catch (e) {
    return dateStr
  }
}

// 获取服务器列表
const fetchServers = async () => {
  try {
    const response = await getServers()
    if (response && response.data) {
      const server = response.data.find(s => s.code === serverCode.value)
      if (server) {
        currentServerName.value = server.name
      }
    }
  } catch (error) {
    console.error('获取服务器列表失败:', error)
  }
}

// 获取链条列表
const fetchChains = async () => {
  try {
    const response = await getChains(serverCode.value)
    if (response && response.data) {
      chains.value = response.data || []
      if (chains.value.length > 0 && !selectedChainCode.value) {
        // 自动选择第一个链条，并触发数据加载
        selectedChainCode.value = chains.value[0].code
        // 等待下一个tick，确保selectedChainCode已更新
        await new Promise(resolve => setTimeout(resolve, 0))
        fetchCategories()
        fetchRecords()
      }
    }
  } catch (error) {
    console.error('获取链条列表失败:', error)
  }
}

// 获取类目列表
const fetchCategories = async () => {
  if (!selectedChainCode.value) return
  try {
    const response = await getCategories(serverCode.value, selectedChainCode.value)
    if (response && response.data) {
      categories.value = response.data || []
    }
  } catch (error) {
    console.error('获取类目列表失败:', error)
  }
}

// 获取业务记录
const fetchRecords = async () => {
  if (!selectedChainCode.value) {
    tableData.value = []
    return
  }

  loading.value = true
  try {
    const params = {
      page: currentPage.value,
      pageSize: pageSize.value,
      mainCompany: filters.mainCompany || '',
      partnerCompany: filters.partnerCompany || '',
      category: filters.category || '',
      productName: filters.productName || ''  // 品名筛选
    }
    console.log('查询排单计划表数据:', {
      serverCode: serverCode.value,
      chainCode: selectedChainCode.value,
      params
    })
    const response = await getChainRecords(serverCode.value, selectedChainCode.value, params)
    console.log('排单计划表查询响应:', response)
    if (response && response.data) {
      // 后端返回的是 PageResult，使用 list 字段而不是 records
      tableData.value = response.data.list || response.data.records || []
      total.value = response.data.total || 0
      console.log('排单计划表数据:', {
        count: tableData.value.length,
        total: total.value,
        data: tableData.value
      })
    } else {
      console.warn('排单计划表查询返回数据为空:', response)
      tableData.value = []
      total.value = 0
    }
  } catch (error) {
    console.error('获取业务记录失败:', error)
    tableData.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

// 链条变化
const handleChainChange = async () => {
  currentPage.value = 1
  await fetchCategories()
  await fetchRecords()
}

// 筛选
const handleFilter = () => {
  currentPage.value = 1
  fetchRecords()
}

// 重置
const handleReset = () => {
  filters.mainCompany = ''
  filters.partnerCompany = ''
  filters.category = ''
  filters.productName = ''
  currentPage.value = 1
  fetchRecords()
}

// 分页变化
const handleSizeChange = () => {
  currentPage.value = 1
  fetchRecords()
}

const handleCurrentChange = () => {
  fetchRecords()
}

// 监听服务器代码变化
watch(() => route.params.serverCode, (newCode) => {
  if (newCode) {
    selectedChainCode.value = ''
    fetchServers()
    fetchChains()
  }
}, { immediate: true })

// 监听链条变化，自动加载数据
watch(selectedChainCode, (newChainCode) => {
  if (newChainCode) {
    fetchCategories()
    fetchRecords()
  }
}, { immediate: false })

// 监听URL查询参数变化（从合同管理页面跳转过来时）
watch(() => route.query.productName, (newProductName) => {
  console.log('检测到品名参数变化:', newProductName)
  if (newProductName) {
    filters.productName = newProductName
    // 如果已经选中了链条，立即刷新数据
    if (selectedChainCode.value) {
      console.log('立即刷新数据，应用品名筛选:', newProductName)
      currentPage.value = 1  // 重置到第一页
      fetchRecords()
    }
  }
}, { immediate: true })

// 查看链条
const handleViewChain = () => {
  if (!selectedChainCode.value) {
    ElMessage.warning('请先选择链条')
    return
  }
  chainMindMapVisible.value = true
}

// 思维导图刷新回调
const handleMindMapRefresh = () => {
  // 刷新表格数据
  fetchRecords()
}

// 一键生成合同
const handleGenerateContracts = async () => {
  if (!selectedChainCode.value) {
    ElMessage.warning('请先选择链条')
    return
  }

  if (tableData.value.length === 0) {
    ElMessage.warning('当前链条没有数据')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确定要为当前链条生成 ${tableData.value.length} 份合同吗？`,
      '确认生成合同',
      {
        confirmButtonText: '确定生成',
        cancelButtonText: '取消',
        type: 'info'
      }
    )

    generatingContracts.value = true
    const response = await generateContracts(serverCode.value, selectedChainCode.value)

    if (response && response.success) {
      const fileCount = response.data ? response.data.length : 0
      
      // 询问是否下载
      await ElMessageBox.confirm(
        `成功生成 ${fileCount} 份合同，是否立即下载？`,
        '生成成功',
        {
          confirmButtonText: '下载合同',
          cancelButtonText: '稍后下载',
          type: 'success'
        }
      )

      // 下载合同ZIP包
      try {
        const downloadResponse = await downloadContracts(serverCode.value, selectedChainCode.value)
        
        // 创建下载链接
        const blob = new Blob([downloadResponse.data], { type: 'application/zip' })
        const url = window.URL.createObjectURL(blob)
        const link = document.createElement('a')
        link.href = url
        link.download = `contracts_${serverCode.value}_${selectedChainCode.value}.zip`
        document.body.appendChild(link)
        link.click()
        document.body.removeChild(link)
        window.URL.revokeObjectURL(url)
        
        ElMessage.success('下载成功')
      } catch (downloadError) {
        console.error('下载失败:', downloadError)
        ElMessage.error('下载失败，请稍后重试')
      }
    } else {
      ElMessage.error(response?.message || '生成合同失败')
    }
  } catch (error) {
    if (error === 'cancel') {
      return
    }
    console.error('生成合同失败:', error)
    ElMessage.error(error.response?.data?.message || error.message || '生成合同失败')
  } finally {
    generatingContracts.value = false
  }
}

// 生成单个合同
const handleGenerateSingleContract = async (row) => {
  if (!row.id) {
    ElMessage.error('记录ID不存在')
    return
  }

  try {
    // 设置当前行的加载状态
    row._generating = true
    
    // 调用后端接口生成合同
    const response = await fetch(`/api/contract/generate-single/${row.id}`, {
      method: 'GET',
      headers: {
        'Content-Type': 'application/json'
      }
    })

    if (!response.ok) {
      throw new Error('生成合同失败')
    }

    // 获取文件名
    const contentDisposition = response.headers.get('Content-Disposition')
    let fileName = `合同_${row.mainCompany}_${row.partnerCompany}.xlsx`
    if (contentDisposition) {
      const matches = /filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/.exec(contentDisposition)
      if (matches && matches[1]) {
        fileName = decodeURIComponent(matches[1].replace(/['"]/g, ''))
      }
    }

    // 下载文件
    const blob = await response.blob()
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = fileName
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)

    ElMessage.success('合同生成成功')
  } catch (error) {
    console.error('生成合同失败:', error)
    ElMessage.error(error.message || '生成合同失败')
  } finally {
    row._generating = false
  }
}

// 初始化
onMounted(async () => {
  // 检查是否有品名筛选参数（从合同管理页面跳转过来）
  if (route.query.productName) {
    filters.productName = route.query.productName
    console.log('从合同管理跳转，将自动筛选品名:', filters.productName)
  }
  
  // fetchChains 会自动选中第一个链条并触发 fetchRecords，此时会应用上面设置的筛选条件
  await fetchServers()
  await fetchChains()
})
</script>

<style scoped>
.scheduling-plan {
  height: 100%;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title {
  font-size: 18px;
  font-weight: bold;
}

.header-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-button {
  margin-right: 10px;
}

.chain-selector {
  margin-bottom: 20px;
}

.filter-bar {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
  margin-bottom: 20px;
}

.profit-value {
  color: #4caf50;
  font-weight: 600;
}

.remark-cell {
  padding: 8px 0;
  line-height: 1.6;
  word-wrap: break-word;
  word-break: break-all;
  white-space: pre-wrap;
  max-height: 80px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  color: rgba(51, 51, 51, 0.8);
}

.remark-cell.has-content {
  cursor: pointer;
}

:deep(.el-pagination) {
  display: flex;
  justify-content: flex-end;
}

:deep(.chain-mindmap-dialog) {
  .el-dialog__body {
    padding: 0;
    height: 70vh;
    overflow: hidden;
  }
}
</style>

