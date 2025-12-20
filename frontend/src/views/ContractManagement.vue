<template>
  <div class="contract-management">
    <!-- 顶部标签页 -->
    <el-tabs v-model="activeTab" class="contract-tabs">
      <el-tab-pane label="合同模版" name="templates">
        <!-- 卡片网格 -->
        <div class="contract-grid" v-loading="loading">
          <!-- 动态渲染产品名称卡片 -->
          <div
            v-for="(productName, index) in productNames"
            :key="index"
            class="contract-card"
            @click="handleCardClick(productName)"
          >
            <div class="card-header">
              <h3 class="card-title">{{ productName }}</h3>
            </div>
            <div class="card-body">
              <p class="card-description">{{ productName }}合同模板</p>
            </div>
          </div>

          <!-- 新增按钮卡片 -->
          <div class="contract-card add-card" @click="handleAddContract">
            <div class="add-icon">
              <el-icon :size="40" color="#409eff">
                <Plus />
              </el-icon>
            </div>
            <div class="add-text">添加合同</div>
          </div>
        </div>

        <!-- 空状态 -->
        <el-empty
          v-if="!loading && productNames.length === 0"
          description="暂无合同模板，请先添加产品数据"
          :image-size="120"
        />
      </el-tab-pane>

      <el-tab-pane name="history">
        <template #label>
          <span>我的合同 (0)</span>
        </template>
        <div class="empty-container">
          <el-empty description="暂无合同数据" :image-size="120" />
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 新增合同对话框 -->
    <el-dialog
      v-model="dialogVisible"
      title="选择合同类型"
      width="500px"
    >
      <el-form label-width="100px">
        <el-form-item label="合同类型">
          <el-select v-model="selectedType" placeholder="请选择合同类型" style="width: 100%">
            <el-option label="服务器合同" value="server" />
            <el-option label="显卡合同" value="gpu" />
            <el-option label="集成电路" value="ic" />
            <el-option label="芯片" value="chip" />
          </el-select>
        </el-form-item>
        <el-form-item label="合同名称">
          <el-input v-model="contractName" placeholder="请输入合同名称" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleCreateContract">
          创建
        </el-button>
      </template>
    </el-dialog>

    <!-- 产品型号设置对话框 -->
    <el-dialog
      v-model="modelDialogVisible"
      :title="`设置${selectedProductName}的产品型号`"
      width="600px"
      @close="handleModelDialogClose"
    >
      <div class="model-setting">
        <el-alert type="info" :closable="false" style="margin-bottom: 20px;">
          <template #default>
            <span>该产品型号将应用到所有品名为"{{ selectedProductName }}"的公司（共 {{ companyModelList.length }} 家）</span>
          </template>
        </el-alert>

        <!-- 产品型号输入 -->
        <el-form label-width="100px">
          <el-form-item label="品名">
            <el-tag type="primary">{{ selectedProductName }}</el-tag>
          </el-form-item>
          <el-form-item label="产品型号" required>
            <el-input
              v-model="uniformProductModel"
              placeholder="请输入产品型号（如：RH2288H V5、RTX 4090）"
              clearable
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="适用公司">
            <div class="company-list">
              <el-tag
                v-for="(company, index) in companyModelList"
                :key="index"
                size="small"
                style="margin: 4px;"
              >
                {{ company.companyName }}
              </el-tag>
            </div>
          </el-form-item>
        </el-form>
      </div>

      <template #footer>
        <el-button @click="modelDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleGenerateContract" :loading="saving">
          生成合同
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getProductNames } from '@/api/contract'
import { getCompaniesFromOrderPlan } from '@/api/autoMatch'
import { updateProductModel } from '@/api/scheduling'

const router = useRouter()

// 当前激活的标签页
const activeTab = ref('templates')

// 产品名称列表
const productNames = ref([])
const loading = ref(false)

// 对话框
const dialogVisible = ref(false)
const modelDialogVisible = ref(false)
const selectedType = ref('')
const contractName = ref('')
const selectedProductName = ref('')
const companyModelList = ref([])
const uniformProductModel = ref('')  // 统一的产品型号
const saving = ref(false)

// 获取产品名称列表
const fetchProductNames = async () => {
  loading.value = true
  try {
    const response = await getProductNames()
    if (response && response.data) {
      productNames.value = response.data
      console.log('获取到产品名称:', productNames.value)
    }
  } catch (error) {
    console.error('获取产品名称失败:', error)
    ElMessage.error('获取产品名称失败')
  } finally {
    loading.value = false
  }
}

// 点击卡片 - 打开产品型号设置对话框
const handleCardClick = async (productName) => {
  selectedProductName.value = productName
  uniformProductModel.value = ''  // 清空之前的输入
  
  // 获取该品名下的所有公司
  loading.value = true
  try {
    const response = await getCompaniesFromOrderPlan()
    if (response && response.data) {
      // 筛选出该品名的公司
      companyModelList.value = response.data
        .filter(company => company.productName === productName)
        .map(company => ({
          id: company.id,
          companyName: company.companyName,
          productName: company.productName
        }))
      
      if (companyModelList.value.length === 0) {
        ElMessage.warning(`没有找到品名为"${productName}"的公司数据`)
        return
      }
      
      // 如果所有公司都有相同的产品型号，自动填充
      const firstModel = response.data.find(c => c.productName === productName)?.productModel
      if (firstModel) {
        uniformProductModel.value = firstModel
      }
      
      modelDialogVisible.value = true
    }
  } catch (error) {
    console.error('获取公司数据失败:', error)
    ElMessage.error('获取公司数据失败')
  } finally {
    loading.value = false
  }
}

// 点击新增按钮
const handleAddContract = () => {
  selectedType.value = ''
  contractName.value = ''
  dialogVisible.value = true
}

// 创建合同
const handleCreateContract = () => {
  if (!selectedType.value) {
    ElMessage.warning('请选择合同类型')
    return
  }
  if (!contractName.value) {
    ElMessage.warning('请输入合同名称')
    return
  }

  // TODO: 后续添加创建逻辑
  ElMessage.success('合同创建成功')
  dialogVisible.value = false
  
  // 刷新列表
  fetchProductNames()
}

// 关闭产品型号对话框
const handleModelDialogClose = () => {
  companyModelList.value = []
  selectedProductName.value = ''
  uniformProductModel.value = ''
}

// 生成合同 - 保存产品型号并跳转
const handleGenerateContract = async () => {
  // 验证是否填写了产品型号
  if (!uniformProductModel.value || !uniformProductModel.value.trim()) {
    ElMessage.warning('请输入产品型号')
    return
  }
  
  saving.value = true
  
  try {
    // 直接批量更新排单计划表（scheduling_company）的产品型号
    const response = await updateProductModel(selectedProductName.value, uniformProductModel.value.trim())
    
    const updateCount = response.data || 0
    console.log(`已更新 ${updateCount} 条品名为 "${selectedProductName.value}" 的记录`)
    ElMessage.success(`已为 ${updateCount} 条记录设置产品型号`)

    modelDialogVisible.value = false
    
    // 跳转到排单计划表，并传递品名参数用于筛选
    console.log('准备跳转到排单计划表，品名:', selectedProductName.value)
    setTimeout(() => {
      router.push({
        path: '/scheduling-plan/server01',
        query: { 
          productName: selectedProductName.value,
          productModel: uniformProductModel.value.trim()
        }
      })
    }, 500)
    
  } catch (error) {
    console.error('保存产品型号失败:', error)
    ElMessage.error('保存产品型号失败')
  } finally {
    saving.value = false
  }
}

// 组件挂载时获取数据
onMounted(() => {
  fetchProductNames()
})
</script>

<style scoped>
.contract-management {
  width: 100%;
  height: 100%;
  padding: 20px;
}

.contract-tabs {
  width: 100%;
}

.contract-tabs :deep(.el-tabs__nav-wrap) {
  padding: 0;
}

.contract-tabs :deep(.el-tabs__item) {
  font-size: 15px;
  font-weight: 500;
}

.contract-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
  padding: 20px 0;
}

.contract-card {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 24px;
  cursor: pointer;
  transition: all 0.3s;
  min-height: 120px;
}

.contract-card:hover {
  border-color: #409eff;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.15);
  transform: translateY(-2px);
}

.card-header {
  margin-bottom: 12px;
}

.card-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
  margin: 0;
}

.card-body {
  margin-top: 8px;
}

.card-description {
  font-size: 13px;
  color: #909399;
  line-height: 1.6;
  margin: 0;
}

/* 新增卡片样式 */
.add-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  border: 2px dashed #dcdfe6;
  background: #fafafa;
  min-height: 120px;
}

.add-card:hover {
  border-color: #409eff;
  background: #f0f7ff;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.1);
}

.add-icon {
  margin-bottom: 8px;
}

.add-text {
  font-size: 14px;
  color: #606266;
  font-weight: 500;
}

.add-card:hover .add-text {
  color: #409eff;
}

.empty-container {
  padding: 60px 0;
  display: flex;
  justify-content: center;
}

/* 产品型号设置对话框样式 */
.model-setting {
  padding: 10px 0;
}

.company-list {
  max-height: 200px;
  overflow-y: auto;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 4px;
}

.company-list::-webkit-scrollbar {
  width: 6px;
}

.company-list::-webkit-scrollbar-thumb {
  background: #dcdfe6;
  border-radius: 3px;
}
</style>

