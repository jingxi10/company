import request from '@/utils/request'

/**
 * 获取所有产品名称
 */
export function getProductNames() {
  return request({
    url: '/contract/product-names',
    method: 'get'
  })
}

/**
 * 批量生成合同（增加超时时间到60秒）
 */
export function generateContracts(serverCode, chainCode) {
  return request({
    url: '/contract/generate',
    method: 'post',
    params: { serverCode, chainCode },
    timeout: 60000  // 60秒超时
  })
}

/**
 * 下载合同ZIP包（增加超时时间到120秒）
 */
export function downloadContracts(serverCode, chainCode) {
  return request({
    url: '/contract/download',
    method: 'get',
    params: { serverCode, chainCode },
    responseType: 'blob',
    timeout: 120000  // 120秒超时
  })
}
