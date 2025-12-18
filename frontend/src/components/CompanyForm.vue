<template>
  <el-dialog
    :model-value="visible"
    :title="isEdit ? '编辑公司' : '新增公司'"
    width="600px"
    @close="handleClose"
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="120px"
    >
      <el-form-item label="公司名称" prop="companyName">
        <el-input
          v-model="form.companyName"
          placeholder="请输入公司名称"
          :disabled="isEdit"
        />
      </el-form-item>

      <el-form-item label="公司类型" prop="companyType" v-if="!isEdit">
        <el-select v-model="form.companyType" placeholder="请选择公司类型" style="width: 100%">
          <el-option label="报单公司" value="报单公司" />
          <el-option label="提额公司" value="提额公司" />
        </el-select>
        <div style="color: #909399; font-size: 12px; margin-top: 4px;">
          <el-icon><InfoFilled /></el-icon>
          系统会根据备注关键词自动分类（暂未升级、需要提额、提额中、提额失败）
        </div>
      </el-form-item>

      <el-form-item label="新老用户" prop="userType">
        <el-select v-model="form.userType" placeholder="请选择" style="width: 100%">
          <el-option label="新用户" value="新用户" />
          <el-option label="老用户" value="老用户" />
          <el-option label="未知" value="未知" />
        </el-select>
      </el-form-item>

      <el-form-item label="开票量" prop="invoiceAmount">
        <el-input-number
          v-model="form.invoiceAmount"
          :min="0"
          :precision="2"
          controls-position="right"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="利润留存" prop="profitRetention">
        <el-select
          v-model="form.profitRetention"
          placeholder="请选择或自定义"
          allow-create
          filterable
          style="width: 100%"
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
      </el-form-item>

      <el-form-item label="类目" prop="category">
        <el-input v-model="form.category" placeholder="请输入类目" />
      </el-form-item>

      <el-form-item label="票额(万)" prop="ticketAmount">
        <el-input-number
          v-model="form.ticketAmount"
          :min="0"
          :precision="2"
          controls-position="right"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="转账限额(万)" prop="transferLimit">
        <el-input-number
          v-model="form.transferLimit"
          :min="0"
          :precision="2"
          controls-position="right"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="备注" prop="remark">
        <el-input
          v-model="form.remark"
          type="textarea"
          :rows="3"
          placeholder="请输入备注"
          @input="checkRemarkKeywords"
        />
        <div v-if="remarkWarning" style="color: #E6A23C; font-size: 12px; margin-top: 4px;">
          <el-icon><Warning /></el-icon>
          {{ remarkWarning }}
        </div>
      </el-form-item>
    </el-form>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="handleClose">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">
          确定
        </el-button>
      </span>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { InfoFilled, Warning } from '@element-plus/icons-vue'
import { addCompany, updateCompany } from '@/api/company'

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
const submitting = ref(false)
const remarkWarning = ref('')

const form = reactive({
  companyName: '',
  companyType: '报单公司',
  userType: '未知',
  invoiceAmount: 0,
  profitRetention: '',
  category: '',
  ticketAmount: 0,
  transferLimit: 0,
  remark: ''
})

const rules = {
  companyName: [
    { required: true, message: '请输入公司名称', trigger: 'blur' }
  ],
  companyType: [
    { required: true, message: '请选择公司类型', trigger: 'change' }
  ],
  userType: [
    { required: true, message: '请选择新老用户', trigger: 'change' }
  ],
  invoiceAmount: [
    { required: true, message: '请输入开票量', trigger: 'blur' }
  ],
  profitRetention: [
    { required: true, message: '请选择或输入利润留存', trigger: 'change' }
  ],
  ticketAmount: [
    { required: true, message: '请输入票额', trigger: 'blur' }
  ],
  transferLimit: [
    { required: true, message: '请输入转账限额', trigger: 'blur' }
  ]
}

// 检查备注关键词
const checkRemarkKeywords = () => {
  if (!form.remark) {
    remarkWarning.value = ''
    return
  }

  const quotaKeywords = ['暂未升级一般纳税人', '需要提额', '提额中', '提额失败', '待提额']
  const foundKeyword = quotaKeywords.find(keyword => form.remark.includes(keyword))
  
  if (foundKeyword) {
    remarkWarning.value = `检测到关键词"${foundKeyword}"，该公司将自动归类为提额公司`
  } else {
    remarkWarning.value = ''
  }
}

// 监听表单数据变化
watch(() => props.visible, (val) => {
  if (val && props.formData) {
    Object.assign(form, props.formData)
    checkRemarkKeywords()
  } else if (val && !props.formData) {
    resetForm()
  }
})

// 重置表单
const resetForm = () => {
  Object.assign(form, {
    companyName: '',
    companyType: '报单公司',
    userType: '未知',
    invoiceAmount: 0,
    profitRetention: '',
    category: '',
    ticketAmount: 0,
    transferLimit: 0,
    remark: ''
  })
  remarkWarning.value = ''
  formRef.value?.clearValidate()
}

// 关闭弹窗
const handleClose = () => {
  emit('update:visible', false)
  resetForm()
}

// 提交表单
const handleSubmit = async () => {
  try {
    await formRef.value.validate()
    submitting.value = true

    if (props.isEdit) {
      await updateCompany(props.formData.id, form)
      ElMessage.success('编辑成功')
    } else {
      await addCompany(form)
      ElMessage.success('新增成功')
    }

    emit('success')
    handleClose()
  } catch (error) {
    if (error !== false) {
      console.error('提交失败:', error)
    }
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>

