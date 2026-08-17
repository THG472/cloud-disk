package com.clouddisk.service;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.converter.WordToHtmlConverter;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.stereotype.Service;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.*;

/**
 * Convert Office documents (Word/Excel) to HTML for inline preview
 */
@Service
public class PreviewService {

    private static final String HTML_HEAD = "<!DOCTYPE html><html><head><meta charset='UTF-8'>" +
            "<style>body{font-family:'Microsoft YaHei',sans-serif;padding:20px;line-height:1.8;} " +
            "table{border-collapse:collapse;width:100%;} " +
            "td,th{border:1px solid #ddd;padding:8px;text-align:left;} " +
            "th{background:#f5f5f5;} " +
            "img{max-width:100%;}</style></head><body>";

    private static final String HTML_FOOT = "</body></html>";

    /**
     * Convert a Word or Excel file to HTML
     */
    public String convertToHtml(String filePath) throws Exception {
        String ext = getExt(filePath);
        if (ext == null) return "<p>无法识别文件类型</p>";

        switch (ext) {
            case "docx": return convertDocxToHtml(filePath);
            case "doc":  return convertDocToHtml(filePath);
            case "xlsx": return convertXlsxToHtml(filePath);
            case "xls":  return convertXlsToHtml(filePath);
            default:     return "<p>不支持的文件格式</p>";
        }
    }

    /**
     * Convert .docx (OOXML) to HTML using manual paragraph iteration
     */
    private String convertDocxToHtml(String filePath) throws Exception {
        StringBuilder html = new StringBuilder(HTML_HEAD);
        try (FileInputStream fis = new FileInputStream(filePath)) {
            XWPFDocument doc = new XWPFDocument(fis);

            // Process paragraphs
            for (IBodyElement element : doc.getBodyElements()) {
                if (element instanceof XWPFParagraph) {
                    XWPFParagraph para = (XWPFParagraph) element;
                    String style = para.getStyle();
                    String text = getParagraphHtml(para);

                    if (text.trim().isEmpty() &&
                        element.getElementType() != null &&
                        element.getElementType().name().contains("TABLE")) {
                        continue;
                    }

                    if (text.trim().isEmpty()) {
                        html.append("<br/>");
                    } else if (style != null && style.toLowerCase().contains("heading")) {
                        html.append("<h3>").append(text).append("</h3>");
                    } else {
                        html.append("<p>").append(text).append("</p>");
                    }
                } else if (element instanceof XWPFTable) {
                    XWPFTable table = (XWPFTable) element;
                    html.append("<table>");
                    for (XWPFTableRow row : table.getRows()) {
                        html.append("<tr>");
                        for (XWPFTableCell cell : row.getTableCells()) {
                            String cellText = getCellText(cell);
                            html.append("<td>").append(cellText).append("</td>");
                        }
                        html.append("</tr>");
                    }
                    html.append("</table>");
                }
            }
        }
        html.append(HTML_FOOT);
        return html.toString();
    }

    private String getParagraphHtml(XWPFParagraph para) {
        StringBuilder sb = new StringBuilder();
        for (XWPFRun run : para.getRuns()) {
            String text = escapeHtml(run.text());
            if (text.isEmpty()) continue;
            if (run.isBold()) sb.append("<b>");
            if (run.isItalic()) sb.append("<i>");
            if (run.isStrikeThrough()) sb.append("<s>");
            if (run.getColor() != null && !run.getColor().equals("000000")) {
                sb.append("<span style='color:#").append(run.getColor()).append("'>");
            }
            sb.append(text);
            if (run.getColor() != null && !run.getColor().equals("000000")) sb.append("</span>");
            if (run.isStrikeThrough()) sb.append("</s>");
            if (run.isItalic()) sb.append("</i>");
            if (run.isBold()) sb.append("</b>");
        }
        return sb.toString();
    }

    private String getCellText(XWPFTableCell cell) {
        StringBuilder sb = new StringBuilder();
        for (XWPFParagraph para : cell.getParagraphs()) {
            if (sb.length() > 0) sb.append("<br/>");
            sb.append(getParagraphHtml(para));
        }
        return sb.toString();
    }

    /**
     * Convert .doc (binary) to HTML using poi-scratchpad
     */
    private String convertDocToHtml(String filePath) throws Exception {
        try (FileInputStream fis = new FileInputStream(filePath)) {
            HWPFDocument document = new HWPFDocument(fis);
            WordToHtmlConverter converter = new WordToHtmlConverter(
                    DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument());

            converter.processDocument(document);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Transformer transformer = TransformerFactory.newInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.transform(new DOMSource(converter.getDocument()), new StreamResult(out));
            return HTML_HEAD + out.toString("UTF-8") + HTML_FOOT;
        }
    }

    /**
     * Convert .xlsx (OOXML) to HTML table
     */
    private String convertXlsxToHtml(String filePath) throws Exception {
        try (FileInputStream fis = new FileInputStream(filePath)) {
            return workbookToHtml(new XSSFWorkbook(fis));
        }
    }

    /**
     * Convert .xls (binary) to HTML table
     */
    private String convertXlsToHtml(String filePath) throws Exception {
        try (FileInputStream fis = new FileInputStream(filePath)) {
            return workbookToHtml(new HSSFWorkbook(fis));
        }
    }

    /**
     * Convert Excel workbook to HTML table
     */
    private String workbookToHtml(Workbook workbook) {
        StringBuilder html = new StringBuilder(HTML_HEAD);
        int sheetCount = workbook.getNumberOfSheets();

        for (int i = 0; i < sheetCount; i++) {
            Sheet sheet = workbook.getSheetAt(i);
            if (sheetCount > 1) {
                html.append("<h3>").append(escapeHtml(sheet.getSheetName())).append("</h3>");
            }
            html.append("<table>");

            for (Row row : sheet) {
                html.append("<tr>");
                int lastCol = row.getLastCellNum();
                for (int c = 0; c < lastCol; c++) {
                    Cell cell = row.getCell(c);
                    String cellValue = getCellValue(cell);
                    String tag = (row.getRowNum() == 0) ? "th" : "td";
                    html.append("<").append(tag).append(">")
                        .append(escapeHtml(cellValue))
                        .append("</").append(tag).append(">");
                }
                html.append("</tr>");
            }

            html.append("</table>");
        }
        try { workbook.close(); } catch (IOException ignored) {}

        html.append(HTML_FOOT);
        return html.toString();
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING:  return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getLocalDateTimeCellValue().toString();
                }
                double val = cell.getNumericCellValue();
                if (val == Math.floor(val) && !Double.isInfinite(val)) {
                    return String.valueOf((long) val);
                }
                return String.valueOf(val);
            case BOOLEAN: return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                try { return String.valueOf(cell.getNumericCellValue()); }
                catch (Exception e) { return cell.getStringCellValue(); }
            default: return "";
        }
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }

    private String getExt(String filePath) {
        if (filePath == null) return null;
        int dot = filePath.lastIndexOf('.');
        if (dot < 0) return null;
        return filePath.substring(dot + 1).toLowerCase();
    }
}
