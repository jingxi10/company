package com.example.ordersystem.common;

import lombok.Data;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Iterator;

/**
 * Excel合同模板填充工具（POI实现）
 * 功能：从模板文件生成成品合同，自动处理合并单元格和样式保持
 * 模板文件：服务器格式合同 东方-花生 42台模板.xlsx
 * 成品文件：服务器格式合同 东方-花生 42台.xlsx
 */
@Data
public class ServerContractTemplateFiller {

    // ==================== 核心配置（需根据实际路径修改） ====================
    /** 模板文件路径 */
    private String TEMPLATE_FILE_PATH = "D:/聊天工具/微信/聊天存储/xwechat_files/wxid_02stzlhfooox22_87ed/msg/file/2025-12/报单计划表项目(1)/报单计划表项目/backend/src/main/resources/template/服务器合同模板.xlsx";
    /** 成品文件输出路径 */
    private String FINISHED_FILE_PATH = "D:/聊天工具/微信/聊天存储/xwechat_files/wxid_02stzlhfooox22_87ed/msg/file/2025-12/报单计划表项目(1)/报单计划表项目/backend/src/main/resources/temp/";

    // ==================== 工作表名称常量 ====================
    private String SHEET_NAME_CONTRACT = "合同";
    private String SHEET_NAME_ACCEPTANCE = "验收单 ";
    private String SHEET_NAME_OWNERSHIP = "货权转移证明";

    // ==================== 样式配置常量 ====================
    private String FONT_NAME = "仿宋";
    private short FONT_SIZE = 10;
    private String MONEY_FORMAT = "#,##0.00";
    private String DATE_FORMAT = "yyyy年MM月dd日";

    // ==================== 合同数据常量 ====================
    private String PARTYANAME ;
    private String PARTYBNAME ;
    private String CONTRACT_NUMBER = "SXDFTY-SZHS-20251117"; // todo 生成合同号
    private String PRODUCTNAME = "服务器主机";
    private String PRODUCTMODEL = "RH2288H V5";
    private String PRODUCTUNIT = "台";
    private int PRODUCTQUANTITY = 42;
    private double PRODUCTUNITPRICE = 10000.00;
    private double PRODUCT_TOTAL_PRICE = 420000.00;
    private String DATE = "2025年11月20日";
    private String TRANSFER_CONDITION = "验收完成后即时转移";
    private String UNIT_NAME_PREFIX = "单位名称（章）：";
    private String DATE_PREFIX = "日期：";

    public static void main(String[] args) {
        System.out.println("=== 服务器合同模板填充工具开始执行 ===");
        long startTime = System.currentTimeMillis();

        try {
            ServerContractTemplateFiller serverContractTemplateFiller = new ServerContractTemplateFiller();
            serverContractTemplateFiller.fillTemplateToFinished(serverContractTemplateFiller.getTEMPLATE_FILE_PATH(), serverContractTemplateFiller.getFINISHED_FILE_PATH());

            long endTime = System.currentTimeMillis();
            System.out.println("\n=== 执行完成 ===");
            System.out.println("总耗时：" + (endTime - startTime) + "ms");

        } catch (IOException e) {
            System.err.println("\n=== 执行失败 ===");
            System.err.println("错误原因：" + e.getMessage());
            e.printStackTrace();
        }
    }


    public void fillTemplateToFinished()throws IOException{
        fillTemplateToFinished(TEMPLATE_FILE_PATH,FINISHED_FILE_PATH);
    }


    /**
     * 核心方法：从模板生成成品文件
     * @param templatePath 模板文件路径
     * @param finishedPath 成品文件路径
     * @throws IOException 文件操作异常
     */

    public  void fillTemplateToFinished(String templatePath, String finishedPath) throws IOException {
        try (FileInputStream templateFis = new FileInputStream(templatePath);
             Workbook workbook = new XSSFWorkbook(templateFis);
             FileOutputStream finishedFos = new FileOutputStream(finishedPath)) {

            System.out.println("1. 成功加载模板文件：" + templatePath);

            // 填充3个核心工作表数据（按合同逻辑顺序）
            fillContractSheet(workbook.getSheet(SHEET_NAME_CONTRACT));
            fillAcceptanceSheet(workbook.getSheet(SHEET_NAME_ACCEPTANCE));
            fillOwnershipSheet(workbook.getSheet(SHEET_NAME_OWNERSHIP));

            // 保存成品文件
            workbook.setForceFormulaRecalculation(true);
            workbook.write(finishedFos);
            System.out.println("3. 成品文件保存完成：" + finishedPath);

        } catch (IOException e) {
            throw new IOException("模板填充过程异常：" + e.getMessage(), e);
        }
    }

    /**
     * 填充【合同】工作表（核心修改：合同编号、产品信息、签字日期）
     */
    private  void fillContractSheet(Sheet sheet) {
        validateSheet(sheet, SHEET_NAME_CONTRACT);
        System.out.println("\n2. 开始填充【合同】工作表");

        Workbook workbook = sheet.getWorkbook();
        CellStyle defaultStyle = getDefaultCellStyle(workbook);
        CellStyle borderStyle = getDefaultBorderCellStyle(workbook);
        CellStyle moneyStyle = createMoneyCellStyle(workbook, borderStyle);
        CellStyle boldStyle = createBoldCellStyle(workbook, defaultStyle);
        CellStyle borderBoldStyle = createBoldCellStyle(workbook, borderStyle);

        // 填充甲方乙方信息（使用加粗样式）
        fillPartyInfo(sheet, boldStyle);

        // 填充合同编号
        modifyCell(sheet, 2, 6, CONTRACT_NUMBER, defaultStyle, "合同编号");

        // 填充产品信息（产品名称使用加粗样式）
        fillProductInfo(sheet, borderStyle, borderBoldStyle, moneyStyle);

        // 填充签字信息（公司名称使用加粗样式，日期使用默认样式）
        fillSignatureInfo(sheet, boldStyle, defaultStyle);

        System.out.println("【合同】工作表填充完成");
    }

    /**
     * 填充甲方乙方信息
     */
    private  void fillPartyInfo(Sheet sheet, CellStyle style) {
        modifyCell(sheet, 2, 2, PARTYANAME , style, "甲方(供方)：");
        modifyCell(sheet, 3, 2, PARTYBNAME , style, "乙方(需方)：");
    }

    /**
     * 填充产品信息
     * @param borderStyle 边框样式
     * @param borderBoldStyle 边框加粗样式（用于产品名称）
     * @param moneyStyle 货币样式
     */
    private  void fillProductInfo(Sheet sheet, CellStyle borderStyle, CellStyle borderBoldStyle, CellStyle moneyStyle) {
        // 产品名称加粗并在前后添加星号
        String productNameWithStars = "*" + PRODUCTNAME + "*";
        modifyCell(sheet, 7, 2, productNameWithStars, borderBoldStyle, "产品名称");
        modifyCell(sheet, 7, 3, PRODUCTMODEL, borderStyle, "型号配置");
        modifyCell(sheet, 7, 4, PRODUCTUNIT, borderStyle, "单位");
        modifyCell(sheet, 7, 5, PRODUCTQUANTITY, borderStyle, "数量（42台）");
        modifyCell(sheet, 7, 6, PRODUCTUNITPRICE, moneyStyle, "单价（10000元/台）");
//        modifyCell(sheet, 7, 7, PRODUCT_TOTAL_PRICE, moneyStyle, "金额（420000元）");
    }

    /**
     * 填充签字信息
     * @param boldStyle 加粗样式（用于公司名称）
     * @param dateStyle 日期样式
     */
    private  void fillSignatureInfo(Sheet sheet, CellStyle boldStyle, CellStyle dateStyle) {
//        String currentDate = getCurrentDate();
        modifyCell(sheet, 32, 2, UNIT_NAME_PREFIX + PARTYANAME, boldStyle, "单位名称（章）：");
        modifyCell(sheet, 32, 4, UNIT_NAME_PREFIX + PARTYBNAME, boldStyle, "单位名称（章）：");
        modifyCell(sheet, 33, 2, DATE_PREFIX + DATE, dateStyle, "日期");
        modifyCell(sheet, 33, 6, DATE_PREFIX + DATE, dateStyle, "日期");
    }

    /**
     * 获取当前日期字符串
     */
    private  String getCurrentDate() {
        SimpleDateFormat dateFormat = new SimpleDateFormat(DATE_FORMAT);
        return dateFormat.format(new Date());
    }

    /**
     * 填充【验收单 】工作表（核心修改：验收人、日期、结论）
     */
    private  void fillAcceptanceSheet(Sheet sheet) {
        validateSheet(sheet, SHEET_NAME_ACCEPTANCE);
        System.out.println("\n2. 开始填充【验收单】工作表");

        Workbook workbook = sheet.getWorkbook();
        CellStyle defaultStyle = getDefaultCellStyle(workbook);
        applyThinBorders(defaultStyle);

        // 预留：验收信息填充逻辑
        // modifyCell(sheet, 6, 2, "张三", defaultStyle, "验收人");
        // modifyCell(sheet, 6, 5, "2025年11月20日", defaultStyle, "验收日期");
        // modifyCell(sheet, 8, 2, "深圳市南山区科技园A座", defaultStyle, "验收地点");
        // modifyCell(sheet, 10, 2, "验收合格", boldStyle, "验收结论");
        // modifyCell(sheet, 11, 2, "所有服务器型号、数量与合同一致，性能测试达标", defaultStyle, "验收说明");

        System.out.println("【验收单】工作表填充完成");
    }

    /**
     * 应用细边框样式
     */
    private  void applyThinBorders(CellStyle style) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
    }

    /**
     * 填充【货权转移证明】工作表（核心修改：转移日期、盖章信息）
     */
    private  void fillOwnershipSheet(Sheet sheet) {
        validateSheet(sheet, SHEET_NAME_OWNERSHIP);
        System.out.println("\n2. 开始填充【货权转移证明】工作表");

        Workbook workbook = sheet.getWorkbook();
        CellStyle defaultStyle = getDefaultCellStyle(workbook);
        CellStyle borderStyle = getDefaultBorderCellStyle(workbook);

        // 填充货权转移基础信息
        modifyCell(sheet, 8, 2, DATE, borderStyle, "货权转移日期");
        modifyCell(sheet, 10, 2, TRANSFER_CONDITION, borderStyle, "转移条件");

        // 填充双方盖章确认
        modifyCell(sheet, 22, 2, DATE, defaultStyle, "甲方盖章日期");
        modifyCell(sheet, 29, 2, DATE, defaultStyle, "乙方盖章日期");

        System.out.println("【货权转移证明】工作表填充完成");
    }

    /**
     * 验证工作表是否存在
     */
    private  void validateSheet(Sheet sheet, String sheetName) {
        if (sheet == null) {
            throw new IllegalArgumentException("工作表【" + sheetName + "】不存在，请检查模板文件结构！");
        }
    }

    // ==================== 通用工具方法（样式、单元格处理） ====================
    /**
     * 获取默认单元格样式（匹配合同模板格式：仿宋10号字、无边框、左对齐）
     */
    private  CellStyle getDefaultCellStyle(Workbook workbook) {
        return createBaseCellStyle(workbook, BorderStyle.NONE);
    }

    /**
     * 获取带边框的默认单元格样式（匹配合同模板格式：仿宋10号字、细边框、左对齐）
     */
    private  CellStyle getDefaultBorderCellStyle(Workbook workbook) {
        return createBaseCellStyle(workbook, BorderStyle.THIN);
    }

    /**
     * 创建基础单元格样式
     * @param workbook 工作簿对象
     * @param borderStyle 边框样式
     * @return 单元格样式
     */
    private  CellStyle createBaseCellStyle(Workbook workbook, BorderStyle borderStyle) {
        CellStyle style = workbook.createCellStyle();
        Font font = createDefaultFont(workbook);

        // 对齐方式
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);

        // 边框设置
        style.setBorderTop(borderStyle);
        style.setBorderBottom(borderStyle);
        style.setBorderLeft(borderStyle);
        style.setBorderRight(borderStyle);
        setBorderColors(style);

        style.setFont(font);
        return style;
    }

    /**
     * 创建默认字体
     */
    private  Font createDefaultFont(Workbook workbook) {
        Font font = workbook.createFont();
        font.setFontName(FONT_NAME);
        font.setFontHeightInPoints(FONT_SIZE);
        font.setColor(IndexedColors.BLACK.getIndex());
        return font;
    }

    /**
     * 设置边框颜色为黑色
     */
    private  void setBorderColors(CellStyle style) {
        short blackColor = IndexedColors.BLACK.getIndex();
        style.setTopBorderColor(blackColor);
        style.setBottomBorderColor(blackColor);
        style.setLeftBorderColor(blackColor);
        style.setRightBorderColor(blackColor);
    }

    /**
     * 创建货币样式（保留2位小数，格式：#,##0.00）
     */
    private  CellStyle createMoneyCellStyle(Workbook workbook, CellStyle baseStyle) {
        CellStyle moneyStyle = workbook.createCellStyle();
        moneyStyle.cloneStyleFrom(baseStyle);

        DataFormat dataFormat = workbook.createDataFormat();
        moneyStyle.setDataFormat(dataFormat.getFormat(MONEY_FORMAT));

        return moneyStyle;
    }

    /**
     * 创建加粗样式（基于基础样式扩展，用于重要信息）
     */
    private  CellStyle createBoldCellStyle(Workbook workbook, CellStyle baseStyle) {
        CellStyle boldStyle = workbook.createCellStyle();
        boldStyle.cloneStyleFrom(baseStyle);

        Font baseFont = workbook.getFontAt(baseStyle.getFontIndex());
        Font boldFont = createBoldFont(workbook, baseFont);

        boldStyle.setFont(boldFont);
        return boldStyle;
    }

    /**
     * 创建加粗字体
     */
    private  Font createBoldFont(Workbook workbook, Font baseFont) {
        Font boldFont = workbook.createFont();
        boldFont.setFontName(baseFont.getFontName());
        boldFont.setFontHeightInPoints(baseFont.getFontHeightInPoints());
        boldFont.setColor(baseFont.getColor());
        boldFont.setBold(true);
        return boldFont;
    }

    /**
     * 修改单元格（自动处理合并单元格，避免read-only异常）
     * @param sheet 工作表对象
     * @param rowNum 行号（1-based，如第1行传1）
     * @param colNum 列号（1-based，如第6列传6）
     * @param value 填充值（支持String、Integer、Double等）
     * @param style 单元格样式
     * @param desc 修改描述（用于日志输出）
     */
    private  void modifyCell(Sheet sheet, int rowNum, int colNum,
                                   Object value, CellStyle style, String desc) {
        int[] indices = resolveCellIndices(sheet, rowNum, colNum);
        int rowIdx = indices[0];
        int colIdx = indices[1];

        Cell cell = getOrCreateCell(sheet, rowIdx, colIdx);
        cell.setCellStyle(style);
        setCellValue(cell, value);

        System.out.printf(" | 完成：%s = %s%n", desc, value);
    }

    /**
     * 解析单元格索引（处理合并单元格）
     * @return [行索引, 列索引]（0-based）
     */
    private  int[] resolveCellIndices(Sheet sheet, int rowNum, int colNum) {
        int rowIdx = rowNum - 1;
        int colIdx = colNum - 1;

        if (isMergedCell(sheet, rowNum, colNum)) {
            CellRangeAddress mergedRange = getMergedCellRange(sheet, rowNum, colNum);
            rowIdx = mergedRange.getFirstRow();
            colIdx = mergedRange.getFirstColumn();
            System.out.printf("   [合并单元格] 区域：%s → 实际修改：行%d列%d",
                    mergedRange.formatAsString(), rowIdx + 1, colIdx + 1);
        }

        return new int[]{rowIdx, colIdx};
    }

    /**
     * 获取或创建单元格
     */
    private  Cell getOrCreateCell(Sheet sheet, int rowIdx, int colIdx) {
        Row row = sheet.getRow(rowIdx);
        if (row == null) {
            row = sheet.createRow(rowIdx);
        }

        Cell cell = row.getCell(colIdx);
        if (cell == null) {
            cell = row.createCell(colIdx);
        }

        return cell;
    }

    /**
     * 设置单元格值（自动适配数据类型）
     */
    private  void setCellValue(Cell cell, Object value) {
        if (value instanceof String) {
            cell.setCellType(CellType.STRING);
            cell.setCellValue((String) value);
        } else if (value instanceof Integer) {
            cell.setCellType(CellType.NUMERIC);
            cell.setCellValue((Integer) value);
        } else if (value instanceof Double) {
            cell.setCellType(CellType.NUMERIC);
            cell.setCellValue((Double) value);
        } else if (value instanceof Boolean) {
            cell.setCellType(CellType.BOOLEAN);
            cell.setCellValue((Boolean) value);
        } else {
            cell.setCellType(CellType.STRING);
            cell.setCellValue(String.valueOf(value));
        }
    }

    /**
     * 判断单元格是否为合并单元格
     */
    private  boolean isMergedCell(Sheet sheet, int rowNum, int colNum) {
        return findMergedRange(sheet, rowNum, colNum) != null;
    }

    /**
     * 获取合并单元格的区域对象
     */
    private  CellRangeAddress getMergedCellRange(Sheet sheet, int rowNum, int colNum) {
        return findMergedRange(sheet, rowNum, colNum);
    }

    /**
     * 查找包含指定单元格的合并区域
     */
    private  CellRangeAddress findMergedRange(Sheet sheet, int rowNum, int colNum) {
        int rowIdx = rowNum - 1;
        int colIdx = colNum - 1;

        Iterator<CellRangeAddress> mergedIter = sheet.getMergedRegions().iterator();
        while (mergedIter.hasNext()) {
            CellRangeAddress mergedRange = mergedIter.next();
            if (isCellInRange(rowIdx, colIdx, mergedRange)) {
                return mergedRange;
            }
        }
        return null;
    }

    /**
     * 判断单元格是否在合并区域内
     */
    private  boolean isCellInRange(int rowIdx, int colIdx, CellRangeAddress range) {
        return rowIdx >= range.getFirstRow() && rowIdx <= range.getLastRow() &&
               colIdx >= range.getFirstColumn() && colIdx <= range.getLastColumn();
    }
}