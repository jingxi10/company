package com.example.ordersystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ordersystem.common.PageResult;
import com.example.ordersystem.common.Result;
import com.example.ordersystem.service.SchedulingService;
import com.example.ordersystem.vo.CompanyBusinessSummaryVO;
import com.example.ordersystem.vo.SchedulingRecordVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 排单计划表控制器
 */
@RestController
@RequestMapping("/api/scheduling")
@RequiredArgsConstructor
@Tag(name = "排单计划表", description = "排单计划表业务记录管理接口")
public class SchedulingController {

    private final SchedulingService schedulingService;

    /**
     * 获取服务器列表
     */
    @GetMapping("/servers")
    @Operation(summary = "获取服务器列表", description = "返回所有可用的服务器")
    public Result<List<SchedulingService.ServerInfo>> getServers() {
        List<SchedulingService.ServerInfo> servers = schedulingService.getServers();
        return Result.success(servers);
    }

    /**
     * 获取链条列表
     */
    @GetMapping("/servers/{serverCode}/chains")
    @Operation(summary = "获取链条列表", description = "获取指定服务器下的所有链条")
    public Result<List<SchedulingService.ChainInfo>> getChains(
            @Parameter(description = "服务器代码", required = true, example = "server01")
            @PathVariable String serverCode
    ) {
        List<SchedulingService.ChainInfo> chains = schedulingService.getChains(serverCode);
        return Result.success(chains);
    }

    /**
     * 获取链条业务记录
     */
    @GetMapping("/servers/{serverCode}/chains/{chainCode}/records")
    @Operation(summary = "获取链条业务记录", description = "分页查询指定服务器和链条的业务记录")
    public Result<PageResult<SchedulingRecordVO>> getChainRecords(
            @Parameter(description = "服务器代码", required = true, example = "server01")
            @PathVariable String serverCode,
            @Parameter(description = "链条代码", required = true, example = "chain_a")
            @PathVariable String chainCode,
            @Parameter(description = "当前页码", example = "1")
            @RequestParam(defaultValue = "1") Long page,
            @Parameter(description = "每页大小", example = "10")
            @RequestParam(defaultValue = "10") Long pageSize,
            @Parameter(description = "上游名称（模糊查询）")
            @RequestParam(required = false) String mainCompany,
            @Parameter(description = "下游名称（模糊查询）")
            @RequestParam(required = false) String partnerCompany,
            @Parameter(description = "类目（精确匹配）")
            @RequestParam(required = false) String category,
            @Parameter(description = "品名（精确匹配）")
            @RequestParam(required = false) String productName
    ) {
        Page<SchedulingRecordVO> pageResult = schedulingService.getChainRecords(
                serverCode, chainCode, page, pageSize, mainCompany, partnerCompany, category, productName
        );
        
        PageResult<SchedulingRecordVO> result = new PageResult<>(
                pageResult.getRecords(),
                pageResult.getTotal(),
                pageResult.getCurrent(),
                pageResult.getSize()
        );
        
        return Result.success(result);
    }

    /**
     * 搜索公司业务
     */
    @GetMapping("/servers/{serverCode}/chains/{chainCode}/companies/search")
    @Operation(summary = "搜索公司业务", description = "在当前服务器和链条中搜索指定公司的所有业务记录")
    public Result<CompanyBusinessSummaryVO> searchCompany(
            @Parameter(description = "服务器代码", required = true, example = "server01")
            @PathVariable String serverCode,
            @Parameter(description = "链条代码", required = true, example = "chain_a")
            @PathVariable String chainCode,
            @Parameter(description = "公司名称关键词", required = true)
            @RequestParam String keyword
    ) {
        CompanyBusinessSummaryVO summary = schedulingService.searchCompany(serverCode, chainCode, keyword);
        return Result.success(summary);
    }

    /**
     * 获取链条类目列表
     */
    @GetMapping("/servers/{serverCode}/chains/{chainCode}/categories")
    @Operation(summary = "获取类目列表", description = "获取指定链条的所有类目")
    public Result<List<String>> getCategories(
            @Parameter(description = "服务器代码", required = true, example = "server01")
            @PathVariable String serverCode,
            @Parameter(description = "链条代码", required = true, example = "chain_a")
            @PathVariable String chainCode
    ) {
        List<String> categories = schedulingService.getCategories(serverCode, chainCode);
        return Result.success(categories);
    }

    /**
     * 批量更新产品型号
     */
    @PostMapping("/update-product-model")
    @Operation(summary = "批量更新产品型号", description = "根据品名批量更新scheduling_company表的产品型号")
    public Result<Integer> updateProductModel(
            @Parameter(description = "品名", required = true)
            @RequestParam String productName,
            @Parameter(description = "产品型号", required = true)
            @RequestParam String productModel
    ) {
        int updateCount = schedulingService.updateProductModelByProductName(productName, productModel);
        return Result.success(updateCount);
    }

    /**
     * 获取上游的所有业务记录
     * 注意：此路由放在最后，避免与 /servers/{serverCode}/chains/{chainCode}/records 冲突
     */
    @GetMapping("/companies/main-company/records")
    @Operation(summary = "获取上游所有业务记录", description = "查询指定上游的所有业务记录（跨服务器和链条）")
    public Result<List<SchedulingRecordVO>> getMainCompanyAllRecords(
            @Parameter(description = "上游名称", required = true)
            @RequestParam(required = true) String mainCompany
    ) {
        // 记录请求参数
        System.out.println("收到上游详情查询请求，mainCompany: " + mainCompany);
        
        List<SchedulingRecordVO> records = schedulingService.getMainCompanyAllRecords(mainCompany);
        System.out.println("查询到 " + records.size() + " 条记录");
        
        return Result.success(records);
    }

    /**
     * 获取下游的所有业务记录
     */
    @GetMapping("/companies/partner-company/records")
    @Operation(summary = "获取下游所有业务记录", description = "查询指定下游的所有业务记录（跨服务器和链条）")
    public Result<List<SchedulingRecordVO>> getPartnerCompanyAllRecords(
            @Parameter(description = "下游名称", required = true)
            @RequestParam(required = true) String partnerCompany
    ) {
        // 记录请求参数
        System.out.println("收到下游详情查询请求，partnerCompany: " + partnerCompany);
        
        List<SchedulingRecordVO> records = schedulingService.getPartnerCompanyAllRecords(partnerCompany);
        System.out.println("查询到 " + records.size() + " 条记录");
        
        return Result.success(records);
    }

    /**
     * 获取公司的所有业务记录（包括作为上游和下游）
     */
    @GetMapping("/companies/all-records")
    @Operation(summary = "获取公司所有业务记录", description = "查询指定公司的所有业务记录（包括作为上游和下游，跨服务器和链条）")
    public Result<List<SchedulingRecordVO>> getCompanyAllRecords(
            @Parameter(description = "公司名称", required = true)
            @RequestParam(required = true) String companyName
    ) {
        // 记录请求参数
        System.out.println("收到公司详情查询请求，companyName: " + companyName);
        
        List<SchedulingRecordVO> records = schedulingService.getCompanyAllRecords(companyName);
        System.out.println("查询到 " + records.size() + " 条记录");
        
        return Result.success(records);
    }

    /**
     * 创建链条业务记录
     */
    @PostMapping("/servers/{serverCode}/chains/{chainCode}/records")
    @Operation(summary = "创建链条业务记录", description = "在指定服务器和链条中创建新的业务记录")
    public Result<SchedulingRecordVO> createChainRecord(
            @Parameter(description = "服务器代码", required = true, example = "server01")
            @PathVariable String serverCode,
            @Parameter(description = "链条代码", required = true, example = "chain_a")
            @PathVariable String chainCode,
            @RequestBody SchedulingRecordVO record
    ) {
        SchedulingRecordVO created = schedulingService.createChainRecord(serverCode, chainCode, record);
        return Result.success(created);
    }

    /**
     * 更新链条业务记录
     */
    @PutMapping("/servers/{serverCode}/chains/{chainCode}/records/{recordId}")
    @Operation(summary = "更新链条业务记录", description = "更新指定服务器和链条中的业务记录")
    public Result<SchedulingRecordVO> updateChainRecord(
            @Parameter(description = "服务器代码", required = true, example = "server01")
            @PathVariable String serverCode,
            @Parameter(description = "链条代码", required = true, example = "chain_a")
            @PathVariable String chainCode,
            @Parameter(description = "记录ID", required = true)
            @PathVariable Long recordId,
            @RequestBody SchedulingRecordVO record
    ) {
        SchedulingRecordVO updated = schedulingService.updateChainRecord(serverCode, chainCode, recordId, record);
        return Result.success(updated);
    }

    /**
     * 删除链条业务记录
     */
    @DeleteMapping("/servers/{serverCode}/chains/{chainCode}/records/{recordId}")
    @Operation(summary = "删除链条业务记录", description = "删除指定服务器和链条中的业务记录")
    public Result<Void> deleteChainRecord(
            @Parameter(description = "服务器代码", required = true, example = "server01")
            @PathVariable String serverCode,
            @Parameter(description = "链条代码", required = true, example = "chain_a")
            @PathVariable String chainCode,
            @Parameter(description = "记录ID", required = true)
            @PathVariable Long recordId
    ) {
        schedulingService.deleteChainRecord(serverCode, chainCode, recordId);
        return Result.success(null);
    }
}
