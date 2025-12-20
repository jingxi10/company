<template>
  <div class="company-management">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="title">报单公司管理</span>
        </div>
      </template>

      <!-- 搜索栏 -->
      <div class="search-bar">
        <el-input
          v-model="searchKeyword"
          placeholder="请输入公司名称搜索"
          style="width: 300px"
          clearable
          @input="handleSearch"
          @clear="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" :icon="Plus" @click="handleAdd">新增公司</el-button>
        <el-button
          type="danger"
          :icon="Delete"
          :disabled="selectedIds.length === 0"
          @click="handleBatchDelete"
        >
          批量删除
        </el-button>
      </div>

      <!-- 表格 -->
      <el-table
        :data="tableData"
        v-loading="loading"
        @selection-change="handleSelectionChange"
        style="width: 100%; margin-top: 20px"
      >
        <el-table-column type="selection" width="55" />
        <el-table-column prop="companyName" label="公司名称" width="180" />
        <el-table-column prop="userType" label="新老用户" width="120">
          <template #default="{ row }">
            <el-tag :type="getUserTypeTag(row.userType)">{{ row.userType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="invoiceAmount" label="开票量" sortable width="120" />
        <el-table-column prop="profitRetention" label="利润留存" width="120" />
        <el-table-column prop="category" label="类目" width="150" />
        <el-table-column prop="ticketAmount" label="票额(万)" width="120" />
        <el-table-column prop="transferLimit" label="转账限额(万)" width="130" />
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
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link :icon="Edit" @click="handleEdit(row)">编辑</el-button>
            <el-button type="danger" link :icon="Delete" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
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

    <!-- 新增/编辑弹窗 -->
    <CompanyForm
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
          <el-icon><OfficeBuilding /></el-icon>
          {{ currentRemarkCompany }}
        </div>
        <div class="remark-content">
          {{ currentRemark || '暂无备注' }}
        </div>
      </div>
    </el-dialog>

    <!-- 批量删除验证弹窗 -->
    <el-dialog
      v-model="authDialogVisible"
      title="安全验证"
      width="400px"
      :close-on-click-modal="false"
      @close="resetAuthForm"
    >
      <el-form :model="authForm" label-width="80px">
        <el-form-item label="账号">
          <el-input v-model="authForm.username" placeholder="请输入管理员账号" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input 
            v-model="authForm.password" 
            type="password" 
            placeholder="请输入密码" 
            show-password
            @keyup.enter="verifyAndBatchDelete"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="authDialogVisible = false">取消</el-button>
          <el-button type="danger" @click="verifyAndBatchDelete">确认删除</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus, Edit, Delete, OfficeBuilding } from '@element-plus/icons-vue'
import { getCompanies, deleteCompany, batchDeleteCompanies } from '@/api/company'
import CompanyForm from '@/components/CompanyForm.vue'

// 搜索关键词
const searchKeyword = ref('')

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

// 验证弹窗
const authDialogVisible = ref(false)
const authForm = reactive({
  username: '',
  password: ''
})

// 重置验证表单
const resetAuthForm = () => {
  authForm.username = ''
  authForm.password = ''
}

// 验证并执行批量删除
const verifyAndBatchDelete = async () => {
  // 简单验证逻辑 (演示用)
  // 账号: admin
  // 密码: 123456
  if (!authForm.username || !authForm.password) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  
  if (authForm.username === 'admin' && authForm.password === '123456') {
    authDialogVisible.value = false
    // 验证通过，执行删除
    try {
      await batchDeleteCompanies(selectedIds.value)
      ElMessage.success('批量删除成功')
      selectedIds.value = []
      fetchCompanies()
    } catch (error) {
      console.error('批量删除失败:', error)
    }
  } else {
    ElMessage.error('账号或密码错误')
  }
}

// 获取用户类型标签
const getUserTypeTag = (type) => {
  const tagMap = {
    '新用户': 'success',
    '老用户': 'warning',
    '未知': 'info'
  }
  return tagMap[type] || 'info'
}

// 获取公司列表
const fetchCompanies = async () => {
  loading.value = true
  try {
    const params = {
      keyword: searchKeyword.value,
      page: currentPage.value,
      pageSize: pageSize.value
    }
    const response = await getCompanies(params)
    console.log('API响应数据:', response)
    
    // 后端返回格式: { code: 200, data: { list: [], total: 0 } }
    if (response.data) {
      tableData.value = response.data.list || []
      total.value = response.data.total || 0
    } else {
      // 兼容其他格式
      tableData.value = response.list || []
    total.value = response.total || 0
    }
  } catch (error) {
    console.error('获取公司列表失败:', error)
    ElMessage.error('获取公司列表失败，请检查后端服务是否启动')
  } finally {
    loading.value = false
  }
}

// 搜索
const handleSearch = () => {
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
    `确定要删除公司 "${row.companyName}" 吗?`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      await deleteCompany(row.id)
      ElMessage.success('删除成功')
      fetchCompanies()
    } catch (error) {
      console.error('删除失败:', error)
    }
  }).catch(() => {})
}

// 批量删除
const handleBatchDelete = () => {
  if (selectedIds.value.length === 0) {
    ElMessage.warning('请先选择要删除的公司')
    return
  }
  authDialogVisible.value = true
}

// 表格选择变化
const handleSelectionChange = (selection) => {
  selectedIds.value = selection.map(item => item.id)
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
  if (row.remark) {
    currentRemark.value = row.remark
    currentRemarkCompany.value = row.companyName
    remarkDialogVisible.value = true
  }
}

// 初始化
onMounted(() => {
  fetchCompanies()
})
</script>

<style scoped>
.company-management {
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

.search-bar {
  display: flex;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
  padding: 20px 0;
}

.search-bar .el-input {
  transition: all 0.3s;
}

.search-bar .el-button {
  transition: all 0.3s;
}

:deep(.el-pagination) {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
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
</style>

