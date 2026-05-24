package com.deepresearch.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.deepresearch.backend.entity.Document;
import com.deepresearch.backend.entity.KnowledgeBase;
import com.deepresearch.backend.repository.DocumentMapper;
import com.deepresearch.backend.repository.KnowledgeBaseMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 知识库管理服务 - 文档上传、文本提取、分块、向量化
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeService {

    private final KnowledgeBaseMapper kbMapper;
    private final DocumentMapper docMapper;
    private final VectorSearchService vectorSearchService;
    private final EmbeddingService embeddingService;

    private static final int CHUNK_SIZE = 512;    // 每块字符数
    private static final int CHUNK_OVERLAP = 64;  // 块间重叠

    // ==================== Knowledge Base CRUD ====================

    public KnowledgeBase createKb(Long userId, String name, String description) {
        KnowledgeBase kb = new KnowledgeBase();
        kb.setName(name);
        kb.setUserId(userId);
        kb.setDescription(description);
        kb.setDocumentCount(0);
        kb.setCreatedAt(LocalDateTime.now());
        kbMapper.insert(kb);
        return kb;
    }

    public List<KnowledgeBase> listKbs(Long userId) {
        return kbMapper.selectList(
                new LambdaQueryWrapper<KnowledgeBase>()
                        .eq(KnowledgeBase::getUserId, userId)
                        .orderByDesc(KnowledgeBase::getCreatedAt));
    }

    public KnowledgeBase getKb(Long kbId) {
        return kbMapper.selectById(kbId);
    }

    public void deleteKb(Long kbId) {
        // Delete vectors from Milvus
        vectorSearchService.deleteByKbId(kbId);
        // Documents are deleted by FK cascade
        kbMapper.deleteById(kbId);
        log.info("Deleted knowledge base {}", kbId);
    }

    // ==================== Document Upload ====================

    public Document uploadDocument(Long kbId, MultipartFile file) throws Exception {
        KnowledgeBase kb = kbMapper.selectById(kbId);
        if (kb == null) {
            throw new IllegalArgumentException("知识库不存在: " + kbId);
        }

        String filename = file.getOriginalFilename();
        String fileType = getFileExtension(filename);
        long fileSize = file.getSize();

        // Extract text content
        String textContent = extractText(file, fileType);
        if (textContent.isBlank()) {
            throw new IllegalArgumentException("文档内容为空");
        }

        // Save document record
        Document doc = new Document();
        doc.setKbId(kbId);
        doc.setFilename(filename);
        doc.setFileType(fileType);
        doc.setFileSize(fileSize);
        doc.setChunkCount(0);
        doc.setUploadedAt(LocalDateTime.now());
        docMapper.insert(doc);

        // Chunk and vectorize asynchronously (simplified: synchronous here)
        try {
            int chunkCount = chunkAndIndex(doc, kbId, textContent);
            doc.setChunkCount(chunkCount);
            docMapper.updateById(doc);

            // Update kb document count
            kb.setDocumentCount(kb.getDocumentCount() + 1);
            kbMapper.updateById(kb);

            log.info("Document [{}] indexed: {} chunks", filename, chunkCount);
        } catch (Exception e) {
            log.error("Failed to index document [{}]: {}", filename, e.getMessage(), e);
            throw new RuntimeException("文档索引失败: " + e.getMessage());
        }

        return doc;
    }

    public void deleteDocument(Long docId) {
        vectorSearchService.deleteByDocId(docId);
        Document doc = docMapper.selectById(docId);
        if (doc != null) {
            KnowledgeBase kb = kbMapper.selectById(doc.getKbId());
            docMapper.deleteById(docId);
            if (kb != null && kb.getDocumentCount() > 0) {
                kb.setDocumentCount(kb.getDocumentCount() - 1);
                kbMapper.updateById(kb);
            }
        }
    }

    public List<Document> listDocuments(Long kbId) {
        return docMapper.selectList(
                new LambdaQueryWrapper<Document>()
                        .eq(Document::getKbId, kbId)
                        .orderByDesc(Document::getUploadedAt));
    }

    // ==================== Search ====================

    public List<VectorSearchService.SearchResult> search(Long kbId, String query, int topK) {
        List<Float> queryEmbedding = embeddingService.embed(query);
        if (queryEmbedding.isEmpty()) {
            return List.of();
        }
        return vectorSearchService.search(queryEmbedding, topK, kbId);
    }

    public List<VectorSearchService.ChunkInfo> getChunksByKb(Long kbId, long offset, long limit) {
        return vectorSearchService.queryChunks("kb_id == " + kbId, offset, limit);
    }

    public List<VectorSearchService.ChunkInfo> getChunksByDoc(Long docId, long offset, long limit) {
        return vectorSearchService.queryChunks("doc_id == " + docId, offset, limit);
    }

    // ==================== Text Processing ====================

    private String extractText(MultipartFile file, String fileType) throws Exception {
        return switch (fileType.toLowerCase()) {
            case "txt", "md", "csv" -> new String(file.getBytes(), StandardCharsets.UTF_8);
            case "pdf" -> extractPdfText(file);
            case "docx" -> extractDocxText(file);
            default -> throw new IllegalArgumentException("不支持的文件类型: " + fileType);
        };
    }

    private String extractPdfText(MultipartFile file) throws Exception {
        try (org.apache.pdfbox.pdmodel.PDDocument doc =
                     org.apache.pdfbox.Loader.loadPDF(file.getBytes())) {
            org.apache.pdfbox.text.PDFTextStripper stripper = new org.apache.pdfbox.text.PDFTextStripper();
            return stripper.getText(doc);
        }
    }

    private String extractDocxText(MultipartFile file) throws Exception {
        try (org.apache.poi.xwpf.usermodel.XWPFDocument doc =
                     new org.apache.poi.xwpf.usermodel.XWPFDocument(file.getInputStream())) {
            StringBuilder sb = new StringBuilder();
            for (org.apache.poi.xwpf.usermodel.XWPFParagraph para : doc.getParagraphs()) {
                String text = para.getText();
                if (text != null && !text.isBlank()) {
                    sb.append(text).append("\n");
                }
            }
            return sb.toString();
        }
    }

    private int chunkAndIndex(Document doc, long kbId, String text) {
        List<String> chunks = splitIntoChunks(text, CHUNK_SIZE, CHUNK_OVERLAP);
        if (chunks.isEmpty()) return 0;

        // Generate embeddings for all chunks
        List<List<Float>> embeddings = embeddingService.embedBatch(chunks);

        // Prepare Milvus data
        List<VectorSearchService.ChunkData> chunkDataList = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            if (i < embeddings.size() && !embeddings.get(i).isEmpty()) {
                chunkDataList.add(new VectorSearchService.ChunkData(
                        doc.getId(), kbId, i, chunks.get(i), embeddings.get(i)));
            }
        }

        if (!chunkDataList.isEmpty()) {
            vectorSearchService.insertChunks(chunkDataList);
        }

        return chunkDataList.size();
    }

    /**
     * 文本分块 - 滑动窗口方式
     */
    static List<String> splitIntoChunks(String text, int chunkSize, int overlap) {
        List<String> chunks = new ArrayList<>();
        if (text == null || text.isBlank()) return chunks;

        text = text.replaceAll("\\s+", " ").trim();
        if (text.length() <= chunkSize) {
            chunks.add(text);
            return chunks;
        }

        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());
            String chunk = text.substring(start, end);
            chunks.add(chunk.trim());
            start += chunkSize - overlap;
        }
        return chunks;
    }

    private String getFileExtension(String filename) {
        if (filename == null) return "txt";
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(dot + 1).toLowerCase() : "txt";
    }
}
