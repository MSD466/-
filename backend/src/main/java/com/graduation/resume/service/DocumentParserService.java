package com.graduation.resume.service;

import com.graduation.resume.common.BusinessException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * 文档文本提取服务：基于 Apache PDFBox（PDF）与 Apache POI（Word .doc/.docx）
 */
@Service
public class DocumentParserService {

    public String detectFileType(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "TEXT";
        }
        String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toUpperCase(Locale.ROOT);
        return switch (ext) {
            case "PDF" -> "PDF";
            case "DOCX" -> "DOCX";
            case "DOC" -> "DOC";
            case "TXT", "MD" -> "TEXT";
            default -> throw new BusinessException("不支持的文件格式: " + ext + "（仅支持 PDF / DOCX / DOC / TXT）");
        };
    }

    public String extractText(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }
        String fileType = detectFileType(file.getOriginalFilename());
        try (InputStream is = file.getInputStream()) {
            String raw = switch (fileType) {
                case "PDF" -> extractPdf(is);
                case "DOCX" -> extractDocx(is);
                case "DOC" -> extractDoc(is);
                default -> new String(is.readAllBytes(), StandardCharsets.UTF_8);
            };
            return normalizeWhitespace(raw);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("文档解析失败(" + file.getOriginalFilename() + "): " + e.getMessage());
        }
    }

    private String extractPdf(InputStream is) throws IOException {
        try (PDDocument document = PDDocument.load(is)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        }
    }

    private String extractDocx(InputStream is) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(is);
             XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
            return extractor.getText();
        }
    }

    private String extractDoc(InputStream is) throws IOException {
        try (HWPFDocument doc = new HWPFDocument(is);
             WordExtractor extractor = new WordExtractor(doc)) {
            return extractor.getText();
        }
    }

    private String normalizeWhitespace(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\r\n", "\n")
                .replace('\r', '\n')
                .replaceAll("[ \\t\\x0B\\f]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }
}
