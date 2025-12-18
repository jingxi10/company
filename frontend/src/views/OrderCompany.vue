<template>
  <div class="order-company">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="title">报单公司列表</span>
        </div>
      </template>

      <!-- 筛选栏 -->
      <div class="filter-bar">
        <el-input
          v-model="searchKeyword"
          placeholder="请输入公司名称搜索"
          clearable
          style="width: 300px"
          @input="handleSearch"
          @clear="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>

        <el-select
          v-model="filters.userType"
          placeholder="请选择新老用户"
          clearable
          style="width: 180px"
          @change="handleFilter"
        >
          <el-option label="新用户" value="新用户" />
          <el-option label="老用户" value="老用户" />
          <el-option label="未知" value="未知" />
        </el-select>

        <el-select
          v-model="filters.profitRetention"
          placeholder="请选择利润留存"
          clearable
          style="width: 180px"
          @change="handleFilter"
        >
          <el-option label="千一" value="千一" />
          <el-option label="千二" value="千二" />
          <el-option label="千三" value="千三" />
          <el-option label="千四" value="千四" />
          <el-option label="千五" value="千五" />
          <el-option label="千六" value="千六" />
          <el-option label="千七" value="千七" />
          <el-option label="百一" value="百一" />
          <el-option label="百二" value="百二" />
          <el-option label="百三" value="百三" />
          <el-option label="百四" value="百四" />
          <el-option label="百五" value="百五" />
          <el-option label="百六" value="百六" />
          <el-option label="百七" value="百七" />
        </el-select>

        <el-select
          v-model="filters.category"
          placeholder="请选择类目"
          clearable
          style="width: 180px"
          @change="handleFilter"
        >
          <el-option 
            v-for="category in categoryOptions" 
            :key="category" 
            :label="category" 
            :value="category" 
          />
        </el-select>

        <el-select
          v-model="filters.hasTransferLimit"
          placeholder="转账限额"
          clearable
          style="width: 180px"
          @change="handleFilter"
        >
          <el-option label="有转账限额" value="yes" />
          <el-option label="无转账限额" value="no" />
        </el-select>

        <el-button @click="handleReset">重置</el-button>
      </div>

      <!-- 表格 -->
      <el-table
        :data="paginatedData"
        v-loading="loading"
        style="width: 100%; margin-top: 20px"
        :default-sort="{ prop: 'invoiceAmount', order: 'descending' }"
      >
        <el-table-column prop="companyName" label="公司" width="180" fixed />
        <el-table-column prop="userType" label="新老用户" width="120">
          <template #default="{ row }">
            <el-tag :type="getUserTypeTag(row.userType)">{{ row.userType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="invoiceAmount" label="开票量" sortable width="120" sort-orders="['descending', 'ascending']" />
        
        <el-table-column label="利润" width="120" sortable>
          <template #default="{ row }">
            <span class="profit-value">{{ calculateProfit(row.invoiceAmount, row.profitRetention) }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="profitRetention" label="利润留存" width="120" />
        
        <el-table-column prop="category" label="类目" width="180" show-overflow-tooltip />
        
        <el-table-column label="备注" min-width="300">
          <template #default="{ row }">
            <div 
              class="remark-cell"
              :class="{ 'has-content': row.remark }"
              @click="handleShowRemark(row)"
            >
              {{ row.remark || '无' }}
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="ticketAmount" label="票额(万)" width="150" />

        <el-table-column label="转账限额(万)" width="160">
          <template #default="{ row }">
            <span 
              v-if="row.transferLimit && row.transferLimit > 0"
              class="transfer-limit-link"
              @click="handleShowDetail(row)"
            >
              {{ row.transferLimit }}
            </span>
            <span v-else class="transfer-limit-empty">
              {{ row.transferLimit || 0 }}
            </span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="handleShowDetail(row)">详细信息</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="totalRecords"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        style="margin-top: 20px; justify-content: flex-end"
      />
    </el-card>

    <!-- 详细信息弹窗 -->
    <CompanyDetail
      v-model:visible="detailVisible"
      :company-id="currentCompanyId"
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
          <el-icon><OfficeBuilding /></el-icon>
          {{ currentRemarkCompany }}
        </div>
        <div class="remark-content">
          {{ currentRemark || '暂无备注' }}
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, OfficeBuilding } from '@element-plus/icons-vue'
import { getOrderCompanies, updateOrderCompany } from '@/api/company'
import CompanyDetail from '@/components/CompanyDetail.vue'

// 搜索关键词
const searchKeyword = ref('')

// 筛选条件
const filters = reactive({
  userType: '',
  profitRetention: '',
  category: '', // 类目筛选
  hasTransferLimit: '' // 转账限额筛选：yes-有，no-无
})

// 类目选项（动态生成）
const categoryOptions = ref([])

// 表格数据
const allTableData = ref([]) // 存储所有数据
const loading = ref(false)

// 过滤后的表格数据（用于客户端筛选）
const tableData = computed(() => {
  let filteredData = allTableData.value
  
  // 应用搜索关键词筛选
  if (searchKeyword.value) {
    const firstChar = searchKeyword.value.charAt(0)
    filteredData = filteredData.filter(item => {
      return item.companyName && item.companyName.includes(firstChar)
    })
  }
  
  // 应用类目筛选
  if (filters.category) {
    filteredData = filteredData.filter(item => {
      return item.category === filters.category
    })
  }
  
  // 应用转账限额筛选
  if (filters.hasTransferLimit === 'yes') {
    filteredData = filteredData.filter(item => {
      return item.transferLimit && item.transferLimit > 0
    })
  } else if (filters.hasTransferLimit === 'no') {
    filteredData = filteredData.filter(item => {
      return !item.transferLimit || item.transferLimit === 0
    })
  }
  
  return filteredData
})

// 当前页显示的数据（用于分页）
const paginatedData = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return tableData.value.slice(start, end)
})

// 总记录数（用于分页）
const totalRecords = computed(() => {
  return tableData.value.length
})

// 分页
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

// 详情弹窗
const detailVisible = ref(false)
const currentCompanyId = ref(null)

// 备注弹窗
const remarkDialogVisible = ref(false)
const currentRemark = ref('')
const currentRemarkCompany = ref('')

// 获取用户类型标签
const getUserTypeTag = (type) => {
  const tagMap = {
    '新用户': 'success',
    '老用户': 'warning',
    '未知': 'info'
  }
  return tagMap[type] || 'info'
}

// 计算利润
const calculateProfit = (invoiceAmount, profitRetention) => {
  if (!invoiceAmount || !profitRetention) {
    return '0'
  }

  // 利润留存转换规则
  const retentionMap = {
    '千一': 10,
    '千二': 20,
    '千三': 30,
    '千四': 40,
    '千五': 50,
    '千六': 60,
    '千七': 70,
    '千十': 100,
    '百一': 100,
    '百二': 200,
    '百三': 300,
    '百四': 400,
    '百五': 500,
    '百六': 600,
    '百七': 700
  }

  const retentionValue = retentionMap[profitRetention]
  
  if (!retentionValue) {
    return '0'
  }

  // 计算利润：开票量 × 利润留存值
  const profit = parseFloat(invoiceAmount) * retentionValue
  
  // 格式化显示，保留2位小数
  return profit.toFixed(2)
}

// 获取报单公司列表
const fetchOrderCompanies = async () => {
  loading.value = true
  try {
    // 获取所有数据（不分页，用于前端筛选）
    const params = {
      userType: filters.userType,
      profitRetention: filters.profitRetention,
      sort: 'invoiceAmount',
      order: 'desc',
      page: 1,
      pageSize: 1000 // 获取所有数据
    }
    const response = await getOrderCompanies(params)
    console.log('报单公司API响应:', response)
    
    // 后端返回格式: { code: 200, data: { list: [], total: 0 } }
    if (response.data) {
      allTableData.value = response.data.list || []
      total.value = response.data.total || 0
    } else {
      // 兼容其他格式
      allTableData.value = response.list || []
    total.value = response.total || 0
    }
    
    // 提取所有类目选项
    extractCategoryOptions()
    
    // 重置分页到第一页
    currentPage.value = 1
  } catch (error) {
    console.error('获取报单公司列表失败:', error)
    ElMessage.error('获取报单公司列表失败，请检查后端服务是否启动')
  } finally {
    loading.value = false
  }
}

// 提取类目选项
const extractCategoryOptions = () => {
  const categories = new Set()
  allTableData.value.forEach(item => {
    if (item.category && item.category.trim()) {
      categories.add(item.category.trim())
    }
  })
  categoryOptions.value = Array.from(categories).sort()
}

// 搜索处理（实时搜索）
const handleSearch = () => {
  // 由于使用了computed，搜索会自动触发
  // 这里可以添加额外的逻辑，比如重置分页等
  currentPage.value = 1
}

// 字段实时更新（已禁用，字段改为只读）
// const handleFieldUpdate = async (row, field) => {
//   try {
//     const data = {
//       [field]: row[field]
//     }
//     await updateOrderCompany(row.id, data)
//     ElMessage.success('更新成功')
//   } catch (error) {
//     console.error('更新失败:', error)
//     fetchOrderCompanies()
//   }
// }

// 筛选
const handleFilter = () => {
  currentPage.value = 1
  fetchOrderCompanies()
}

// 重置
const handleReset = () => {
  searchKeyword.value = ''
  filters.userType = ''
  filters.profitRetention = ''
  filters.category = ''
  filters.hasTransferLimit = ''
  currentPage.value = 1
  handleFilter()
}

// 查看详情
const handleShowDetail = (row) => {
  currentCompanyId.value = row.id
  detailVisible.value = true
}

// 查看备注详情
const handleShowRemark = (row) => {
  if (row.remark) {
    currentRemark.value = row.remark
    currentRemarkCompany.value = row.companyName
    remarkDialogVisible.value = true
  }
}

// 分页变化
const handleSizeChange = () => {
  currentPage.value = 1
}

const handleCurrentChange = () => {
  // 页码变化时不需要重新请求数据，computed会自动处理
}

// 初始化
onMounted(() => {
  fetchOrderCompanies()
})
</script>

<style scoped>
.order-company {
  height: 100%;
  animation: fadeIn 0.5s ease-in;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  position: relative;
}

.title {
  font-size: 20px;
  font-weight: 700;
  color: #1976d2;
  letter-spacing: 2px;
  text-shadow: 0 2px 10px rgba(33, 150, 243, 0.2);
  position: relative;
  padding-left: 15px;
}

.title::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 4px;
  height: 20px;
  background: linear-gradient(180deg, #2196f3, #1976d2);
  border-radius: 2px;
  box-shadow: 0 0 10px rgba(33, 150, 243, 0.4);
}

.filter-bar {
  display: flex;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
  padding: 20px 0;
}

.filter-bar .el-input {
  transition: all 0.3s;
}

.filter-bar .el-select {
  transition: all 0.3s;
}

.filter-bar .el-button {
  transition: all 0.3s;
}

:deep(.el-pagination) {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

:deep(.el-input-number .el-input__inner) {
  text-align: left;
}

.transfer-limit-link {
  color: #2196f3;
  cursor: pointer;
  text-decoration: none;
  transition: all 0.3s;
  font-weight: 500;
  position: relative;
  padding: 2px 0;
}

.transfer-limit-link::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 0;
  width: 0;
  height: 1px;
  background: #2196f3;
  transition: width 0.3s;
  box-shadow: 0 0 5px rgba(33, 150, 243, 0.4);
}

.transfer-limit-link:hover {
  color: #66bb6a;
  font-weight: 600;
  text-shadow: 0 0 8px rgba(33, 150, 243, 0.3);
}

.transfer-limit-link:hover::after {
  width: 100%;
}

.transfer-limit-empty {
  color: rgba(51, 51, 51, 0.4);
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
  transition: all 0.3s;
}

.remark-cell.has-content {
  cursor: pointer;
  position: relative;
}

.remark-cell.has-content::before {
  content: '';
  position: absolute;
  left: -5px;
  top: 0;
  width: 2px;
  height: 0;
  background: #2196f3;
  transition: height 0.3s;
  box-shadow: 0 0 5px rgba(33, 150, 243, 0.4);
}

.remark-cell.has-content:hover {
  color: #2196f3;
  font-weight: 500;
  text-shadow: 0 0 8px rgba(33, 150, 243, 0.2);
  padding-left: 8px;
}

.remark-cell.has-content:hover::before {
  height: 100%;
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
  color: #2196f3;
  margin-bottom: 15px;
  padding-bottom: 15px;
  border-bottom: 1px solid rgba(33, 150, 243, 0.3);
  text-shadow: 0 2px 8px rgba(33, 150, 243, 0.2);
}

.remark-content {
  font-size: 14px;
  line-height: 1.8;
  color: rgba(51, 51, 51, 0.8);
  white-space: pre-wrap;
  word-wrap: break-word;
  padding: 15px;
  background: rgba(33, 150, 243, 0.08);
  border-radius: 8px;
  border: 1px solid rgba(33, 150, 243, 0.3);
  min-height: 100px;
  max-height: 400px;
  overflow-y: auto;
  box-shadow: inset 0 2px 8px rgba(33, 150, 243, 0.1);
}

.remark-content::-webkit-scrollbar {
  width: 6px;
}

.remark-content::-webkit-scrollbar-track {
  background: rgba(33, 150, 243, 0.05);
}

.remark-content::-webkit-scrollbar-thumb {
  background: rgba(33, 150, 243, 0.3);
  border-radius: 3px;
}

.profit-value {
  color: #66bb6a;
  font-weight: 600;
  font-size: 14px;
  text-shadow: 0 0 8px rgba(102, 187, 106, 0.4);
}
</style>

