package com.example.aidemo.demos.web;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class TableStructureExport {

    // 输入目录
    private static final String INPUT_DIR =
            System.getProperty("user.home") + "\\Downloads\\table";

    // 输出 Excel 文件
    private static final String OUTPUT_FILE =
            INPUT_DIR + "\\数据库表结构汇总.xlsx";

    // Excel 表头
    private static final String[] HEADERS = {
            "序号", "字段名", "数据类型", "非空",
            "缺省", "键", "额外的", "注释"
    };

    public static void main(String[] args) {

        try {
            // 按表名保存表结构
            Map<String, List<String[]>> tableMap =
                    new LinkedHashMap<>();

            File directory = new File(INPUT_DIR);

            if (!directory.exists() || !directory.isDirectory()) {
                throw new RuntimeException("输入目录不存在：" + INPUT_DIR);
            }

            File[] files = directory.listFiles();

            if (files == null || files.length == 0) {
                throw new RuntimeException("目录下没有文件");
            }

            // 遍历目录中的 CSV 文件
            for (File file : files) {

                if (!file.isFile()
                        || !file.getName().toLowerCase().endsWith(".csv")) {
                    continue;
                }

                System.out.println("正在读取：" + file.getName());

                readCsv(file, tableMap);
            }

            if (tableMap.isEmpty()) {
                throw new RuntimeException("没有读取到有效的表结构数据");
            }

            // 生成 Excel
            exportExcel(tableMap);

            System.out.println("--------------------------------");
            System.out.println("Excel 生成成功！");
            System.out.println("表数量：" + tableMap.size());
            System.out.println("文件位置：" + OUTPUT_FILE);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 读取 CSV 文件
     */
    private static void readCsv(
            File file,
            Map<String, List<String[]>> tableMap) throws Exception {

        List<String[]> rows = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        new FileInputStream(file),
                        StandardCharsets.UTF_8))) {

            String line;

            while ((line = reader.readLine()) != null) {
                String[] columns = parseCsvLine(line);

                if (columns.length > 0) {
                    rows.add(columns);
                }
            }
        }

        if (rows.isEmpty()) {
            return;
        }

        // 读取表头
        String[] header = rows.get(0);

        // 判断是否存在表名列
        int tableNameIndex = -1;

        for (int i = 0; i < header.length; i++) {
            if ("表名".equals(header[i].trim())) {
                tableNameIndex = i;
                break;
            }
        }

        // 不存在表名列时，使用 CSV 文件名作为表名
        String defaultTableName = file.getName();

        int dotIndex = defaultTableName.lastIndexOf(".");
        if (dotIndex > 0) {
            defaultTableName = defaultTableName.substring(0, dotIndex);
        }

        // 数据列对应关系
        int[] columnIndexes = new int[HEADERS.length];

        for (int i = 0; i < HEADERS.length; i++) {
            columnIndexes[i] = -1;

            for (int j = 0; j < header.length; j++) {
                if (HEADERS[i].equals(header[j].trim())) {
                    columnIndexes[i] = j;
                    break;
                }
            }
        }

        // 读取数据行
        for (int i = 1; i < rows.size(); i++) {

            String[] row = rows.get(i);

            if (row.length == 0) {
                continue;
            }

            // 获取表名
            String tableName = defaultTableName;

            if (tableNameIndex >= 0
                    && tableNameIndex < row.length) {
                tableName = row[tableNameIndex].trim();
            }

            if (tableName == null || tableName.trim().isEmpty()) {
                continue;
            }

            // 提取字段结构
            String[] data = new String[HEADERS.length];

            for (int j = 0; j < HEADERS.length; j++) {
                int index = columnIndexes[j];

                if (index >= 0 && index < row.length) {
                    data[j] = row[index].trim();
                } else {
                    data[j] = "";
                }
            }

            // 按表名分组
            tableMap.computeIfAbsent(
                    tableName,
                    k -> new ArrayList<>()
            ).add(data);
        }
    }

    /**
     * 解析 CSV 行，支持双引号及字段内逗号
     */
    private static String[] parseCsvLine(String line) {

        List<String> result = new ArrayList<>();
        StringBuilder value = new StringBuilder();

        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {

            char c = line.charAt(i);

            if (c == '"') {

                if (inQuotes
                        && i + 1 < line.length()
                        && line.charAt(i + 1) == '"') {

                    value.append('"');
                    i++;

                } else {
                    inQuotes = !inQuotes;
                }

            } else if (c == ',' && !inQuotes) {

                result.add(value.toString());
                value.setLength(0);

            } else {
                value.append(c);
            }
        }

        result.add(value.toString());

        // 去除 UTF-8 BOM
        if (!result.isEmpty()) {
            result.set(0, result.get(0).replace("\uFEFF", ""));
        }

        return result.toArray(new String[0]);
    }

    /**
     * 生成 Excel
     */
    private static void exportExcel(
            Map<String, List<String[]>> tableMap) throws Exception {

        try (Workbook workbook = new XSSFWorkbook()) {

            // 创建表头样式
            CellStyle headerStyle = workbook.createCellStyle();

            headerStyle.setFillForegroundColor(
                    IndexedColors.GREY_25_PERCENT.getIndex());

            headerStyle.setFillPattern(
                    FillPatternType.SOLID_FOREGROUND);

            headerStyle.setAlignment(
                    HorizontalAlignment.CENTER);

            headerStyle.setVerticalAlignment(
                    VerticalAlignment.CENTER);

            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);

            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            // 普通单元格样式
            CellStyle contentStyle = workbook.createCellStyle();

            contentStyle.setVerticalAlignment(
                    VerticalAlignment.CENTER);

            contentStyle.setBorderBottom(BorderStyle.THIN);
            contentStyle.setBorderTop(BorderStyle.THIN);
            contentStyle.setBorderLeft(BorderStyle.THIN);
            contentStyle.setBorderRight(BorderStyle.THIN);

            // 防止 Excel Sheet 名重复
            Set<String> usedSheetNames = new HashSet<>();

            for (Map.Entry<String, List<String[]>> entry
                    : tableMap.entrySet()) {

                String tableName = entry.getKey();

                List<String[]> dataList = entry.getValue();

                // 创建 Sheet
                String sheetName = getUniqueSheetName(
                        tableName, usedSheetNames);

                Sheet sheet = workbook.createSheet(sheetName);

                // 创建表头
                Row headerRow = sheet.createRow(0);
                headerRow.setHeightInPoints(25);

                for (int i = 0; i < HEADERS.length; i++) {

                    Cell cell = headerRow.createCell(i);

                    cell.setCellValue(HEADERS[i]);

                    cell.setCellStyle(headerStyle);
                }

                // 写入表结构数据
                for (int i = 0; i < dataList.size(); i++) {

                    Row row = sheet.createRow(i + 1);

                    String[] data = dataList.get(i);

                    for (int j = 0; j < HEADERS.length; j++) {

                        Cell cell = row.createCell(j);

                        cell.setCellValue(
                                data[j] == null ? "" : data[j]);

                        cell.setCellStyle(contentStyle);
                    }
                }

                // 自动列宽
                for (int i = 0; i < HEADERS.length; i++) {
                    sheet.autoSizeColumn(i);

                    // 中文列宽适当放大
                    int width = sheet.getColumnWidth(i) + 1500;

                    sheet.setColumnWidth(
                            i, Math.min(width, 15000));
                }

                // 冻结第一行
                sheet.createFreezePane(0, 1);

                // 开启筛选
                sheet.setAutoFilter(
                        new org.apache.poi.ss.util.CellRangeAddress(
                                0, dataList.size(),
                                0, HEADERS.length - 1));

                System.out.println(
                        "已生成 Sheet：" + sheetName
                                + "，字段数量：" + dataList.size());
            }

            // 写出文件
            try (FileOutputStream out =
                         new FileOutputStream(OUTPUT_FILE)) {

                workbook.write(out);
            }
        }
    }

    /**
     * 生成合法且唯一的 Sheet 名称
     */
    private static String getUniqueSheetName(
            String name, Set<String> usedNames) {

        // Excel Sheet 名称最长 31 个字符
        String sheetName = name.replaceAll("[\\\\/?*\\[\\]:]", "_");

        if (sheetName.length() > 31) {
            sheetName = sheetName.substring(0, 31);
        }

        if (sheetName.trim().isEmpty()) {
            sheetName = "Sheet";
        }

        String originalName = sheetName;
        int index = 1;

        while (usedNames.contains(sheetName.toLowerCase())) {

            String suffix = "_" + index++;

            int maxLength = 31 - suffix.length();

            sheetName = originalName.substring(
                    0, Math.min(originalName.length(), maxLength))
                    + suffix;
        }

        usedNames.add(sheetName.toLowerCase());

        return sheetName;
    }
}
