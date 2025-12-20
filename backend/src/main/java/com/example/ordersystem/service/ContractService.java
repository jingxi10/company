package com.example.ordersystem.service;

import com.example.ordersystem.dto.ContractDTO;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;

/**
 * 合同服务接口
 */
public interface ContractService {
    
    /**
     * 生成合同
     * @param templateFile 合同模板文件（支持 .doc, .docx, .xlsx）
     * @param contractData 合同数据
     * @return 生成的合同文件字节数组
     */
    byte[] generateContract(MultipartFile templateFile, ContractDTO contractData);
    
    /**
     * 生成并保存合同到指定文件夹
     * @param templateFile 合同模板文件
     * @param contractData 合同数据
     * @return 保存的文件路径
     */
    String generateAndSaveContract(MultipartFile templateFile, ContractDTO contractData);
    
    /**
     * 解析模板文件中的占位符
     * @param templateFile 合同模板文件
     * @return 占位符列表（去重后的）
     */
     List <String> parseTemplatePlaceholders(MultipartFile templateFile);
}


