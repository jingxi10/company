package com.example.ordersystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ordersystem.common.PageResult;
import com.example.ordersystem.common.Result;
import com.example.ordersystem.dto.CompanyDTO;
import com.example.ordersystem.dto.CompanyUpdateDTO;
import com.example.ordersystem.service.CompanyService;
import com.example.ordersystem.vo.CompanyVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 公司信息控制器
 */
@RestController
@RequestMapping("/api/companies")
@RequiredArgsConstructor
@Tag(name = "公司管理", description = "公司信息的增删改查接口")
public class CompaniesController {

    private final CompanyService companyService;

    /**
     * 分页查询公司列表
     */
    @GetMapping
    @Operation(summary = "查询公司列表", description = "支持按公司名称、新老用户、利润留存筛选")
    public Result<PageResult<CompanyVO>> getCompanyList(
            @Parameter(description = "当前页码", example = "1") @RequestParam(defaultValue = "1") Long page,
            @Parameter(description = "每页大小", example = "10") @RequestParam(defaultValue = "10") Long pageSize,
            @Parameter(description = "关键词（公司名称）") @RequestParam(required = false) String keyword,
            @Parameter(description = "新老用户") @RequestParam(required = false) String userType,
            @Parameter(description = "利润留存") @RequestParam(required = false) String profitRetention
    ) {
        Page<CompanyVO> pageResult = companyService.getCompanyPage(page, pageSize, keyword, userType, profitRetention);
        PageResult<CompanyVO> result = new PageResult<>(
                pageResult.getRecords(),
                pageResult.getTotal(),
                pageResult.getCurrent(),
                pageResult.getSize()
        );
        return Result.success(result);
    }

    /**
     * 根据ID查询公司详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "查询公司详情", description = "根据公司ID查询详细信息")
    public Result<CompanyVO> getCompanyById(
            @Parameter(description = "公司ID", required = true) @PathVariable Long id
    ) {
        CompanyVO companyVO = companyService.getCompanyById(id);
        return Result.success(companyVO);
    }

    /**
     * 新增公司
     */
    @PostMapping
    @Operation(summary = "新增公司", description = "创建新的公司信息")
    public Result<Void> addCompany(@Valid @RequestBody CompanyDTO companyDTO) {
        companyService.addCompany(companyDTO);
        return Result.success("新增成功", null);
    }

    /**
     * 更新公司信息
     */
    @PutMapping("/{id}")
    @Operation(summary = "更新公司信息", description = "修改公司的部分或全部字段")
    public Result<Void> updateCompany(
            @Parameter(description = "公司ID", required = true) @PathVariable Long id,
            @Valid @RequestBody CompanyUpdateDTO companyUpdateDTO
    ) {
        companyService.updateCompany(id, companyUpdateDTO);
        return Result.success("更新成功", null);
    }

    /**
     * 删除公司
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除公司", description = "根据ID删除公司")
    public Result<Void> deleteCompany(
            @Parameter(description = "公司ID", required = true) @PathVariable Long id
    ) {
        companyService.deleteCompany(id);
        return Result.success("删除成功", null);
    }

    /**
     * 批量删除公司
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除公司", description = "根据ID列表批量删除公司")
    public Result<Void> batchDeleteCompanies(@RequestBody List<Long> ids) {
        companyService.batchDeleteCompanies(ids);
        return Result.success("批量删除成功", null);
    }

    /**
     * 根据公司名称列表批量获取公司信息
     */
    @PostMapping("/batch-by-names")
    @Operation(summary = "批量获取公司信息", description = "根据公司名称列表批量获取公司信息")
    public Result<List<CompanyVO>> getCompaniesByNames(@RequestBody List<String> companyNames) {
        List<CompanyVO> companies = companyService.getCompaniesByNames(companyNames);
        return Result.success(companies);
    }

    /**
     * 根据公司名称获取公司信息
     */
    @GetMapping("/by-name")
    @Operation(summary = "根据公司名称获取公司信息", description = "根据公司名称查询公司详细信息")
    public Result<CompanyVO> getCompanyByName(
            @Parameter(description = "公司名称", required = true) @RequestParam String companyName
    ) {
        CompanyVO company = companyService.getCompanyByName(companyName);
        if (company == null) {
            return Result.error("公司不存在");
        }
        return Result.success(company);
    }

    /**
     * 根据公司名称更新公司信息
     */
    @PutMapping("/by-name")
    @Operation(summary = "根据公司名称更新公司信息", description = "根据公司名称更新公司信息")
    public Result<Void> updateCompanyByName(
            @Parameter(description = "公司名称", required = true) @RequestParam String companyName,
            @Valid @RequestBody CompanyUpdateDTO companyUpdateDTO
    ) {
        companyService.updateCompanyByName(companyName, companyUpdateDTO);
        return Result.success("更新成功", null);
    }


}

