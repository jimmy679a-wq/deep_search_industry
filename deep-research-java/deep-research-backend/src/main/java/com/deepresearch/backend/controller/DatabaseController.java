package com.deepresearch.backend.controller;

import com.deepresearch.backend.service.DatabaseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/database")
@RequiredArgsConstructor
public class DatabaseController {

    private final DatabaseService databaseService;

    @GetMapping("/tables")
    public Mono<ResponseEntity<?>> listTables() {
        return Mono.fromCallable(() -> {
            try {
                return ResponseEntity.ok(Map.of("tables", databaseService.listTables()));
            } catch (Exception e) {
                log.error("List tables failed: {}", e.getMessage());
                return ResponseEntity.internalServerError().body(Map.<String, Object>of("error", e.getMessage()));
            }
        });
    }

    @GetMapping("/schema/{tableName}")
    public Mono<ResponseEntity<?>> getSchema(@PathVariable("tableName") String tableName) {
        return Mono.fromCallable(() -> {
            try {
                return ResponseEntity.ok(Map.of(
                        "tableName", tableName,
                        "columns", databaseService.getTableSchema(tableName)));
            } catch (Exception e) {
                log.error("Get schema failed: {}", e.getMessage());
                return ResponseEntity.internalServerError().body(Map.<String, Object>of("error", e.getMessage()));
            }
        });
    }

    @PostMapping("/query")
    public Mono<ResponseEntity<?>> query(@RequestBody Map<String, String> body) {
        return Mono.fromCallable(() -> {
            try {
                String question = body.get("question");
                if (question == null || question.isBlank()) {
                    return ResponseEntity.badRequest().body(Map.<String, Object>of("error", "问题不能为空"));
                }
                Map<String, Object> result = databaseService.executeNaturalLanguage(question);
                return ResponseEntity.ok(result);
            } catch (Exception e) {
                log.error("Query failed: {}", e.getMessage());
                return ResponseEntity.internalServerError().body(Map.<String, Object>of("error", e.getMessage()));
            }
        });
    }
}
