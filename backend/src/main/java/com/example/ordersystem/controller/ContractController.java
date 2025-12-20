package com.example.ordersystem.controller;

import com.example.ordersystem.service.ContractGenerateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 合同生成控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/contract")
@RequiredArgsConstructor
@Tag(name = "合同管理", description = "合同生成相关接口")
@CrossOrigin(origins = "*")
public class ContractController {

    private final ContractGenerateService contractGenerateService;

    /**
     * 获取所有产品名称（用于合同模板）
     */
    @GetMapping("/product-names")
    @Operation(summary = "获取产品名称列表", description = "从数据库获取所有不同的产品名称")
    public Map<String, Object> getProductNames() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<String> productNames = contractGenerateService.getDistinctProductNames();
            result.put("success", true);
            result.put("data", productNames);
            result.put("message", "获取成功");
        } catch (Exception e) {
            log.error("获取产品名称失败", e);
            result.put("success", false);
            result.put("message", "获取产品名称失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 批量生成合同
     */
    @PostMapping("/generate")
    @Operation(summary = "批量生成合同", description = "根据服务器和链条生成所有合同")
    public Map<String, Object> generateContracts(
            @RequestParam String serverCode,
            @RequestParam String chainCode) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<String> files = contractGenerateService.generateContracts(serverCode, chainCode);
            result.put("success", true);
            result.put("data", files);
            result.put("message", "成功生成 " + files.size() + " 份合同");
        } catch (Exception e) {
            log.error("生成合同失败", e);
            result.put("success", false);
            result.put("message", "生成合同失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 批量生成合同并下载ZIP
     */
    @GetMapping("/download")
    @Operation(summary = "下载合同ZIP包", description = "批量生成合同并打包下载")
    public ResponseEntity<byte[]> downloadContracts(
            @RequestParam String serverCode,
            @RequestParam String chainCode) {
        try {
            byte[] zipData = contractGenerateService.generateContractsAsZip(serverCode, chainCode);

            String fileName = String.format("contracts_%s_%s.zip", serverCode, chainCode);
            String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8.toString())
                    .replaceAll("\\+", "%20");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.set("Content-Disposition", "attachment; filename=\"" + fileName + "\"; filename*=UTF-8''" + encodedFileName);

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(zipData);
        } catch (Exception e) {
            log.error("下载合同失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 生成单个合同并下载
     */
    @GetMapping("/generate-single/{recordId}")
    @Operation(summary = "生成单个合同", description = "根据记录ID生成单个合同并下载")
    public ResponseEntity<byte[]> generateSingleContract(@PathVariable Long recordId) {
        try {
            log.info("开始生成单个合同，记录ID: {}", recordId);
            
            // 生成合同并获取文件路径和文件名
            Map<String, Object> result = contractGenerateService.generateSingleContract(recordId);
            String filePath = (String) result.get("filePath");
            String fileName = (String) result.get("fileName");
            
            // 读取文件内容
            java.nio.file.Path path = java.nio.file.Paths.get(filePath);
            byte[] fileContent = java.nio.file.Files.readAllBytes(path);
            
            // URL编码文件名
            String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8.toString())
                    .replaceAll("\\+", "%20");
            
            // 设置响应头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.set("Content-Disposition", "attachment; filename=\"" + fileName + "\"; filename*=UTF-8''" + encodedFileName);
            
            log.info("单个合同生成成功: {}", fileName);
            
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(fileContent);
        } catch (Exception e) {
            log.error("生成单个合同失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }
}
