<template>
  <el-dialog
    :model-value="visible"
    title="公司详细信息"
    width="600px"
    @close="handleClose"
  >
    <el-descriptions :column="2" border v-loading="loading">
      <el-descriptions-item label="公司名称">
        {{ companyData.companyName }}
      </el-descriptions-item>
      <el-descriptions-item label="新老用户">
        <el-tag :type="getUserTypeTag(companyData.userType)">
          {{ companyData.userType }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="开票量">
        {{ companyData.invoiceAmount }}
      </el-descriptions-item>
      <el-descriptions-item label="利润留存">
        {{ companyData.profitRetention }}
      </el-descriptions-item>
      <el-descriptions-item label="类目">
        {{ companyData.category || '-' }}
      </el-descriptions-item>
      <el-descriptions-item label="票额">
        {{ companyData.ticketAmount }} 万
      </el-descriptions-item>
      <el-descriptions-item label="转账限额">
        {{ companyData.transferLimit }} 万
      </el-descriptions-item>
      <el-descriptions-item label="创建时间">
        {{ formatTime(companyData.createTime) }}
      </el-descriptions-item>
      <el-descriptions-item label="更新时间">
        {{ formatTime(companyData.updateTime) }}
      </el-descriptions-item>
      <el-descriptions-item label="备注" :span="2">
        {{ companyData.remark || '-' }}
      </el-descriptions-item>
    </el-descriptions>

    <template #footer>
      <span class="dialog-footer">
        <el-button type="primary" @click="handleClose">关闭</el-button>
      </span>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch } from 'vue'
import { getCompanyDetail } from '@/api/company'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  companyId: {
    type: Number,
    default: null
  }
})

const emit = defineEmits(['update:visible'])

const loading = ref(false)
const companyData = reactive({
  companyName: '',
  userType: '',
  invoiceAmount: 0,
  profitRetention: '',
  category: '',
  ticketAmount: 0,
  transferLimit: 0,
  remark: '',
  createTime: '',
  updateTime: ''
})

// 获取用户类型标签
const getUserTypeTag = (type) => {
  const tagMap = {
    '新用户': 'success',
    '老用户': 'warning',
    '未知': 'info'
  }
  return tagMap[type] || 'info'
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return '-'
  return new Date(time).toLocaleString('zh-CN')
}

// 监听公司ID变化，获取详情
watch(() => props.companyId, async (val) => {
  if (val && props.visible) {
    await fetchCompanyDetail()
  }
})

// 获取公司详情
const fetchCompanyDetail = async () => {
  loading.value = true
  try {
    const response = await getCompanyDetail(props.companyId)
    Object.assign(companyData, response.data || response)
  } catch (error) {
    console.error('获取公司详情失败:', error)
  } finally {
    loading.value = false
  }
}

// 关闭弹窗
const handleClose = () => {
  emit('update:visible', false)
}
</script>

<style scoped>
.dialog-footer {
  display: flex;
  justify-content: flex-end;
}
</style>

