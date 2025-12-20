import request from '@/utils/request'

/**
 * 自动匹配公司合作关系 - 最新版（链条匹配）
 */
export function autoMatchCompanies(params) {
  return request({
    url: '/chain-match/auto-match',
    method: 'post',
    data: params,
    timeout: 120000 // 自动匹配可能需要更长时间，设置为120秒
  })
}

/**
 * 自动匹配公司合作关系 - 旧版（兼容）
 */
export function autoMatchCompaniesOld(params) {
  return request({
    url: '/auto-match/match',
    method: 'post',
    data: params,
    timeout: 120000
  })
}

/**
 * 从报单公司表中获取公司列表
 */
export function getCompaniesFromOrderPlan() {
  return request({
    url: '/chain-match/companies',
    method: 'get'
  })
}

/**
 * 一键导入排单计划表 - 链条数据格式
 */
export function importToSchedulingPlan(chains) {
  return request({
    url: '/chain-match/import',
    method: 'post',
    data: chains
  })
}

