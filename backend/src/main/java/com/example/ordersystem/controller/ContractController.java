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
}
