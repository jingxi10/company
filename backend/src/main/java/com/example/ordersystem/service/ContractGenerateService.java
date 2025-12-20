package com.example.ordersystem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.ordersystem.common.ServerContractTemplateFiller;
import com.example.ordersystem.dao.CompanyInvoiceDataDao;
import com.example.ordersystem.entity.CompanyInvoiceData;
import com.example.ordersystem.entity.SchedulingCompany;
import com.example.ordersystem.mapper.SchedulingCompanyMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 合同生成服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContractGenerateService {

    private final SchedulingCompanyMapper schedulingCompanyMapper;
    private final CompanyInvoiceDataDao companyInvoiceDataDao;

    @Value("${contract.template.path:classpath:template/服务器合同模板.xlsx}")
    private String templatePath;

    @Value("${contract.output.path:temp/contracts/}")
    private String outputPath;

    /**
     * 批量生成合同
     * @param serverCode 服务器代码
     * @param chainCode 链条代码
     * @return 生成的合同文件路径列表
     */
    public List<String> generateContracts(String serverCode, String chainCode) throws IOException {
        // 查询该链条下的所有记录
        String serverName = convertServerCodeToName(serverCode);
        String chainName = convertChainCodeToName(chainCode);

        LambdaQueryWrapper<SchedulingCompany> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SchedulingCompany::getServerName, serverName)
               .eq(SchedulingCompany::getChainName, chainName)
               .orderByAsc(SchedulingCompany::getId);

        List<SchedulingCompany> records = schedulingCompanyMapper.selectList(wrapper);

        if (records.isEmpty()) {
            throw new RuntimeException("没有找到排单记录");
        }

        log.info("开始生成合同，共 {} 条记录", records.size());

        // 确保输出目录存在
        Path outputDir = Paths.get(outputPath, serverCode, chainCode);
        Files.createDirectories(outputDir);

        List<String> generatedFiles = new ArrayList<>();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy年MM月dd日");
        String currentDate = dateFormat.format(new Date());

        // 为每条记录生成合同
        for (SchedulingCompany record : records) {
            try {
                String fileName = generateContractForRecord(record, outputDir, currentDate);
                generatedFiles.add(fileName);
                log.info("生成合同: {}", fileName);
            } catch (Exception e) {
                log.error("生成合同失败: {} -> {}", record.getMainCompany(), record.getPartnerCompany(), e);
            }
        }

        return generatedFiles;
    }

    /**
     * 批量生成合同并打包为ZIP
     */
    public byte[] generateContractsAsZip(String serverCode, String chainCode) throws IOException {
        List<String> files = generateContracts(serverCode, chainCode);

        if (files.isEmpty()) {
            throw new RuntimeException("没有生成任何合同");
        }

        // 打包为ZIP
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            Path outputDir = Paths.get(outputPath, serverCode, chainCode);

            for (String fileName : files) {
                Path filePath = outputDir.resolve(fileName);
                if (Files.exists(filePath)) {
                    ZipEntry entry = new ZipEntry(fileName);
                    zos.putNextEntry(entry);
                    Files.copy(filePath, zos);
                    zos.closeEntry();
                }
            }
        }

        return baos.toByteArray();
    }

    /**
     * 为单条记录生成合同
     */
    private String generateContractForRecord(SchedulingCompany record, Path outputDir, String currentDate) throws IOException {
        ServerContractTemplateFiller filler = new ServerContractTemplateFiller();

        // 设置合同数据
        filler.setPARTYANAME(record.getMainCompany());
        filler.setPARTYBNAME(record.getPartnerCompany());
        filler.setPRODUCTQUANTITY(record.getQuantity() != null ? record.getQuantity() : 0);
        filler.setPRODUCTUNITPRICE(record.getUnitPrice() != null ? record.getUnitPrice().doubleValue() : 0);
        filler.setPRODUCT_TOTAL_PRICE(record.getTotalPrice() != null ? record.getTotalPrice().doubleValue() : 0);
        filler.setDATE(currentDate);

        // 品名优先，其次回退类目
        if (record.getProductName() != null && !record.getProductName().isEmpty()) {
            filler.setPRODUCTNAME(record.getProductName());
        } else if (record.getCategory() != null && !record.getCategory().isEmpty()) {
            filler.setPRODUCTNAME(record.getCategory());
        }

        // 产品型号（可为空则写空字符串）
        if (record.getProductModel() != null) {
            filler.setPRODUCTMODEL(record.getProductModel());
        } else {
            filler.setPRODUCTMODEL("");
        }

        // 生成合同编号
        String contractNumber = generateContractNumber(record);
        filler.setCONTRACT_NUMBER(contractNumber);

        // 获取模板文件
        String templateFilePath = getTemplateFilePath();

        // 生成文件名
        String fileName = String.format("合同_%s_%s_%s.xlsx",
                sanitizeFileName(record.getMainCompany()),
                sanitizeFileName(record.getPartnerCompany()),
                System.currentTimeMillis());

        String outputFilePath = outputDir.resolve(fileName).toString();

        // 设置路径并生成
        filler.setTEMPLATE_FILE_PATH(templateFilePath);
        filler.setFINISHED_FILE_PATH(outputFilePath);
        filler.fillTemplateToFinished();

        return fileName;
    }

    /**
     * 获取模板文件路径
     */
    private String getTemplateFilePath() throws IOException {
        // 尝试从classpath加载
        try {
            ClassPathResource resource = new ClassPathResource("template/服务器合同模板.xlsx");
            if (resource.exists()) {
                // 复制到临时文件
                Path tempFile = Files.createTempFile("contract_template_", ".xlsx");
                try (InputStream is = resource.getInputStream();
                     OutputStream os = Files.newOutputStream(tempFile)) {
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = is.read(buffer)) != -1) {
                        os.write(buffer, 0, bytesRead);
                    }
                }
                return tempFile.toString();
            }
        } catch (Exception e) {
            log.warn("从classpath加载模板失败: {}", e.getMessage());
        }

        // 使用默认路径
        return templatePath;
    }

    /**
     * 生成合同编号
     */
    private String generateContractNumber(SchedulingCompany record) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMdd");
        String dateStr = dateFormat.format(new Date());
        return String.format("HT-%s-%d", dateStr, record.getId());
    }

    /**
     * 清理文件名中的非法字符
     */
    private String sanitizeFileName(String name) {
        if (name == null) return "unknown";
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    /**
     * 转换服务器代码为名称
     */
    private String convertServerCodeToName(String serverCode) {
        if (serverCode == null) return "服务器01";
        switch (serverCode.toLowerCase()) {
            case "server01": return "服务器01";
            case "server02": return "服务器02";
            default: return serverCode;
        }
    }

    /**
     * 转换链条代码为名称
     */
    private String convertChainCodeToName(String chainCode) {
        if (chainCode == null) return "链条A";
        switch (chainCode.toLowerCase()) {
            case "chain_a": return "链条A";
            case "chain_b": return "链条B";
            case "chain_c": return "链条C";
            default: return chainCode;
        }
    }

    /**
     * 获取所有不同的产品名称
     * @return 产品名称列表（去重）
     */
    public List<String> getDistinctProductNames() {
        log.info("开始获取所有不同的产品名称");
        
        try {
            // 从排单计划表获取产品名称（按排单结果为准）
            List<SchedulingCompany> allScheduling = schedulingCompanyMapper.selectList(new LambdaQueryWrapper<>());

            Set<String> productNameSet = new HashSet<>();
            for (SchedulingCompany sc : allScheduling) {
                String productName = sc.getProductName();
                if (productName != null && !productName.trim().isEmpty()) {
                    productNameSet.add(productName.trim());
                }
            }

            List<String> productNames = new ArrayList<>(productNameSet);
            productNames.sort(String::compareTo);

            log.info("成功获取 {} 个不同的产品名称（来源：scheduling_company）", productNames.size());
            return productNames;

        } catch (Exception e) {
            log.error("获取产品名称失败", e);
            return new ArrayList<>();
        }
    }

    /**
     * 生成单个合同
     * @param recordId 记录ID
     * @return 包含文件路径和文件名的Map
     */
    public Map<String, Object> generateSingleContract(Long recordId) throws IOException {
        log.info("开始为记录ID {} 生成单个合同", recordId);
        
        // 查询记录
        SchedulingCompany record = schedulingCompanyMapper.selectById(recordId);
        if (record == null) {
            throw new RuntimeException("记录不存在，ID: " + recordId);
        }
        
        // 创建输出目录
        Path outputDir = Paths.get(outputPath, "single");
        if (!Files.exists(outputDir)) {
            Files.createDirectories(outputDir);
        }
        
        // 获取当前日期
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy年MM月dd日");
        String currentDate = dateFormat.format(new Date());
        
        // 生成合同
        String fileName = generateContractForRecord(record, outputDir, currentDate);
        String filePath = outputDir.resolve(fileName).toString();
        
        log.info("单个合同生成完成: {}", fileName);
        
        Map<String, Object> result = new HashMap<>();
        result.put("fileName", fileName);
        result.put("filePath", filePath);
        return result;
    }
}
