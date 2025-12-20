package com.example.ordersystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ordersystem.common.PageResult;
import com.example.ordersystem.common.Result;
import com.example.ordersystem.dto.CompanyUpdateDTO;
import com.example.ordersystem.service.CompanyService;
import com.example.ordersystem.vo.CompanyVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 报单计划表控制器
 */
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
@Tag(name = "报单计划表", description = "报单公司列表展示和编辑接口")
public class OrderController {

    private final CompanyService companyService;

    /**
     * 查询报单公司列表
     */
    @GetMapping("/companies")
    @Operation(summary = "查询报单公司列表", description = "按开票量降序排列，支持筛选")
    public Result<PageResult<CompanyVO>> getOrderCompanyList(
            @Parameter(description = "当前页码", example = "1") @RequestParam(defaultValue = "1") Long page,
            @Parameter(description = "每页大小", example = "10") @RequestParam(defaultValue = "10") Long pageSize,
            @Parameter(description = "新老用户") @RequestParam(required = false) String userType,
            @Parameter(description = "利润留存") @RequestParam(required = false) String profitRetention,
            @Parameter(description = "排序字段", example = "invoiceAmount") @RequestParam(defaultValue = "invoiceAmount") String sort,
            @Parameter(description = "排序方式", example = "desc") @RequestParam(defaultValue = "desc") String order
    ) {
        Page<CompanyVO> pageResult = companyService.getOrderCompanyPage(page, pageSize, userType, profitRetention, sort, order);
        PageResult<CompanyVO> result = new PageResult<>(
                pageResult.getRecords(),
                pageResult.getTotal(),
                pageResult.getCurrent(),
                pageResult.getSize()
        );
        return Result.success(result);
    }

    /**
     * 更新报单公司字段（实时编辑）
     */
    @PutMapping("/companies/{id}")
    @Operation(summary = "更新报单公司字段", description = "用于实时编辑类目、备注、票额、转账限额等字段")
    public Result<Void> updateOrderCompany(
            @Parameter(description = "公司ID", required = true) @PathVariable Long id,
            @Valid @RequestBody CompanyUpdateDTO companyUpdateDTO
    ) {
        companyService.updateCompany(id, companyUpdateDTO);
        return Result.success("更新成功", null);
    }

}

