import request from '@/utils/request'

/**
 * 获取服务器列表
 */
export function getServers() {
  return request({
    url: '/scheduling/servers',
    method: 'get'
  })
}

/**
 * 获取链条列表
 */
export function getChains(serverCode) {
  return request({
    url: `/scheduling/servers/${serverCode}/chains`,
    method: 'get'
  })
}

/**
 * 获取链条业务记录
 */
export function getChainRecords(serverCode, chainCode, params) {
  return request({
    url: `/scheduling/servers/${serverCode}/chains/${chainCode}/records`,
    method: 'get',
    params
  })
}

/**
 * 搜索公司业务
 */
export function searchCompany(serverCode, chainCode, keyword) {
  return request({
    url: `/scheduling/servers/${serverCode}/chains/${chainCode}/companies/search`,
    method: 'get',
    params: { keyword }
  })
}

/**
 * 获取链条类目列表
 */
export function getCategories(serverCode, chainCode) {
  return request({
    url: `/scheduling/servers/${serverCode}/chains/${chainCode}/categories`,
    method: 'get'
  })
}

/**
 * 获取上游的所有业务记录
 */
export function getMainCompanyAllRecords(mainCompany) {
  console.log('API调用 - getMainCompanyAllRecords:', {
    mainCompany: mainCompany,
    url: '/scheduling/companies/main-company/records',
    params: { mainCompany }
  })
  
  return request({
    url: '/scheduling/companies/main-company/records',
    method: 'get',
    params: {
      mainCompany: mainCompany
    }
  })
}

/**
 * 获取下游的所有业务记录
 */
export function getPartnerCompanyAllRecords(partnerCompany) {
  console.log('API调用 - getPartnerCompanyAllRecords:', {
    partnerCompany: partnerCompany,
    url: '/scheduling/companies/partner-company/records',
    params: { partnerCompany }
  })
  
  return request({
    url: '/scheduling/companies/partner-company/records',
    method: 'get',
    params: {
      partnerCompany: partnerCompany
    }
  })
}

/**
 * 获取公司的所有业务记录（包括作为上游和下游）
 */
export function getCompanyAllRecords(companyName) {
  console.log('API调用 - getCompanyAllRecords:', {
    companyName: companyName,
    url: '/scheduling/companies/all-records',
    params: { companyName }
  })
  
  return request({
    url: '/scheduling/companies/all-records',
    method: 'get',
    params: {
      companyName: companyName
    }
  })
}

/**
 * 创建链条业务记录
 */
export function createChainRecord(serverCode, chainCode, data) {
  return request({
    url: `/scheduling/servers/${serverCode}/chains/${chainCode}/records`,
    method: 'post',
    data
  })
}

/**
 * 更新链条业务记录
 */
export function updateChainRecord(serverCode, chainCode, recordId, data) {
  return request({
    url: `/scheduling/servers/${serverCode}/chains/${chainCode}/records/${recordId}`,
    method: 'put',
    data
  })
}

/**
 * 删除链条业务记录
 */
export function deleteChainRecord(serverCode, chainCode, recordId) {
  return request({
    url: `/scheduling/servers/${serverCode}/chains/${chainCode}/records/${recordId}`,
    method: 'delete'
  })
}

/**
 * 批量更新产品型号（根据品名）
 */
export function updateProductModel(productName, productModel) {
  return request({
    url: '/scheduling/update-product-model',
    method: 'post',
    params: { productName, productModel }
  })
}
