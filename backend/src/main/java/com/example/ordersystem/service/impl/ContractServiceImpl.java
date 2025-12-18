package com.example.ordersystem.service.impl;

import com.example.ordersystem.dto.ContractDTO;
import com.example.ordersystem.service.ContractService;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.usermodel.Range;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.lang.reflect.Field;

/**
 * 合同服务实现类
 */
@Slf4j
@Service
public class ContractServiceImpl implements ContractService {
    
    private static final String DEFAULT_SAVE_DIR = "contracts";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy年MM月dd日");
    
    @Override
    public byte[] generateContract(MultipartFile templateFile, ContractDTO contractData) {
        try {
            String fileName = templateFile.getOriginalFilename();
            if (fileName == null) {
                throw new IllegalArgumentException("模板文件名不能为空");
            }
            
            String extension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
            byte[] result;
            
            switch (extension) {
                case "doc":
                    result = processDocTemplate(templateFile, contractData);
                    break;
                case "docx":
                    result = processDocxTemplate(templateFile, contractData);
                    break;
                case "xlsx":
                case "xls":
                    result = processExcelTemplate(templateFile, contractData);
                    break;
                default:
                    throw new IllegalArgumentException("不支持的文件格式: " + extension);
            }
            
            return result;
        } catch (Exception e) {
            log.error("生成合同失败", e);
            throw new RuntimeException("生成合同失败: " + e.getMessage(), e);
        }
    }
    
    @Override
    public String generateAndSaveContract(MultipartFile templateFile, ContractDTO contractData) {
        try {
            // 生成合同
            byte[] contractBytes = generateContract(templateFile, contractData);
            
            // 确定保存路径
            String saveDir = contractData.getSavePath();
            if (saveDir == null || saveDir.trim().isEmpty()) {
                saveDir = DEFAULT_SAVE_DIR;
            }
            
            // 创建保存目录
            Path dirPath = Paths.get(saveDir);
            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }
            
            // 生成文件名
            String fileName = generateContractFileName(contractData);
            Path filePath = dirPath.resolve(fileName);
            
            // 保存文件
            Files.write(filePath, contractBytes);
            
            log.info("合同已保存到: {}", filePath.toAbsolutePath());
            return filePath.toAbsolutePath().toString();
        } catch (Exception e) {
            log.error("保存合同失败", e);
            throw new RuntimeException("保存合同失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 处理 .doc 格式模板
     */
    private byte[] processDocTemplate(MultipartFile templateFile, ContractDTO contractData) throws IOException {
        try (InputStream inputStream = templateFile.getInputStream();
             HWPFDocument document = new HWPFDocument(inputStream);
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            
            Range range = document.getRange();
            String text = range.text();
            
            // 替换占位符
            text = replacePlaceholders(text, contractData);
            
            // 重新设置文本
            range.replaceText(range.text(), text);
            
            document.write(outputStream);
            return outputStream.toByteArray();
        }
    }
    
    /**
     * 处理 .docx 格式模板
     */
    private byte[] processDocxTemplate(MultipartFile templateFile, ContractDTO contractData) throws IOException {
        try (InputStream inputStream = templateFile.getInputStream();
             XWPFDocument document = new XWPFDocument(inputStream);
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            
            // 处理段落
            List<XWPFParagraph> paragraphs = document.getParagraphs();
            for (XWPFParagraph paragraph : paragraphs) {
                List<XWPFRun> runs = paragraph.getRuns();
                for (XWPFRun run : runs) {
                    String text = run.getText(0);
                    if (text != null) {
                        text = replacePlaceholders(text, contractData);
                        run.setText(text, 0);
                    }
                }
            }
            
            // 处理表格
            document.getTables().forEach(table -> {
                table.getRows().forEach(row -> {
                    row.getTableCells().forEach(cell -> {
                        cell.getParagraphs().forEach(paragraph -> {
                            paragraph.getRuns().forEach(run -> {
                                String text = run.getText(0);
                                if (text != null) {
                                    text = replacePlaceholders(text, contractData);
                                    run.setText(text, 0);
                                }
                            });
                        });
                    });
                });
            });
            
            document.write(outputStream);
            return outputStream.toByteArray();
        }
    }
    
    /**
     * 处理 Excel 格式模板（.xlsx, .xls）
     */
    private byte[] processExcelTemplate(MultipartFile templateFile, ContractDTO contractData) throws IOException {
        try (InputStream inputStream = templateFile.getInputStream();
             Workbook workbook = WorkbookFactory.create(inputStream);
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            
            // 遍历所有工作表
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                Sheet sheet = workbook.getSheetAt(i);
                
                // 遍历所有行
                for (Row row : sheet) {
                    if (row == null) continue;
                    
                    // 遍历所有单元格
                    for (Cell cell : row) {
                        if (cell == null) continue;
                        
                        // 只处理文本类型的单元格
                        if (cell.getCellType() == CellType.STRING) {
                            String cellValue = cell.getStringCellValue();
                            if (cellValue != null && cellValue.contains("${")) {
                                String newValue = replacePlaceholders(cellValue, contractData);
                                cell.setCellValue(newValue);
                            }
                        } else if (cell.getCellType() == CellType.FORMULA) {
                            // 处理公式中的占位符
                            String formula = cell.getCellFormula();
                            if (formula != null && formula.contains("${")) {
                                String newFormula = replacePlaceholders(formula, contractData);
                                cell.setCellFormula(newFormula);
                            }
                        }
                    }
                }
            }
            
            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }
    
    /**
     * 替换占位符
     * 支持格式：${partyA}, ${partyB}, ${productName}, ${modelConfig}, ${unit}, ${unitPrice}, ${quantity}, ${amount}, ${date}, ${remark}
     */
    private String replacePlaceholders(String text, ContractDTO contractData) {
        if (text == null) {
            return null;
        }
        
        Map<String, String> replacements = prepareReplacements(contractData);
        
        // 使用正则表达式替换占位符
        Pattern pattern = Pattern.compile("\\$\\{([^}]+)\\}");
        Matcher matcher = pattern.matcher(text);
        StringBuffer result = new StringBuffer();
        
        while (matcher.find()) {
            String placeholder = matcher.group(1);
            String replacement = replacements.getOrDefault(placeholder, "");
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        
        return result.toString();
    }
    
    /**
     * 准备替换映射（支持动态字段）
     * 通过反射获取 ContractDTO 中的所有字段值，包括动态字段
     */
    private Map<String, String> prepareReplacements(ContractDTO contractData) {
        Map<String, String> replacements = new HashMap<>();
        
        try {
            // 使用反射获取所有字段
            Field[] fields = ContractDTO.class.getDeclaredFields();
            for (Field field : fields) {
                field.setAccessible(true);
                String fieldName = field.getName();
                
                // 跳过 additionalFields 字段本身
                if (fieldName.equals("additionalFields")) {
                    continue;
                }
                
                Object value = field.get(contractData);
                
                if (value != null) {
                    if (fieldName.equals("unitPrice") || fieldName.equals("amount")) {
                        replacements.put(fieldName, formatNumber((BigDecimal) value));
                    } else if (fieldName.equals("quantity")) {
                        replacements.put(fieldName, String.valueOf(value));
                    } else if (fieldName.equals("date")) {
                        replacements.put(fieldName, formatDate((LocalDate) value));
                    } else if (fieldName.equals("savePath")) {
                        // 跳过 savePath，不用于替换
                        continue;
                    } else {
                        replacements.put(fieldName, value.toString());
                    }
                } else {
                    replacements.put(fieldName, "");
                }
            }
            
            // 添加动态字段
            if (contractData.getAdditionalFields() != null) {
                for (Map.Entry<String, Object> entry : contractData.getAdditionalFields().entrySet()) {
                    String key = entry.getKey();
                    Object value = entry.getValue();
                    if (value != null) {
                        replacements.put(key, value.toString());
                    } else {
                        replacements.put(key, "");
                    }
                }
            }
        } catch (Exception e) {
            log.warn("通过反射获取字段失败，使用默认方式", e);
            // 如果反射失败，使用默认方式
            replacements.put("partyA", contractData.getPartyA() != null ? contractData.getPartyA() : "");
            replacements.put("partyB", contractData.getPartyB() != null ? contractData.getPartyB() : "");
            replacements.put("productName", contractData.getProductName() != null ? contractData.getProductName() : "");
            replacements.put("modelConfig", contractData.getModelConfig() != null ? contractData.getModelConfig() : "");
            replacements.put("unit", contractData.getUnit() != null ? contractData.getUnit() : "");
            replacements.put("unitPrice", formatNumber(contractData.getUnitPrice()));
            replacements.put("quantity", contractData.getQuantity() != null ? String.valueOf(contractData.getQuantity()) : "");
            replacements.put("amount", formatNumber(contractData.getAmount()));
            replacements.put("date", formatDate(contractData.getDate()));
            replacements.put("remark", contractData.getRemark() != null ? contractData.getRemark() : "");
        }
        
        return replacements;
    }
    
    /**
     * 格式化数字
     */
    private String formatNumber(BigDecimal number) {
        if (number == null) {
            return "";
        }
        return number.toPlainString();
    }
    
    /**
     * 格式化日期
     */
    private String formatDate(LocalDate date) {
        if (date == null) {
            return "";
        }
        return date.format(DATE_FORMATTER);
    }
    
    /**
     * 生成合同文件名
     */
    private String generateContractFileName(ContractDTO contractData) {
        String partyA = contractData.getPartyA() != null ? contractData.getPartyA() : "甲方";
        String partyB = contractData.getPartyB() != null ? contractData.getPartyB() : "乙方";
        String date = contractData.getDate() != null ? 
            contractData.getDate().format(DateTimeFormatter.ofPattern("yyyyMMdd")) : 
            LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        
        return String.format("%s_%s_%s.docx", partyA, partyB, date);
    }
    
    @Override
    public List<String> parseTemplatePlaceholders(MultipartFile templateFile) {
        try {
            String fileName = templateFile.getOriginalFilename();
            if (fileName == null) {
                throw new IllegalArgumentException("模板文件名不能为空");
            }
            
            String extension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
            Set<String> placeholders = new HashSet<>();
            
            switch (extension) {
                case "doc":
                    placeholders.addAll(parseDocPlaceholders(templateFile));
                    break;
                case "docx":
                    placeholders.addAll(parseDocxPlaceholders(templateFile));
                    break;
                case "xlsx":
                case "xls":
                    placeholders.addAll(parseExcelPlaceholders(templateFile));
                    break;
                default:
                    throw new IllegalArgumentException("不支持的文件格式: " + extension);
            }
            
            // 返回排序后的占位符列表
            return placeholders.stream().sorted().collect(Collectors.toList());
        } catch (Exception e) {
            log.error("解析模板占位符失败", e);
            throw new RuntimeException("解析模板占位符失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 从文本中提取占位符
     */
    private Set<String> extractPlaceholders(String text) {
        Set<String> placeholders = new HashSet<>();
        if (text == null || text.isEmpty()) {
            return placeholders;
        }
        
        Pattern pattern = Pattern.compile("\\$\\{([^}]+)\\}");
        Matcher matcher = pattern.matcher(text);
        
        while (matcher.find()) {
            placeholders.add(matcher.group(1));
        }
        
        return placeholders;
    }
    
    /**
     * 解析 .doc 格式模板的占位符
     */
    private Set<String> parseDocPlaceholders(MultipartFile templateFile) throws IOException {
        Set<String> placeholders = new HashSet<>();
        try (InputStream inputStream = templateFile.getInputStream();
             HWPFDocument document = new HWPFDocument(inputStream)) {
            
            Range range = document.getRange();
            String text = range.text();
            placeholders.addAll(extractPlaceholders(text));
        }
        return placeholders;
    }
    
    /**
     * 解析 .docx 格式模板的占位符
     */
    private Set<String> parseDocxPlaceholders(MultipartFile templateFile) throws IOException {
        Set<String> placeholders = new HashSet<>();
        try (InputStream inputStream = templateFile.getInputStream();
             XWPFDocument document = new XWPFDocument(inputStream)) {
            
            // 处理段落
            List<XWPFParagraph> paragraphs = document.getParagraphs();
            for (XWPFParagraph paragraph : paragraphs) {
                String text = paragraph.getText();
                placeholders.addAll(extractPlaceholders(text));
            }
            
            // 处理表格
            document.getTables().forEach(table -> {
                table.getRows().forEach(row -> {
                    row.getTableCells().forEach(cell -> {
                        String text = cell.getText();
                        placeholders.addAll(extractPlaceholders(text));
                    });
                });
            });
        }
        return placeholders;
    }
    
    /**
     * 解析 Excel 格式模板的占位符
     */
    private Set<String> parseExcelPlaceholders(MultipartFile templateFile) throws IOException {
        Set<String> placeholders = new HashSet<>();
        try (InputStream inputStream = templateFile.getInputStream();
             Workbook workbook = WorkbookFactory.create(inputStream)) {
            
            // 遍历所有工作表
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                Sheet sheet = workbook.getSheetAt(i);
                
                // 遍历所有行
                for (Row row : sheet) {
                    if (row == null) continue;
                    
                    // 遍历所有单元格
                    for (Cell cell : row) {
                        if (cell == null) continue;
                        
                        String cellValue = null;
                        if (cell.getCellType() == CellType.STRING) {
                            cellValue = cell.getStringCellValue();
                        } else if (cell.getCellType() == CellType.FORMULA) {
                            cellValue = cell.getCellFormula();
                        }
                        
                        if (cellValue != null) {
                            placeholders.addAll(extractPlaceholders(cellValue));
                        }
                    }
                }
            }
        }
        return placeholders;
    }
}


