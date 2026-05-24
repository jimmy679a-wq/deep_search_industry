package com.deepresearch.backend.service;

import io.milvus.client.MilvusClient;
import io.milvus.grpc.*;
import io.milvus.param.*;
import io.milvus.param.collection.*;
import io.milvus.param.dml.DeleteParam;
import io.milvus.param.dml.InsertParam;
import io.milvus.param.dml.QueryParam;
import io.milvus.param.dml.SearchParam;
import io.milvus.param.index.CreateIndexParam;
import io.milvus.response.QueryResultsWrapper;
import io.milvus.response.SearchResultsWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class VectorSearchService {

    private static final String COLLECTION_NAME = "knowledge_chunks";
    private static final int DIMENSION = 768;
    private static final int NLIST = 128;

    private final MilvusClient milvusClient;
    private volatile boolean collectionReady = false;

    public VectorSearchService(MilvusClient milvusClient) {
        this.milvusClient = milvusClient;
    }

    private boolean isAvailable() {
        return milvusClient != null;
    }

    public synchronized void ensureCollection() {
        if (collectionReady || !isAvailable()) return;

        try {
            R<Boolean> hasR = milvusClient.hasCollection(
                    HasCollectionParam.newBuilder().withCollectionName(COLLECTION_NAME).build());
            if (!hasR.getData()) {
                // Create collection
                List<FieldType> fields = new ArrayList<>();
                fields.add(FieldType.newBuilder()
                        .withName("id").withDataType(DataType.Int64)
                        .withPrimaryKey(true).withAutoID(true).build());
                fields.add(FieldType.newBuilder()
                        .withName("doc_id").withDataType(DataType.Int64).build());
                fields.add(FieldType.newBuilder()
                        .withName("kb_id").withDataType(DataType.Int64).build());
                fields.add(FieldType.newBuilder()
                        .withName("chunk_index").withDataType(DataType.Int32).build());
                fields.add(FieldType.newBuilder()
                        .withName("text").withDataType(DataType.VarChar)
                        .withMaxLength(4096).build());
                fields.add(FieldType.newBuilder()
                        .withName("embedding").withDataType(DataType.FloatVector)
                        .withDimension(DIMENSION).build());

                R<RpcStatus> createR = milvusClient.createCollection(
                        CreateCollectionParam.newBuilder()
                                .withCollectionName(COLLECTION_NAME)
                                .withFieldTypes(fields).build());
                log.info("Created collection [{}]: {}", COLLECTION_NAME, createR.getMessage());
            }

            // Ensure index exists (idempotent)
            try {
                R<RpcStatus> indexR = milvusClient.createIndex(
                        CreateIndexParam.newBuilder()
                                .withCollectionName(COLLECTION_NAME)
                                .withFieldName("embedding")
                                .withIndexType(IndexType.IVF_FLAT)
                                .withMetricType(MetricType.COSINE)
                                .withExtraParam("{\"nlist\":" + NLIST + "}")
                                .build());
                log.info("Index ready: {}", indexR.getMessage());
            } catch (Exception e) {
                log.debug("Index may already exist: {}", e.getMessage());
            }

            // Load collection into memory
            milvusClient.loadCollection(
                    LoadCollectionParam.newBuilder()
                            .withCollectionName(COLLECTION_NAME)
                            .withSyncLoad(true)
                            .withSyncLoadWaitingTimeout(30L)
                            .build());
            log.info("Loaded collection [{}]", COLLECTION_NAME);

            collectionReady = true;
        } catch (Exception e) {
            log.error("Failed to ensure collection: {}", e.getMessage(), e);
        }
    }

    public void insertChunks(List<ChunkData> chunks) {
        if (!isAvailable()) { log.warn("Milvus not available, skipping insert"); return; }
        ensureCollection();

        List<Long> docIds = new ArrayList<>();
        List<Long> kbIds = new ArrayList<>();
        List<Integer> chunkIndices = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        List<List<Float>> embeddings = new ArrayList<>();

        for (ChunkData chunk : chunks) {
            docIds.add(chunk.docId);
            kbIds.add(chunk.kbId);
            chunkIndices.add(chunk.chunkIndex);
            texts.add(chunk.text.substring(0, Math.min(chunk.text.length(), 4096)));
            embeddings.add(chunk.embedding);
        }

        List<InsertParam.Field> fields = new ArrayList<>();
        fields.add(new InsertParam.Field("doc_id", docIds));
        fields.add(new InsertParam.Field("kb_id", kbIds));
        fields.add(new InsertParam.Field("chunk_index", chunkIndices));
        fields.add(new InsertParam.Field("text", texts));
        fields.add(new InsertParam.Field("embedding", embeddings));

        try {
            R<MutationResult> result = milvusClient.insert(
                    InsertParam.newBuilder()
                            .withCollectionName(COLLECTION_NAME)
                            .withFields(fields).build());
            log.info("Inserted {} chunks", chunks.size());

            milvusClient.flush(FlushParam.newBuilder()
                    .withCollectionNames(List.of(COLLECTION_NAME)).build());
        } catch (Exception e) {
            log.error("Insert failed: {}", e.getMessage(), e);
        }
    }

    public List<SearchResult> search(List<Float> queryVector, int topK, Long kbId) {
        if (!isAvailable()) { log.warn("Milvus not available, returning empty results"); return List.of(); }
        ensureCollection();

        try {
            SearchParam.Builder builder = SearchParam.newBuilder()
                    .withCollectionName(COLLECTION_NAME)
                    .withVectors(List.of(queryVector))
                    .withVectorFieldName("embedding")
                    .withTopK(topK)
                    .withMetricType(MetricType.COSINE)
                    .withParams("{\"nprobe\":16}")
                    .withOutFields(List.of("id", "doc_id", "kb_id", "text"));

            if (kbId != null) {
                builder.withExpr("kb_id == " + kbId);
            }

            R<SearchResults> searchR = milvusClient.search(builder.build());
            if (searchR.getStatus() != R.Status.Success.getCode()) {
                log.error("Search failed: {}", searchR.getMessage());
                return List.of();
            }

            SearchResultsWrapper wrapper = new SearchResultsWrapper(searchR.getData().getResults());
            List<SearchResult> results = new ArrayList<>();

            for (SearchResultsWrapper.IDScore hit : wrapper.getIDScore(0)) {
                SearchResult sr = new SearchResult();
                sr.id = hit.getLongID();
                sr.score = hit.getScore();
                sr.text = hit.get("text") != null ? String.valueOf(hit.get("text")) : "";
                sr.docId = hit.get("doc_id") != null ? ((Number) hit.get("doc_id")).longValue() : 0;
                sr.kbId = hit.get("kb_id") != null ? ((Number) hit.get("kb_id")).longValue() : 0;
                results.add(sr);
            }
            return results;

        } catch (Exception e) {
            log.error("Search failed: {}", e.getMessage(), e);
            return List.of();
        }
    }

    public void deleteByKbId(Long kbId) {
        if (!isAvailable()) return;
        ensureCollection();
        try {
            milvusClient.delete(DeleteParam.newBuilder()
                    .withCollectionName(COLLECTION_NAME)
                    .withExpr("kb_id == " + kbId).build());
            log.info("Deleted vectors for kb_id={}", kbId);
        } catch (Exception e) {
            log.error("Delete failed for kb_id={}: {}", kbId, e.getMessage());
        }
    }

    public void deleteByDocId(Long docId) {
        if (!isAvailable()) return;
        ensureCollection();
        try {
            milvusClient.delete(DeleteParam.newBuilder()
                    .withCollectionName(COLLECTION_NAME)
                    .withExpr("doc_id == " + docId).build());
            log.info("Deleted vectors for doc_id={}", docId);
        } catch (Exception e) {
            log.error("Delete failed for doc_id={}: {}", docId, e.getMessage());
        }
    }

    public List<ChunkInfo> queryChunks(String expr, long offset, long limit) {
        if (!isAvailable()) return List.of();
        ensureCollection();
        try {
            QueryParam param = QueryParam.newBuilder()
                    .withCollectionName(COLLECTION_NAME)
                    .withExpr(expr)
                    .addOutField("id")
                    .addOutField("doc_id")
                    .addOutField("kb_id")
                    .addOutField("chunk_index")
                    .addOutField("text")
                    .withOffset(offset)
                    .withLimit(limit)
                    .build();

            R<QueryResults> queryR = milvusClient.query(param);
            if (queryR.getStatus() != R.Status.Success.getCode()) {
                log.error("Query chunks failed: {}", queryR.getMessage());
                return List.of();
            }

            QueryResultsWrapper wrapper = new QueryResultsWrapper(queryR.getData());
            List<ChunkInfo> results = new ArrayList<>();
            for (QueryResultsWrapper.RowRecord row : wrapper.getRowRecords()) {
                ChunkInfo ci = new ChunkInfo();
                ci.id = row.get("id") != null ? ((Number) row.get("id")).longValue() : 0;
                ci.docId = row.get("doc_id") != null ? ((Number) row.get("doc_id")).longValue() : 0;
                ci.kbId = row.get("kb_id") != null ? ((Number) row.get("kb_id")).longValue() : 0;
                ci.chunkIndex = row.get("chunk_index") != null ? ((Number) row.get("chunk_index")).intValue() : 0;
                Object textObj = row.get("text");
                log.info("Chunk text type: {}, value preview: {}",
                        textObj != null ? textObj.getClass().getName() : "null",
                        textObj != null ? String.valueOf(textObj).substring(0, Math.min(50, String.valueOf(textObj).length())) : "null");
                ci.text = textObj != null ? String.valueOf(textObj) : "";
                results.add(ci);
            }
            return results;
        } catch (Exception e) {
            log.error("Query chunks failed: {}", e.getMessage(), e);
            return List.of();
        }
    }

    public static class ChunkData {
        public long docId;
        public long kbId;
        public int chunkIndex;
        public String text;
        public List<Float> embedding;

        public ChunkData(long docId, long kbId, int chunkIndex, String text, List<Float> embedding) {
            this.docId = docId;
            this.kbId = kbId;
            this.chunkIndex = chunkIndex;
            this.text = text;
            this.embedding = embedding;
        }
    }

    public static class SearchResult {
        public long id;
        public String text;
        public long docId;
        public long kbId;
        public float score;
    }

    public static class ChunkInfo {
        public long id;
        public long docId;
        public long kbId;
        public int chunkIndex;
        public String text;
    }
}
