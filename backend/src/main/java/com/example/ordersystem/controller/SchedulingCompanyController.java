package com.example.ordersystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.ordersystem.common.PageResult;
import com.example.ordersystem.common.Result;
import com.example.ordersystem.dto.SchedulingCompanyDTO;
import com.example.ordersystem.service.SchedulingCompanyService;
import com.example.ordersystem.vo.SchedulingCompanyVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 排单公司管理控制器
 */
@RestController
@RequestMapping("/api/scheduling-company")
@RequiredArgsConstructor
@Tag(name = "排单公司管理", description = "排单公司数据的增删改查接口")
public class SchedulingCompanyController {

    private final SchedulingCompanyService schedulingCompanyService;

    /**
     * 分页查询排单公司列表
     */
    @GetMapping
    @Operation(summary = "分页查询排单公司列表", description = "支持关键词搜索、服务器和链条筛选")
    public Result<PageResult<SchedulingCompanyVO>> getSchedulingCompanyPage(
            @Parameter(description = "当前页码", example = "1")
            @RequestParam(defaultValue = "1") Long page,
            @Parameter(description = "每页大小", example = "10")
            @RequestParam(defaultValue = "10") Long pageSize,
            @Parameter(description = "关键词（搜索上游或下游）")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "服务器名称")
            @RequestParam(required = false) String serverName,
            @Parameter(description = "链条名称")
            @RequestParam(required = false) String chainName
    ) {
        Page<SchedulingCompanyVO> pageResult = schedulingCompanyService.getSchedulingCompanyPage(
                page, pageSize, keyword, serverName, chainName
        );
        
        PageResult<SchedulingCompanyVO> result = new PageResult<>(
                pageResult.getRecords(),
                pageResult.getTotal(),
                pageResult.getCurrent(),
                pageResult.getSize()
        );
        
        return Result.success(result);
    }

    /**
     * 根据ID查询排单公司详情
     */
    @GetMapping("/{id}")
    @Operation(summary = "查询排单公司详情")
    public Result<SchedulingCompanyVO> getSchedulingCompanyById(
            @Parameter(description = "排单公司ID", required = true)
            @PathVariable Long id
    ) {
        SchedulingCompanyVO vo = schedulingCompanyService.getSchedulingCompanyById(id);
        return Result.success(vo);
    }

    /**
     * 新增排单公司
     */
    @PostMapping
    @Operation(summary = "新增排单公司")
    public Result<Void> addSchedulingCompany(
            @Valid @RequestBody SchedulingCompanyDTO dto
    ) {
        schedulingCompanyService.addSchedulingCompany(dto);
        return Result.success("新增成功", null);
    }

    /**
     * 更新排单公司
     */
    @PutMapping("/{id}")
    @Operation(summary = "更新排单公司")
    public Result<Void> updateSchedulingCompany(
            @Parameter(description = "排单公司ID", required = true)
            @PathVariable Long id,
            @Valid @RequestBody SchedulingCompanyDTO dto
    ) {
        schedulingCompanyService.updateSchedulingCompany(id, dto);
        return Result.success("更新成功", null);
    }

    /**
     * 删除排单公司
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除排单公司")
    public Result<Void> deleteSchedulingCompany(
            @Parameter(description = "排单公司ID", required = true)
            @PathVariable Long id
    ) {
        schedulingCompanyService.deleteSchedulingCompany(id);
        return Result.success("删除成功", null);
    }

    /**
     * 批量删除排单公司
     */
    @DeleteMapping("/batch")
    @Operation(summary = "批量删除排单公司")
    public Result<Void> batchDeleteSchedulingCompanies(
            @RequestBody List<Long> ids
    ) {
        schedulingCompanyService.batchDeleteSchedulingCompanies(ids);
        return Result.success("批量删除成功", null);
    }
}
