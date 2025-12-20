<template>
  <el-dialog
    :model-value="visible"
    :title="isEdit ? '编辑排单公司' : '新增排单公司'"
    width="700px"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="120px"
    >
      <el-form-item label="服务器名称" prop="serverName">
        <el-select 
          v-model="form.serverName" 
          placeholder="请选择服务器" 
          style="width: 100%"
          @change="handleServerNameChange"
          filterable
          allow-create
        >
          <el-option label="服务器01" value="服务器01" />
          <el-option label="服务器02" value="服务器02" />
        </el-select>
        <div style="color: #909399; font-size: 12px; margin-top: 4px;">
          <el-icon><InfoFilled /></el-icon>
          可以直接输入自定义服务器名称
        </div>
      </el-form-item>

      <el-form-item label="链条名称" prop="chainName">
        <el-select 
          v-model="form.chainName" 
          placeholder="请选择链条" 
          style="width: 100%"
          @change="handleChainNameChange"
          filterable
          allow-create
        >
          <el-option label="链条A" value="链条A" />
          <el-option label="链条B" value="链条B" />
        </el-select>
        <div style="color: #909399; font-size: 12px; margin-top: 4px;">
          <el-icon><InfoFilled /></el-icon>
          可以直接输入自定义链条名称
        </div>
      </el-form-item>

      <el-form-item label="上游名称" prop="mainCompany">
        <el-input
          v-model="form.mainCompany"
          placeholder="请输入上游名称"
        />
      </el-form-item>

      <el-form-item label="下游名称" prop="partnerCompany">
        <el-input
          v-model="form.partnerCompany"
          placeholder="请输入下游名称"
        />
      </el-form-item>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="件数" prop="quantity">
            <el-input-number
              v-model="form.quantity"
              :min="0"
              :precision="0"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="单价" prop="unitPrice">
            <el-input-number
              v-model="form.unitPrice"
              :min="0"
              :precision="2"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="总价" prop="totalPrice">
            <el-input-number
              v-model="form.totalPrice"
              :min="0"
              :precision="2"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="金额数" prop="amount">
            <el-input-number
              v-model="form.amount"
              :min="0"
              :precision="2"
              controls-position="right"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="利润" prop="profit">
        <el-input-number
          v-model="form.profit"
          :min="0"
          :precision="2"
          controls-position="right"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="类目" prop="category">
        <el-input v-model="form.category" placeholder="请输入类目" />
      </el-form-item>

      <el-form-item label="业务日期" prop="bizDate">
        <el-date-picker
          v-model="form.bizDate"
          type="date"
          placeholder="请选择业务日期"
          format="YYYY-MM-DD"
          value-format="YYYY-MM-DD"
          style="width: 100%"
        />
        <div style="color: #909399; font-size: 12px; margin-top: 4px;">
          可选，用于记录业务发生日期
        </div>
      </el-form-item>

      <el-form-item label="备注" prop="remark">
        <el-input
          v-model="form.remark"
          type="textarea"
          :rows="4"
          placeholder="请输入备注"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="handleClose">取消</el-button>
      <el-button type="primary" @click="handleSubmit">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { InfoFilled } from '@element-plus/icons-vue'
import { addSchedulingCompany, updateSchedulingCompany } from '@/api/schedulingCompany'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  formData: {
    type: Object,
    default: null
  },
  isEdit: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:visible', 'success'])

const formRef = ref(null)

// 处理服务器名称变化（支持自定义输入）
const handleServerNameChange = (value) => {
  // Element Plus 的 allow-create 会自动处理新值
  if (value && value.trim()) {
    form.serverName = value.trim()
  }
}

// 处理链条名称变化（支持自定义输入）
const handleChainNameChange = (value) => {
  // Element Plus 的 allow-create 会自动处理新值
  if (value && value.trim()) {
    form.chainName = value.trim()
  }
}

const form = reactive({
  serverName: '服务器01',
  chainName: '链条A',
  mainCompany: '',
  partnerCompany: '',
  quantity: 0,
  unitPrice: 0.00,
  totalPrice: 0.00,
  amount: 0.00,
  profit: 0.00,
  category: '',
  remark: '',
  bizDate: null
})

const rules = {
  serverName: [
    { required: true, message: '请选择服务器名称', trigger: 'change' }
  ],
  chainName: [
    { required: true, message: '请选择链条名称', trigger: 'change' }
  ],
  mainCompany: [
    { required: true, message: '请输入上游名称', trigger: 'blur' }
  ],
  partnerCompany: [
    { required: true, message: '请输入下游名称', trigger: 'blur' }
  ],
  quantity: [
    { required: true, message: '请输入件数', trigger: 'blur' }
  ],
  unitPrice: [
    { required: true, message: '请输入单价', trigger: 'blur' }
  ],
  totalPrice: [
    { required: true, message: '请输入总价', trigger: 'blur' }
  ],
  amount: [
    { required: true, message: '请输入金额数', trigger: 'blur' }
  ],
  profit: [
    { required: true, message: '请输入利润', trigger: 'blur' }
  ]
}

// 重置表单 - 必须在 watch 之前定义
const resetForm = () => {
  Object.assign(form, {
    serverName: '服务器01',
    chainName: '链条A',
    mainCompany: '',
    partnerCompany: '',
    quantity: 0,
    unitPrice: 0.00,
    totalPrice: 0.00,
    amount: 0.00,
    profit: 0.00,
    category: '',
    remark: '',
    bizDate: null
  })
  // 延迟清除验证，确保 formRef 已初始化
  if (formRef.value) {
    formRef.value.clearValidate()
  }
}

// 监听formData变化，填充表单
watch(() => props.formData, (newData) => {
  if (newData) {
    Object.assign(form, {
      serverName: newData.serverName || '服务器01',
      chainName: newData.chainName || '链条A',
      mainCompany: newData.mainCompany || '',
      partnerCompany: newData.partnerCompany || '',
      quantity: newData.quantity || 0,
      unitPrice: newData.unitPrice || 0.00,
      totalPrice: newData.totalPrice || 0.00,
      amount: newData.amount || 0.00,
      profit: newData.profit || 0.00,
      category: newData.category || '',
      remark: newData.remark || '',
      bizDate: newData.bizDate || null
    })
  } else {
    resetForm()
  }
}, { immediate: true })

// 关闭弹窗
const handleClose = () => {
  emit('update:visible', false)
  resetForm()
}

// 提交表单
const handleSubmit = async () => {
  if (!formRef.value) {
    ElMessage.warning('表单未初始化')
    return
  }
  
  try {
    await formRef.value.validate()
  } catch (error) {
    // 验证失败，不继续执行
    return
  }
  
  try {
    const submitData = { ...form }
    
    if (props.isEdit && props.formData?.id) {
      await updateSchedulingCompany(props.formData.id, submitData)
      ElMessage.success('更新成功')
    } else {
      await addSchedulingCompany(submitData)
      ElMessage.success('新增成功')
    }
    
    emit('success')
    handleClose()
  } catch (error) {
    console.error('提交失败:', error)
    ElMessage.error(error.response?.data?.message || error.message || '操作失败')
  }
}
</script>

<style scoped>
:deep(.el-form-item) {
  margin-bottom: 18px;
}
</style>
