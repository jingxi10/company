<template>
  <div class="auto-match">
    <el-card>
      <template #header>
        <div class="card-header">
          <span class="title">自动排公司</span>
          <div class="header-actions">
            <el-button type="success" :icon="MagicStick" @click="handleAutoMatch" :loading="matching">
              自动匹配
            </el-button>
            <el-button 
              type="primary" 
              :icon="Upload" 
              @click="handleImport" 
              :loading="importing"
              :disabled="chainResults.length === 0"
            >
              一键导入排单
            </el-button>
            <el-button 
              v-if="chainResults.length > 0"
              type="danger" 
              :icon="Delete"
              @click="handleClearData"
            >
              清空数据
            </el-button>
          </div>
        </div>
      </template>

      <!-- 公司选择下拉列表 -->
      <div class="company-selection">
        <h3 class="section-title">
          链条设置
          <el-tag v-if="chainResults.length > 0" type="success" size="small" style="margin-left: 10px;">
            当前第 {{ chainResults.length + 1 }} 条链条
          </el-tag>
        </h3>
        <el-row :gutter="20" class="selection-row">
          <el-col :span="5">
            <el-form-item label="初始公司">
              <el-select 
                v-model="selectedCompanies.initialCompany" 
                placeholder="请选择初始公司"
                style="width: 100%"
                filterable
              >
                <el-option 
                  v-for="company in availableCompanies" 
                  :key="company.id" 
                  :label="company.companyName" 
                  :value="company.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="4">
            <el-form-item label="过渡公司1">
              <el-select 
                v-model="selectedCompanies.transitionCompany1" 
                placeholder="可选"
                style="width: 100%"
                clearable
                filterable
              >
                <el-option 
                  v-for="company in companies" 
                  :key="company.id" 
                  :label="company.companyName" 
                  :value="company.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="4">
            <el-form-item label="过渡公司2">
              <el-select 
                v-model="selectedCompanies.transitionCompany2" 
                placeholder="可选"
                style="width: 100%"
                clearable
                filterable
              >
                <el-option 
                  v-for="company in companies" 
                  :key="company.id" 
                  :label="company.companyName" 
                  :value="company.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="5">
            <el-form-item label="结尾公司">
              <el-select 
                v-model="selectedCompanies.endCompany" 
                placeholder="请选择结尾公司"
                style="width: 100%"
                filterable
              >
                <el-option 
                  v-for="company in companies" 
                  :key="company.id" 
                  :label="company.companyName" 
                  :value="company.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="利润留存阈值">
              <el-select 
                v-model="selectedProfitThreshold" 
                placeholder="选择阈值"
                style="width: 100%"
              >
                <el-option 
                  v-for="option in profitThresholdOptions" 
                  :key="option.value" 
                  :label="option.label" 
                  :value="option.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        
        <!-- 统计信息 -->
        <el-row v-if="chainResults.length > 0" style="margin-top: 10px;">
          <el-col :span="24">
            <el-alert type="info" :closable="false" show-icon>
              <template #default>
                <span>已生成 {{ chainResults.length }} 条链条，已使用 {{ usedCompanyIds.size }} 家公司，剩余 {{ availableCompanies.length }} 家公司可用</span>
              </template>
            </el-alert>
          </el-col>
        </el-row>
      </div>

      <!-- 匹配结果 - 链条展示 -->
      <div class="match-results" v-if="chainResults.length > 0">
        <div class="section-header">
          <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 15px;">
            <h3 class="section-title" style="margin-bottom: 0;">匹配结果</h3>
            <el-button type="primary" @click="exportAllChainsImage" :loading="exportingImage" size="large">
              一键导出所有链条图片
            </el-button>
          </div>
          <el-alert
            type="success"
            :closable="false"
            show-icon
            style="margin-bottom: 15px;"
          >
            <template #default>
              <span>成功生成 {{ chainResults.length }} 条链条，共使用 {{ totalCompaniesUsed }} 家公司（数据已自动保存）</span>
            </template>
          </el-alert>
        </div>

        <!-- 链条标签页 -->
        <el-tabs v-model="activeChainTab" type="card" class="chain-tabs">
          <el-tab-pane 
            v-for="(chain, index) in chainResults" 
            :key="index"
            :name="`chain-${index}`"
          >
            <template #label>
              <span class="tab-label">
                链条 {{ index + 1 }}
                <el-tag size="small" :type="getTerminationTypeTag(chain.terminationReason)" style="margin-left: 8px;">
                  {{ getTerminationLabel(chain.terminationReason) }}
                </el-tag>
              </span>
            </template>

            <!-- 链条统计信息 -->
            <div class="chain-stats">
              <el-descriptions :column="4" border size="small">
                <el-descriptions-item label="节点数">{{ chain.nodes.length }}</el-descriptions-item>
                <el-descriptions-item label="累计利润留存">
                  <span class="highlight-value">{{ chain.cumulativeProfitRetention }}</span>
                </el-descriptions-item>
                <el-descriptions-item label="终止原因">
                  <el-tag :type="getTerminationTypeTag(chain.terminationReason)">
                    {{ getTerminationLabel(chain.terminationReason) }}
                  </el-tag>
                </el-descriptions-item>
                <el-descriptions-item label="日志条数">{{ chain.logs?.length || 0 }}</el-descriptions-item>
              </el-descriptions>
            </div>

            <!-- 思维导图展示 -->
            <div class="mindmap-container">
              <ChainMindMapV2 
                :chainData="{ ...chain, chainIndex: index + 1 }" 
                :transitionCompany1="getCompanyById(selectedCompanies.transitionCompany1)"
                :transitionCompany2="getCompanyById(selectedCompanies.transitionCompany2)"
                :endCompany="getCompanyById(selectedCompanies.endCompany)"
              />
            </div>

            <!-- 链条日志 -->
            <el-collapse style="margin-top: 20px;">
              <el-collapse-item title="查看链条日志" name="logs">
                <el-timeline>
                  <el-timeline-item
                    v-for="(log, logIndex) in chain.logs"
                    :key="logIndex"
                    :timestamp="log"
                    placement="top"
                    size="large"
                  >
                    {{ log }}
                  </el-timeline-item>
                </el-timeline>
              </el-collapse-item>
            </el-collapse>
          </el-tab-pane>
        </el-tabs>
      </div>

      <!-- 空状态 -->
      <el-empty
        v-if="!matching && chainResults.length === 0"
        description="暂无匹配结果，请点击'自动匹配'按钮进行匹配"
        :image-size="100"
        style="margin-top: 40px"
      />
    </el-card>

    <!-- 隐藏的导出容器：用于导出所有链条 -->
    <div 
      v-if="exportingImage" 
      ref="exportContainer" 
      class="export-container export-mode"
      style="position: fixed; left: -9999px; top: 0; background: white; padding: 40px; width: 1600px; overflow: visible; height: auto;"
    >
      <div 
        v-for="(chain, index) in chainResults" 
        :key="'export-' + index" 
        style="margin-bottom: 60px; page-break-inside: avoid; overflow: visible;"
      >
        <div style="margin-bottom: 20px; padding: 20px; background: #f5f7fa; border-radius: 8px;">
          <h2 style="margin: 0 0 15px 0; color: #303133; font-size: 24px;">链条 {{ index + 1 }}</h2>
          <div style="display: grid; grid-template-columns: repeat(4, 1fr); gap: 15px; font-size: 14px;">
            <div>
              <span style="color: #909399;">节点数：</span>
              <strong style="color: #303133;">{{ chain.nodes.length }}</strong>
            </div>
            <div>
              <span style="color: #909399;">累计利润留存：</span>
              <strong style="color: #409eff;">{{ chain.cumulativeProfitRetention }}</strong>
            </div>
            <div>
              <span style="color: #909399;">终止原因：</span>
              <strong :style="{color: getTerminationColor(chain.terminationReason)}">
                {{ getTerminationLabel(chain.terminationReason) }}
              </strong>
            </div>
            <div>
              <span style="color: #909399;">日志条数：</span>
              <strong style="color: #303133;">{{ chain.logs?.length || 0 }}</strong>
            </div>
          </div>
        </div>
        <div style="background: white; border-radius: 4px; padding: 20px; overflow: visible; min-height: 500px;">
          <ChainMindMapV2 
            :chainData="{ ...chain, chainIndex: index + 1 }" 
            :transitionCompany1="getCompanyById(selectedCompanies.transitionCompany1)"
            :transitionCompany2="getCompanyById(selectedCompanies.transitionCompany2)"
            :endCompany="getCompanyById(selectedCompanies.endCompany)"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { MagicStick, Upload, Delete } from '@element-plus/icons-vue'
import { autoMatchCompanies, importToSchedulingPlan, getCompaniesFromOrderPlan } from '@/api/autoMatch'
import ChainMindMapV2 from '@/components/ChainMindMapV2.vue'
import html2canvas from 'html2canvas'

// localStorage的key
const STORAGE_KEY = 'auto_match_results'
const STORAGE_KEY_CHAINS = 'auto_match_chain_results'

const router = useRouter()
const matching = ref(false)
const importing = ref(false)
const exportingImage = ref(false)
const matchResults = ref([])
const chainResults = ref([]) // 新增：链条结果
const activeChainTab = ref('chain-0') // 当前激活的链条标签
const isInitialized = ref(false) // 标记是否已初始化，避免初始化时触发保存
const companies = ref([]) // 公司列表
const selectedCompanies = ref({
  initialCompany: null, // 备注初始公司
  transitionCompany1: null, // 过渡公司1
  transitionCompany2: null, // 过渡公司2
  endCompany: null // 结尾公司
})
const exportContainer = ref(null) // 导出容器引用

// 计算总使用公司数
const totalCompaniesUsed = computed(() => {
  if (chainResults.value.length === 0) return 0
  const allNodeIds = new Set()
  chainResults.value.forEach(chain => {
    chain.nodes.forEach(node => {
      if (node.companyId) {
        allNodeIds.add(node.companyId)
      }
    })
  })
  return allNodeIds.size
})

// 根据ID获取公司信息
const getCompanyById = (id) => {
  if (!id) return null
  const company = companies.value.find(c => c.id === id)
  return company ? { companyName: company.companyName, id: company.id } : null
}

// 计算可用公司列表（排除已使用的）
const availableCompanies = computed(() => {
  return companies.value.filter(c => !usedCompanyIds.value.has(c.id))
})

// 保存数据到localStorage
const saveToLocalStorage = () => {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(matchResults.value))
    localStorage.setItem(STORAGE_KEY_CHAINS, JSON.stringify(chainResults.value))
    console.log('匹配结果已保存到本地存储')
  } catch (error) {
    console.error('保存到本地存储失败:', error)
    ElMessage.warning('保存数据到本地存储失败，数据可能丢失')
  }
}

// 从localStorage恢复数据
const loadFromLocalStorage = () => {
  try {
    const savedChains = localStorage.getItem(STORAGE_KEY_CHAINS)
    
    if (savedChains) {
      const parsedChains = JSON.parse(savedChains)
      if (Array.isArray(parsedChains) && parsedChains.length > 0) {
        chainResults.value = parsedChains
        console.log(`从本地存储恢复了 ${parsedChains.length} 条链条结果`)
        return true
      }
    }
  } catch (error) {
    console.error('从本地存储恢复数据失败:', error)
  }
  return false
}

// 清空localStorage
const clearLocalStorage = () => {
  try {
    localStorage.removeItem(STORAGE_KEY)
    localStorage.removeItem(STORAGE_KEY_CHAINS)
    console.log('已清空本地存储的匹配结果')
  } catch (error) {
    console.error('清空本地存储失败:', error)
  }
}

// 监听chainResults变化，自动保存到localStorage（仅在初始化后）
watch(chainResults, (newValue) => {
  // 只有在初始化完成后才自动保存
  if (!isInitialized.value) {
    return
  }
  
  if (newValue && newValue.length > 0) {
    saveToLocalStorage()
  } else {
    clearLocalStorage()
  }
}, { deep: true })

// 获取公司列表
const fetchCompanies = async () => {
  try {
    const response = await getCompaniesFromOrderPlan()
    if (response && response.data) {
      companies.value = Array.isArray(response.data) ? response.data : []
      console.log(`获取到 ${companies.value.length} 家公司数据`)
    }
  } catch (error) {
    console.error('获取公司列表失败:', error)
    ElMessage.error('获取公司列表失败，可能影响匹配功能')
  }
}

// 组件挂载时恢复数据和获取公司列表
onMounted(async () => {
  // 获取公司列表
  await fetchCompanies()
  
  const hasData = loadFromLocalStorage()
  if (hasData) {
    // 静默恢复，不显示消息，避免打扰用户
    // 用户可以通过查看表格知道数据已恢复
  }
  // 标记初始化完成，之后的数据变化才会触发保存
  isInitialized.value = true
})

// 利润留存阈值选项
const profitThresholdOptions = [
  { label: '0.1 (10%)', value: 0.1 },
  { label: '0.2 (20%)', value: 0.2 },
  { label: '0.3 (30%)', value: 0.3 },
  { label: '0.4 (40%)', value: 0.4 },
  { label: '0.5 (50%)', value: 0.5 }
]
const selectedProfitThreshold = ref(0.2) // 默认0.2

// 已使用的公司ID集合
const usedCompanyIds = ref(new Set())

// 获取终止原因颜色
const getTerminationColor = (reason) => {
  const colorMap = {
    'PROFIT_LIMIT': '#67c23a',
    'NO_MATCH': '#e6a23c',
    'COMPLETED': '#67c23a',
    'NO_COMPANY': '#909399'
  }
  return colorMap[reason] || '#303133'
}

// 导出所有链条图片（合并为一张长图）
const exportAllChainsImage = async () => {
  if (chainResults.value.length === 0) {
    ElMessage.warning('暂无链条数据')
    return
  }

  exportingImage.value = true
  
  try {
    ElMessage.info('正在生成所有链条图片，请稍候...')
    
    // 等待DOM更新，确保隐藏容器渲染完成
    // 增加等待时间，让组件完全展开并渲染连接线
    await new Promise(resolve => setTimeout(resolve, 3000))
    
    const container = exportContainer.value
    if (!container) {
      ElMessage.error('未找到导出容器')
      exportingImage.value = false
      return
    }

    // 强制重新布局
    container.style.display = 'none'
    await new Promise(resolve => setTimeout(resolve, 100))
    container.style.display = 'block'
    await new Promise(resolve => setTimeout(resolve, 500))

    // 打印容器尺寸信息，用于调试
    console.log('导出容器尺寸:', {
      scrollWidth: container.scrollWidth,
      scrollHeight: container.scrollHeight,
      offsetWidth: container.offsetWidth,
      offsetHeight: container.offsetHeight,
      clientHeight: container.clientHeight
    })

    // 检查是否有内容
    if (container.scrollHeight === 0) {
      console.error('容器高度为0，可能渲染失败')
      ElMessage.error('内容渲染失败，请重试')
      exportingImage.value = false
      return
    }

    // 使用 html2canvas 将DOM转换为canvas
    const canvas = await html2canvas(container, {
      backgroundColor: '#ffffff',
      scale: 2, // 提高清晰度
      useCORS: true, // 允许跨域图片
      logging: true, // 开启日志，便于调试
      width: container.scrollWidth,
      height: container.scrollHeight,
      windowWidth: container.scrollWidth,
      windowHeight: container.scrollHeight,
      scrollX: 0,
      scrollY: 0,
      x: 0,
      y: 0,
      allowTaint: true // 允许跨域图片
    })

    console.log('Canvas 尺寸:', {
      width: canvas.width,
      height: canvas.height
    })

    // 将canvas转换为图片并下载
    canvas.toBlob((blob) => {
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      const timestamp = new Date().toISOString().slice(0, 19).replace(/:/g, '-')
      link.download = `所有链条_${timestamp}.png`
      link.href = url
      link.click()
      
      // 释放URL对象
      URL.revokeObjectURL(url)
      
      ElMessage.success(`成功导出 ${chainResults.value.length} 条链条图片！`)
    }, 'image/png')
  } catch (error) {
    console.error('导出图片失败:', error)
    ElMessage.error('导出图片失败: ' + error.message)
  } finally {
    exportingImage.value = false
  }
}

// 自动匹配 - 生成单条链条
const handleAutoMatch = async () => {
  // 验证必填项
  if (!selectedCompanies.value.initialCompany) {
    ElMessage.warning('请选择初始公司')
    return
  }
  if (!selectedCompanies.value.endCompany) {
    ElMessage.warning('请选择结尾公司')
    return
  }

  // 如果是第一条链条，询问是否重新开始
  if (chainResults.value.length > 0 && usedCompanyIds.value.size === 0) {
    try {
      await ElMessageBox.confirm(
        `当前页面已有 ${chainResults.value.length} 条链条结果，是否重新排版数据？`,
        '确认重新排版',
        {
          confirmButtonText: '是，重新排版',
          cancelButtonText: '否，继续添加',
          type: 'warning',
          distinguishCancelAndClose: true
        }
      )
      // 用户选择重新排版，清空数据
      chainResults.value = []
      usedCompanyIds.value = new Set()
    } catch (error) {
      if (error === 'cancel') {
        // 用户选择继续添加，不做处理
      } else {
        return
      }
    }
  }
  
  matching.value = true
  try {
    ElMessage.info(`开始生成第 ${chainResults.value.length + 1} 条链条...`)
    
    // 根据ID查找公司名称
    const getCompanyName = (id) => {
      const company = companies.value.find(c => c.id === id)
      return company ? company.companyName : null
    }
    
    // 将选中的公司信息作为参数传递给后端
    const params = {
      initialCompany: getCompanyName(selectedCompanies.value.initialCompany),
      transitionCompany1: getCompanyName(selectedCompanies.value.transitionCompany1),
      transitionCompany2: getCompanyName(selectedCompanies.value.transitionCompany2),
      endCompany: getCompanyName(selectedCompanies.value.endCompany),
      profitThreshold: selectedProfitThreshold.value,
      excludedCompanyIds: Array.from(usedCompanyIds.value) // 传递已使用的公司ID
    }
    
    console.log('发送匹配请求:', params)
    
    const response = await autoMatchCompanies(params)
    console.log('匹配响应:', response)
    
    if (response && response.success && response.data) {
      // 新接口返回的数据结构
      if (response.data.chains && response.data.chains.length > 0) {
        const newChain = response.data.chains[0] // 只取第一条链条
        chainResults.value.push(newChain)
        
        // 记录已使用的公司ID
        newChain.nodes.forEach(node => {
          if (node.companyId) {
            usedCompanyIds.value.add(node.companyId)
          }
        })
        
        ElMessage.success(`成功生成第 ${chainResults.value.length} 条链条`)
        activeChainTab.value = `chain-${chainResults.value.length - 1}`
        
        // 检查是否还有可用公司，如果有则提示用户继续
        const availableCompanies = companies.value.filter(c => !usedCompanyIds.value.has(c.id))
        if (availableCompanies.length > 0) {
          setTimeout(() => {
            promptNextChain(availableCompanies)
          }, 500)
        } else {
          ElMessage.info('所有公司已使用完毕，链条生成完成')
        }
      } else {
        ElMessage.warning('未找到可匹配的公司，链条生成结束')
      }
    } else {
      ElMessage.error(response?.message || '匹配失败')
    }
  } catch (error) {
    console.error('自动匹配失败:', error)
    
    // 处理超时错误
    if (error.code === 'ECONNABORTED' || error.message.includes('timeout')) {
      ElMessage.error('匹配超时，可能是数据量较大，请稍后重试或联系管理员')
    } else {
      ElMessage.error(error.response?.data?.message || error.message || '自动匹配失败')
    }
  } finally {
    matching.value = false
  }
}

// 提示用户设置下一条链条
const promptNextChain = async (availableCompanies) => {
  try {
    await ElMessageBox.confirm(
      `当前链条已完成，还有 ${availableCompanies.length} 家公司未使用。是否继续生成下一条链条？`,
      '继续生成链条',
      {
        confirmButtonText: '是，继续',
        cancelButtonText: '否，结束',
        type: 'info',
        distinguishCancelAndClose: true
      }
    )
    
    // 用户选择继续，清空当前选择，让用户重新选择
    selectedCompanies.value = {
      initialCompany: null,
      transitionCompany1: null,
      transitionCompany2: null,
      endCompany: null
    }
    
    ElMessage.info('请为下一条链条选择起始公司和结尾公司，然后点击"自动匹配"')
  } catch (error) {
    if (error === 'cancel') {
      ElMessage.success(`链条生成完成，共生成 ${chainResults.value.length} 条链条`)
    }
  }
}

// 获取终止原因标签
const getTerminationLabel = (reason) => {
  const labels = {
    'PROFIT_LIMIT': '利润达到阈值',
    'NO_MATCH': '无可匹配公司',
    'COMPLETED': '完成',
    'NO_COMPANY': '无公司'
  }
  return labels[reason] || '未知'
}

const getTerminationTypeTag = (reason) => {
  const types = {
    'PROFIT_LIMIT': 'success',
    'NO_MATCH': 'warning',
    'COMPLETED': 'success',
    'NO_COMPANY': 'info'
  }
  return types[reason] || ''
}

// 一键导入排单
const handleImport = async () => {
  if (chainResults.value.length === 0) {
    ElMessage.warning('请先进行自动匹配')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确定要将 ${chainResults.value.length} 条链条结果导入到排单计划表吗？`,
      '确认导入',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    importing.value = true
    const response = await importToSchedulingPlan(chainResults.value)
    
    if (response && response.data !== undefined) {
      const importedCount = response.data
      ElMessage.success(`成功导入 ${importedCount} 条记录到排单计划表`)
      
      // 询问用户是否跳转到排单计划表查看导入的数据
      try {
        await ElMessageBox.confirm(
          `已成功导入 ${importedCount} 条记录到排单计划表，是否跳转到排单计划表查看？`,
          '导入成功',
          {
            confirmButtonText: '前往查看',
            cancelButtonText: '稍后查看',
            type: 'success',
            distinguishCancelAndClose: true
          }
        )
        router.push('/scheduling-plan/server01')
      } catch (dialogError) {
        // 用户点击"稍后查看"或关闭对话框，不跳转
      }
    } else {
      ElMessage.success('导入成功')
    }
  } catch (error) {
    if (error === 'cancel') {
      return
    }
    console.error('导入失败:', error)
    ElMessage.error(error.response?.data?.message || error.message || '导入失败')
  } finally {
    importing.value = false
  }
}

// 清空数据
const handleClearData = async () => {
  if (chainResults.value.length === 0) {
    return
  }
  
  try {
    await ElMessageBox.confirm(
      `确定要清空当前 ${chainResults.value.length} 条链条结果吗？`,
      '确认清空',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    chainResults.value = []
    matchResults.value = []
    clearLocalStorage()
    ElMessage.success('数据已清空')
  } catch (error) {
    if (error === 'cancel') {
      return
    }
  }
}
</script>

<style scoped>
.auto-match {
  height: 100%;
}

.company-selection {
  margin-bottom: 20px;
  padding: 15px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.selection-row {
  margin-top: 10px;
}

.el-form-item {
  margin-bottom: 15px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title {
  font-size: 18px;
  font-weight: 600;
  color: #333;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.match-results {
  margin-top: 20px;
}

.section-header {
  margin-bottom: 15px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  margin-bottom: 15px;
}

.company-name {
  font-weight: 500;
  color: #333;
  margin-bottom: 5px;
}

.invoice-info {
  font-size: 12px;
  color: #909399;
}

.invoice-amount {
  font-weight: 500;
  color: #409eff;
}

/* 完整链条样式 */
.chain-display {
  display: flex;
  align-items: center;
  margin-bottom: 5px;
  flex-wrap: wrap;
}

.chain-item {
  padding: 4px 8px;
  background-color: #f0f9ff;
  border-radius: 4px;
  border: 1px solid #d1ecf1;
  color: #0c5460;
  font-size: 14px;
  white-space: nowrap;
}

.chain-arrow {
  margin: 0 8px;
  color: #409eff;
  font-weight: bold;
}

.chain-info {
  display: flex;
  gap: 15px;
  flex-wrap: wrap;
}

/* 链条标签页样式 */
.chain-tabs {
  margin-top: 20px;
}

.tab-label {
  display: flex;
  align-items: center;
}

.chain-stats {
  margin-bottom: 20px;
}

.highlight-value {
  color: #67c23a;
  font-weight: 600;
  font-size: 16px;
}

.mindmap-container {
  min-height: 400px;
  background: #f5f7fa;
  border-radius: 4px;
  padding: 20px;
  margin-top: 20px;
}

/* 导出容器样式 */
.export-container {
  min-width: 1600px;
  max-width: 1600px;
}

/* 导出模式：移除所有高度和滚动限制，让内容完全展开 */
.export-mode :deep(.tree-scroll) {
  overflow: visible !important;
  max-height: none !important;
  min-height: auto !important;
  height: auto !important;
}

.export-mode :deep(.tree-container) {
  overflow: visible !important;
  max-height: none !important;
}

.export-mode :deep(.tree-content) {
  overflow: visible !important;
  max-height: none !important;
  height: auto !important;
}

.export-mode :deep(.chain-mindmap-v2) {
  overflow: visible !important;
  max-height: none !important;
  min-height: auto !important;
}

/* 确保SVG连接线层也能正确显示 */
.export-mode :deep(.connections-layer) {
  overflow: visible !important;
  max-height: none !important;
}

/* 确保levels-container也不受限制 */
.export-mode :deep(.levels-container) {
  overflow: visible !important;
  max-height: none !important;
}

/* 确保level-column也不受限制 */
.export-mode :deep(.level-column) {
  overflow: visible !important;
  max-height: none !important;
}

/* 移除mindmap-container的高度限制 */
.export-mode :deep(.mindmap-container) {
  overflow: visible !important;
  max-height: none !important;
  min-height: auto !important;
}
</style>

