package com.example.ordersystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ordersystem.vo.CompanyBusinessSummaryVO;
import com.example.ordersystem.vo.SchedulingRecordVO;

import java.util.List;

/**
 * 排单计划表服务接口
 */
public interface SchedulingService {

    /**
     * 获取服务器列表
     * 
     * @return 服务器列表
     */
    List<ServerInfo> getServers();

    /**
     * 获取指定服务器下的链条列表
     * 
     * @param serverCode 服务器代码（server01/server02）
     * @return 链条列表
     */
    List<ChainInfo> getChains(String serverCode);

    /**
     * 获取链条业务记录（分页）
     * 
     * @param serverCode 服务器代码
     * @param chainCode 链条代码（chain_a/chain_b等）
     * @param page 页码
     * @param pageSize 每页大小
     * @param mainCompany 上游名称（可选，模糊查询）
     * @param partnerCompany 下游名称（可选，模糊查询）
     * @param category 类目（可选，精确匹配）
     * @param productName 品名（可选，精确匹配）
     * @return 分页的业务记录
     */
    Page<SchedulingRecordVO> getChainRecords(
            String serverCode,
            String chainCode,
            Long page,
            Long pageSize,
            String mainCompany,
            String partnerCompany,
            String category,
            String productName
    );

    /**
     * 搜索公司业务（在当前服务器和链条中）
     * 
     * @param serverCode 服务器代码
     * @param chainCode 链条代码
     * @param keyword 公司名称关键词
     * @return 公司业务汇总信息
     */
    CompanyBusinessSummaryVO searchCompany(String serverCode, String chainCode, String keyword);

    /**
     * 获取链条的所有类目
     * 
     * @param serverCode 服务器代码
     * @param chainCode 链条代码
     * @return 类目列表
     */
    List<String> getCategories(String serverCode, String chainCode);

    /**
     * 根据品名批量更新产品型号
     * 
     * @param productName 品名
     * @param productModel 产品型号
     * @return 更新的记录数
     */
    int updateProductModelByProductName(String productName, String productModel);

    /**
     * 获取上游的所有业务记录（跨服务器和链条）
     * 
     * @param mainCompany 上游名称
     * @return 该上游的所有业务记录
     */
    List<SchedulingRecordVO> getMainCompanyAllRecords(String mainCompany);

    /**
     * 获取下游的所有业务记录（跨服务器和链条）
     * 查询该下游作为下游方的所有业务记录
     * 
     * @param partnerCompany 下游名称
     * @return 该下游的所有业务记录
     */
    List<SchedulingRecordVO> getPartnerCompanyAllRecords(String partnerCompany);

    /**
     * 获取公司的所有业务记录（跨服务器和链条）
     * 查询该公司作为上游或下游的所有业务记录
     * 
     * @param companyName 公司名称
     * @return 该公司的所有业务记录（包括作为上游和下游的记录）
     */
    List<SchedulingRecordVO> getCompanyAllRecords(String companyName);

    /**
     * 创建链条业务记录
     * 
     * @param serverCode 服务器代码
     * @param chainCode 链条代码
     * @param record 业务记录数据
     * @return 创建的业务记录VO
     */
    SchedulingRecordVO createChainRecord(String serverCode, String chainCode, SchedulingRecordVO record);

    /**
     * 更新链条业务记录
     * 
     * @param serverCode 服务器代码
     * @param chainCode 链条代码
     * @param recordId 记录ID
     * @param record 业务记录数据
     * @return 更新后的业务记录VO
     */
    SchedulingRecordVO updateChainRecord(String serverCode, String chainCode, Long recordId, SchedulingRecordVO record);

    /**
     * 删除链条业务记录
     * 
     * @param serverCode 服务器代码
     * @param chainCode 链条代码
     * @param recordId 记录ID
     */
    void deleteChainRecord(String serverCode, String chainCode, Long recordId);

    /**
     * 服务器信息
     */
    class ServerInfo {
        private String code;
        private String name;

        public ServerInfo(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    /**
     * 链条信息
     */
    class ChainInfo {
        private String code;
        private String name;

        public ChainInfo(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
