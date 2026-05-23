package com.deepresearch.backend.controller;

import com.deepresearch.backend.entity.Document;
import com.deepresearch.backend.entity.KnowledgeBase;
import com.deepresearch.backend.service.KnowledgeService;
import com.deepresearch.backend.service.VectorSearchService;
import com.deepresearch.backend.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    @PostMapping("/create")
    public Mono<ResponseEntity<Map<String, Object>>> create(
            @RequestBody Map<String, String> body,
            @RequestHeader("Authorization") String auth) {
        return Mono.fromCallable(() -> {
            Long userId = getUserId(auth);
            String name = body.get("name");
            String description = body.get("description");
            if (name == null || name.isBlank()) {
                return ResponseEntity.badRequest().body(Map.<String, Object>of("error", "名称不能为空"));
            }
            KnowledgeBase kb = knowledgeService.createKb(userId, name, description);
            return ResponseEntity.ok(Map.<String, Object>of(
                    "id", kb.getId(),
                    "name", kb.getName(),
                    "message", "创建成功"));
        });
    }

    @GetMapping("/list")
    public Mono<ResponseEntity<?>> list(@RequestHeader("Authorization") String auth) {
        return Mono.fromCallable(() -> {
            Long userId = getUserId(auth);
            List<KnowledgeBase> kbs = knowledgeService.listKbs(userId);
            return ResponseEntity.ok(kbs);
        });
    }

    @GetMapping("/{kbId}/documents")
    public Mono<ResponseEntity<?>> listDocuments(@PathVariable("kbId") Long kbId) {
        return Mono.fromCallable(() -> {
            List<Document> docs = knowledgeService.listDocuments(kbId);
            return ResponseEntity.ok(docs);
        });
    }

    @PostMapping("/upload")
    public Mono<ResponseEntity<Map<String, Object>>> upload(
            @RequestPart("file") FilePart filePart,
            @RequestPart("kbId") String kbIdStr) {
        Long kbId;
        try {
            kbId = Long.parseLong(kbIdStr);
        } catch (NumberFormatException e) {
            return Mono.just(ResponseEntity.badRequest().body(Map.of("error", "无效的知识库ID")));
        }

        return org.springframework.core.io.buffer.DataBufferUtils.join(filePart.content())
                .map(dataBuffer -> {
                    byte[] bytes = new byte[dataBuffer.readableByteCount()];
                    dataBuffer.read(bytes);
                    org.springframework.core.io.buffer.DataBufferUtils.release(dataBuffer);
                    return bytes;
                })
                .flatMap(bytes -> Mono.fromCallable(() -> {
                    try {
                        MultipartFile multipartFile = new InMemoryMultipartFile(filePart.filename(), bytes);
                        Document doc = knowledgeService.uploadDocument(kbId, multipartFile);
                        return ResponseEntity.ok(Map.<String, Object>of(
                                "id", doc.getId(),
                                "filename", doc.getFilename(),
                                "chunkCount", doc.getChunkCount(),
                                "message", "上传成功"));
                    } catch (Exception e) {
                        log.error("Upload failed: {}", e.getMessage());
                        return ResponseEntity.badRequest().body(
                                Map.<String, Object>of("error", e.getMessage()));
                    }
                }));
    }

    @DeleteMapping("/{kbId}")
    public Mono<ResponseEntity<Map<String, Object>>> delete(@PathVariable("kbId") Long kbId) {
        return Mono.fromCallable(() -> {
            knowledgeService.deleteKb(kbId);
            return ResponseEntity.ok(Map.<String, Object>of("message", "已删除"));
        });
    }

    @DeleteMapping("/document/{docId}")
    public Mono<ResponseEntity<Map<String, Object>>> deleteDocument(@PathVariable("docId") Long docId) {
        return Mono.fromCallable(() -> {
            knowledgeService.deleteDocument(docId);
            return ResponseEntity.ok(Map.<String, Object>of("message", "已删除"));
        });
    }

    @GetMapping("/search")
    public Mono<ResponseEntity<?>> search(
            @RequestParam Long kbId,
            @RequestParam String query,
            @RequestParam(defaultValue = "5") int topK) {
        return Mono.fromCallable(() -> {
            List<VectorSearchService.SearchResult> results = knowledgeService.search(kbId, query, topK);
            return ResponseEntity.ok(results);
        });
    }

    @GetMapping("/{kbId}/chunks")
    public Mono<ResponseEntity<?>> listChunks(
            @PathVariable("kbId") Long kbId,
            @RequestParam(defaultValue = "0") long offset,
            @RequestParam(defaultValue = "100") long limit) {
        return Mono.fromCallable(() -> {
            List<VectorSearchService.ChunkInfo> chunks = knowledgeService.getChunksByKb(kbId, offset, limit);
            return ResponseEntity.ok(Map.of("chunks", chunks, "count", chunks.size()));
        });
    }

    @GetMapping("/document/{docId}/chunks")
    public Mono<ResponseEntity<?>> listDocChunks(
            @PathVariable("docId") Long docId,
            @RequestParam(defaultValue = "0") long offset,
            @RequestParam(defaultValue = "100") long limit) {
        return Mono.fromCallable(() -> {
            List<VectorSearchService.ChunkInfo> chunks = knowledgeService.getChunksByDoc(docId, offset, limit);
            return ResponseEntity.ok(Map.of("chunks", chunks, "count", chunks.size()));
        });
    }

    private Long getUserId(String auth) {
        try {
            String token = auth.replace("Bearer ", "");
            return JwtUtil.getUserId(token);
        } catch (Exception e) {
            return 1L; // fallback
        }
    }

    /**
     * Simple in-memory MultipartFile wrapper for WebFlux
     */
    static class InMemoryMultipartFile implements org.springframework.web.multipart.MultipartFile {
        private final String name;
        private final byte[] bytes;

        InMemoryMultipartFile(String name, byte[] bytes) {
            this.name = name;
            this.bytes = bytes;
        }

        @Override public String getName() { return name; }
        @Override public String getOriginalFilename() { return name; }
        @Override public String getContentType() { return "application/octet-stream"; }
        @Override public boolean isEmpty() { return bytes == null || bytes.length == 0; }
        @Override public long getSize() { return bytes.length; }
        @Override public byte[] getBytes() { return bytes; }
        @Override public java.io.InputStream getInputStream() { return new java.io.ByteArrayInputStream(bytes); }
        @Override public void transferTo(java.io.File dest) throws java.io.IOException {
            java.nio.file.Files.write(dest.toPath(), bytes);
        }
    }
}
