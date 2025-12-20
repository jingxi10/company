<template>
  <div class="scheduling-company-management">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="title">
            <el-icon v-if="Calendar"><Calendar /></el-icon>
            <span v-else>📅</span>
            排单公司管理
          </span>
          <div class="header-tips">
            <el-tag type="info" size="small">管理排单计划表中的业务记录</el-tag>
          </div>
        </div>
      </template>

      <!-- 搜索栏 -->
      <div class="search-bar">
        <el-input
          v-model="searchKeyword"
          placeholder="请输入上游或下游名称搜索"
          style="width: 300px"
          clearable
          @input="handleSearch"
          @clear="handleSearch"
        >
          <template #prefix>
            <el-icon v-if="Search"><Search /></el-icon>
          </template>
        </el-input>

        <el-select
          v-model="filters.serverName"
          placeholder="请选择服务器"
          clearable
          style="width: 150px"
          @change="handleFilter"
        >
          <el-option label="服务器01" value="服务器01" />
          <el-option label="服务器02" value="服务器02" />
        </el-select>

        <el-select
          v-model="filters.chainName"
          placeholder="请选择链条"
          clearable
          style="width: 150px"
          @change="handleFilter"
        >
          <el-option label="链条A" value="链条A" />
          <el-option label="链条B" value="链条B" />
        </el-select>

        <el-button type="primary" :icon="Plus || undefined" @click="handleAdd">新增排单公司</el-button>
        <el-button
          type="danger"
          :icon="Delete || undefined"
          :disabled="!selectedIds || selectedIds.length === 0"
          @click="handleBatchDelete"
        >
          批量删除
        </el-button>
      </div>

      <!-- 表格 -->
      <el-table
        v-if="mounted"
        :data="tableData"
        v-loading="loading"
        @selection-change="handleSelectionChange"
        style="width: 100%; margin-top: 20px"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column prop="serverName" label="服务器" width="120">
          <template #default="{ row }">
            <span v-if="row && row.serverName">{{ row.serverName }}</span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="chainName" label="链条" width="120">
          <template #default="{ row }">
            <span v-if="row && row.chainName">{{ row.chainName }}</span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="mainCompany" label="上游" width="180">
          <template #default="{ row }">
            <span v-if="row && row.mainCompany">{{ row.mainCompany }}</span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="partnerCompany" label="下游" width="180">
          <template #default="{ row }">
            <span v-if="row && row.partnerCompany">{{ row.partnerCompany }}</span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="quantity" label="件数" width="100" sortable>
          <template #default="{ row }">
            <span v-if="row && row.quantity !== null && row.quantity !== undefined">{{ row.quantity }}</span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="unitPrice" label="单价" width="120" sortable>
          <template #default="{ row }">
            <span class="money-value" v-if="row && row.unitPrice !== null && row.unitPrice !== undefined">
              ¥{{ formatNumber(row.unitPrice) }}
            </span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="totalPrice" label="总价" width="120" sortable>
          <template #default="{ row }">
            <span class="money-value" v-if="row && row.totalPrice !== null && row.totalPrice !== undefined">
              ¥{{ formatNumber(row.totalPrice) }}
            </span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="amount" label="金额数" width="120" sortable>
          <template #default="{ row }">
            <span class="money-value" v-if="row && row.amount !== null && row.amount !== undefined">
              ¥{{ formatNumber(row.amount) }}
            </span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="profit" label="利润" width="120" sortable>
          <template #default="{ row }">
            <span class="profit-value" v-if="row && row.profit !== null && row.profit !== undefined">
              ¥{{ formatNumber(row.profit) }}
            </span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="category" label="类目" width="150" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag v-if="row && row.category" size="small" type="warning">{{ row.category }}</el-tag>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="bizDate" label="业务日期" width="120" sortable>
          <template #default="{ row }">
            <span v-if="row && row.bizDate">{{ formatDate(row.bizDate) }}</span>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="300">
          <template #default="{ row }">
            <div 
              v-if="row"
              class="remark-cell"
              :class="{ 'has-content': row.remark }"
              @click="handleShowRemark(row)"
            >
              {{ row.remark || '无' }}
            </div>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <template v-if="row && row.id && mounted">
              <el-button type="primary" link :icon="Edit || undefined" @click="handleEdit(row)">编辑</el-button>
              <el-button type="danger" link :icon="Delete || undefined" @click="handleDelete(row)">删除</el-button>
            </template>
            <span v-else style="color: #909399;">-</span>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
        v-if="mounted"
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="total || 0"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        style="margin-top: 20px; justify-content: flex-end"
      />
    </el-card>

    <!-- 新增/编辑弹窗 -->
    <SchedulingCompanyForm
      v-model:visible="dialogVisible"
      :form-data="currentCompany"
      :is-edit="isEdit"
      @success="handleFormSuccess"
    />

    <!-- 备注详情弹窗 -->
    <el-dialog
      v-model="remarkDialogVisible"
      title="备注详情"
      width="600px"
      :close-on-click-modal="true"
    >
      <div class="remark-detail">
        <div class="remark-company-name">
          <el-icon v-if="OfficeBuilding"><OfficeBuilding /></el-icon>
          <span v-else>🏢</span>
          {{ currentRemarkCompany || '公司信息' }}
        </div>
        <div class="remark-content">
          {{ currentRemark || '暂无备注' }}
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount, computed, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus, Edit, Delete, OfficeBuilding, Document, Calendar } from '@element-plus/icons-vue'
import { 
  getSchedulingCompanies, 
  deleteSchedulingCompany, 
  batchDeleteSchedulingCompanies 
} from '@/api/schedulingCompany'
import SchedulingCompanyForm from '@/components/SchedulingCompanyForm.vue'

// 组件挂载状态
const mounted = ref(false)

// 搜索关键词
const searchKeyword = ref('')

// 筛选条件
const filters = reactive({
  serverName: '',
  chainName: ''
})

// 表格数据
const tableData = ref([])
const loading = ref(false)
const selectedIds = ref([])

// 分页
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

// 弹窗
const dialogVisible = ref(false)
const isEdit = ref(false)
const currentCompany = ref(null)

// 备注弹窗
const remarkDialogVisible = ref(false)
const currentRemark = ref('')
const currentRemarkCompany = ref('')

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

// 获取排单公司列表
const fetchCompanies = async () => {
  if (!mounted.value) return
  
  loading.value = true
  try {
    const params = {
      keyword: searchKeyword.value || '',
      serverName: filters.serverName || '',
      chainName: filters.chainName || '',
      page: currentPage.value || 1,
      pageSize: pageSize.value || 10
    }
    const response = await getSchedulingCompanies(params)
    
    // 确保数据安全初始化
    if (!mounted.value) return // 组件已卸载，不更新数据
    
    if (response && response.data) {
      tableData.value = Array.isArray(response.data.list) ? response.data.list : []
      total.value = response.data.total || 0
    } else if (response && response.list) {
      tableData.value = Array.isArray(response.list) ? response.list : []
      total.value = response.total || 0
    } else {
      tableData.value = []
      total.value = 0
    }
  } catch (error) {
    if (!mounted.value) return // 组件已卸载，不显示错误
    
    console.error('获取排单公司列表失败:', error)
    ElMessage.error('获取排单公司列表失败，请检查后端服务是否启动')
    tableData.value = []
    total.value = 0
  } finally {
    if (mounted.value) {
      loading.value = false
    }
  }
}

// 搜索
const handleSearch = () => {
  currentPage.value = 1
  fetchCompanies()
}

// 筛选
const handleFilter = () => {
  currentPage.value = 1
  fetchCompanies()
}

// 新增
const handleAdd = () => {
  isEdit.value = false
  currentCompany.value = null
  dialogVisible.value = true
}

// 编辑
const handleEdit = (row) => {
  isEdit.value = true
  currentCompany.value = { ...row }
  dialogVisible.value = true
}

// 删除
const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定要删除这条排单记录吗?`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      await deleteSchedulingCompany(row.id)
      ElMessage.success('删除成功')
      fetchCompanies()
    } catch (error) {
      console.error('删除失败:', error)
    }
  }).catch(() => {})
}

// 批量删除
const handleBatchDelete = () => {
  ElMessageBox.confirm(
    `确定要删除选中的 ${selectedIds.value.length} 条记录吗?`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      await batchDeleteSchedulingCompanies(selectedIds.value)
      ElMessage.success('批量删除成功')
      selectedIds.value = []
      fetchCompanies()
    } catch (error) {
      console.error('批量删除失败:', error)
    }
  }).catch(() => {})
}

// 表格选择变化
const handleSelectionChange = (selection) => {
  if (!mounted.value || !selection) {
    selectedIds.value = []
    return
  }
  try {
    selectedIds.value = Array.isArray(selection)
      ? selection
          .filter(item => item && item !== null && item !== undefined && item.id)
          .map(item => item.id)
      : []
  } catch (e) {
    console.error('处理选择变化错误:', e)
    selectedIds.value = []
  }
}

// 分页变化
const handleSizeChange = () => {
  fetchCompanies()
}

const handleCurrentChange = () => {
  fetchCompanies()
}

// 表单提交成功
const handleFormSuccess = () => {
  fetchCompanies()
}

// 查看备注详情
const handleShowRemark = (row) => {
  if (row && row.remark) {
    currentRemark.value = row.remark || ''
    currentRemarkCompany.value = `${row.mainCompany || ''} - ${row.partnerCompany || ''}`
    remarkDialogVisible.value = true
  }
}

// 初始化
onMounted(async () => {
  // 确保数据初始化
  tableData.value = []
  total.value = 0
  selectedIds.value = []
  
  // 等待下一个 tick 确保 DOM 已挂载
  await nextTick()
  mounted.value = true
  
  // 延迟加载数据，确保组件完全挂载
  setTimeout(() => {
    fetchCompanies()
  }, 100)
})

// 组件卸载前清理
onBeforeUnmount(() => {
  mounted.value = false
  tableData.value = []
  selectedIds.value = []
})
</script>

<style scoped>
.scheduling-company-management {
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
  display: flex;
  align-items: center;
  gap: 8px;
  color: #409eff;
}

.header-tips {
  display: flex;
  align-items: center;
  gap: 10px;
}

.search-bar {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
}

.profit-value {
  color: #4caf50;
  font-weight: 600;
  font-size: 14px;
}

.money-value {
  color: #409eff;
  font-weight: 500;
  font-size: 14px;
}

:deep(.el-pagination) {
  display: flex;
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
}

.remark-cell.has-content {
  cursor: pointer;
  transition: all 0.3s;
}

.remark-cell.has-content:hover {
  color: #1976d2;
  font-weight: 500;
  text-shadow: 0 0 5px rgba(25, 118, 210, 0.2);
}

.remark-detail {
  padding: 10px;
}

.remark-company-name {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #1976d2;
  margin-bottom: 15px;
  padding-bottom: 15px;
  border-bottom: 2px solid rgba(25, 118, 210, 0.2);
}

.remark-content {
  font-size: 14px;
  line-height: 1.8;
  color: #555;
  white-space: pre-wrap;
  word-wrap: break-word;
  padding: 15px;
  background: rgba(25, 118, 210, 0.05);
  border-radius: 8px;
  border: 1px solid rgba(25, 118, 210, 0.15);
  min-height: 100px;
  max-height: 400px;
  overflow-y: auto;
}
</style>
