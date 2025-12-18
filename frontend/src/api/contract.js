import request from '@/utils/request'

/**
 * 批量生成合同
 */
export function generateContracts(serverCode, chainCode) {
  return request({
    url: '/contract/generate',
    method: 'post',
    params: { serverCode, chainCode }
  })
}

/**
 * 下载合同ZIP包
 */
export function downloadContracts(serverCode, chainCode) {
  return request({
    url: '/contract/download',
    method: 'get',
    params: { serverCode, chainCode },
    responseType: 'blob'
  })
}
