import request from '@/utils/request'

/**
 * 获取公司列表（分页）
 */
export function getCompanies(params) {
  return request({
    url: '/companies',
    method: 'get',
    params
  })
}

/**
 * 根据公司名称列表批量获取公司信息
 */
export function getCompaniesByNames(companyNames) {
  return request({
    url: '/companies/batch-by-names',
    method: 'post',
    data: companyNames
  })
}

/**
 * 根据公司ID获取公司详情
 */
export function getCompanyDetail(companyId) {
  return request({
    url: `/companies/${companyId}`,
    method: 'get'
  })
}

/**
 * 根据公司名称获取公司信息
 */
export function getCompanyByName(companyName) {
  return request({
    url: '/companies/by-name',
    method: 'get',
    params: { companyName }
  })
}

/**
 * 新增公司
 */
export function addCompany(data) {
  return request({
    url: '/companies',
    method: 'post',
    data
  })
}

/**
 * 更新公司信息
 */
export function updateCompany(id, data) {
  return request({
    url: `/companies/${id}`,
    method: 'put',
    data
  })
}

/**
 * 根据公司名称更新公司信息
 */
export function updateCompanyByName(companyName, data) {
  return request({
    url: '/companies/by-name',
    method: 'put',
    params: { companyName },
    data
  })
}

/**
 * 获取报单公司列表
 */
export function getOrderCompanies(params) {
  return request({
    url: '/order/companies',
    method: 'get',
    params
  })
}

/**
 * 更新报单公司信息
 */
export function updateOrderCompany(id, data) {
  return request({
    url: `/order/companies/${id}`,
    method: 'put',
    data
  })
}

/**
 * 获取提额公司列表
 */
export function getQuotaCompanies(params) {
  return request({
    url: '/quota/companies',
    method: 'get',
    params
  })
}

/**
 * 更新提额公司信息
 */
export function updateQuotaCompany(id, data) {
  return request({
    url: `/quota/companies/${id}`,
    method: 'put',
    data
  })
}

/**
 * 删除公司
 */
export function deleteCompany(id) {
  return request({
    url: `/companies/${id}`,
    method: 'delete'
  })
}

/**
 * 批量删除公司
 */
export function batchDeleteCompanies(ids) {
  return request({
    url: '/companies/batch',
    method: 'delete',
    data: ids
  })
}
