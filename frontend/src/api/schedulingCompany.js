import request from '@/utils/request'

/**
 * 分页查询排单公司列表
 */
export function getSchedulingCompanies(params) {
  return request({
    url: '/scheduling-company',
    method: 'get',
    params
  })
}

/**
 * 查询排单公司详情
 */
export function getSchedulingCompanyDetail(id) {
  return request({
    url: `/scheduling-company/${id}`,
    method: 'get'
  })
}

/**
 * 新增排单公司
 */
export function addSchedulingCompany(data) {
  return request({
    url: '/scheduling-company',
    method: 'post',
    data
  })
}

/**
 * 更新排单公司
 */
export function updateSchedulingCompany(id, data) {
  return request({
    url: `/scheduling-company/${id}`,
    method: 'put',
    data
  })
}

/**
 * 删除排单公司
 */
export function deleteSchedulingCompany(id) {
  return request({
    url: `/scheduling-company/${id}`,
    method: 'delete'
  })
}

/**
 * 批量删除排单公司
 */
export function batchDeleteSchedulingCompanies(ids) {
  return request({
    url: '/scheduling-company/batch',
    method: 'delete',
    data: ids
  })
}
