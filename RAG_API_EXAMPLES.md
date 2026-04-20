# RAG 知识库 API 使用示例

## 一、API 接口说明

### 1. 上传文档

**接口**: `POST /api/knowledge/documents/upload`

**请求**:
```bash
curl -X POST http://localhost:8080/api/knowledge/documents/upload \
  -F "file=@document.pdf"
```

**响应**:
```json
{
  "documentId": "550e8400-e29b-41d4-a716-446655440000",
  "filename": "document.pdf",
  "message": "文档上传成功"
}
```

### 2. 语义检索

**接口**: `POST /api/knowledge/search`

**请求**:
```bash
curl -X POST http://localhost:8080/api/knowledge/search \
  -H "Content-Type: application/json" \
  -d '{
    "query": "什么是RAG？",
    "topK": 5
  }'
```

**响应**:
```json
{
  "query": "什么是RAG？",
  "totalCount": 5,
  "results": [
    {
      "id": "doc1_chunk_0",
      "documentId": "doc1",
      "content": "RAG（Retrieval-Augmented Generation）是一种结合检索和生成的AI技术...",
      "relevanceScore": 0.95,
      "metadata": {
        "documentTitle": "AI技术介绍",
        "documentType": "PDF",
        "pageNumber": 1
      }
    }
  ]
}
```

### 3. 删除文档

**接口**: `DELETE /api/knowledge/documents/{documentId}`

**请求**:
```bash
curl -X DELETE http://localhost:8080/api/knowledge/documents/550e8400-e29b-41d4-a716-446655440000
```

### 4. 获取统计信息

**接口**: `GET /api/knowledge/stats`

**请求**:
```bash
curl http://localhost:8080/api/knowledge/stats
```

**响应**:
```json
{
  "documentCount": 100,
  "chunkCount": 5000
}
```

## 二、Java 客户端示例

```java
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

public class KnowledgeBaseClient {

    private final RestTemplate restTemplate = new RestTemplate();
    private final String baseUrl = "http://localhost:8080/api/knowledge";

    // 上传文档
    public String uploadDocument(String filePath) {
        String url = baseUrl + "/documents/upload";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new FileSystemResource(filePath));

        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

        ResponseEntity<UploadResponse> response = restTemplate.postForEntity(
            url,
            requestEntity,
            UploadResponse.class
        );

        return response.getBody().getDocumentId();
    }

    // 检索
    public List<DocumentChunk> search(String query, int topK) {
        String url = baseUrl + "/search";

        SearchRequest request = new SearchRequest();
        request.setQuery(query);
        request.setTopK(topK);

        ResponseEntity<SearchResponse> response = restTemplate.postForEntity(
            url,
            request,
            SearchResponse.class
        );

        return response.getBody().getResults();
    }

    // 删除文档
    public void deleteDocument(String documentId) {
        String url = baseUrl + "/documents/" + documentId;
        restTemplate.delete(url);
    }
}
```

## 三、Python 客户端示例

```python
import requests

class KnowledgeBaseClient:
    def __init__(self, base_url="http://localhost:8080/api/knowledge"):
        self.base_url = base_url

    def upload_document(self, file_path):
        """上传文档"""
        url = f"{self.base_url}/documents/upload"

        with open(file_path, 'rb') as f:
            files = {'file': f}
            response = requests.post(url, files=files)

        response.raise_for_status()
        return response.json()['documentId']

    def search(self, query, top_k=5):
        """语义检索"""
        url = f"{self.base_url}/search"

        payload = {
            'query': query,
            'topK': top_k
        }

        response = requests.post(url, json=payload)
        response.raise_for_status()
        return response.json()['results']

    def delete_document(self, document_id):
        """删除文档"""
        url = f"{self.base_url}/documents/{document_id}"
        response = requests.delete(url)
        response.raise_for_status()

    def get_stats(self):
        """获取统计信息"""
        url = f"{self.base_url}/stats"
        response = requests.get(url)
        response.raise_for_status()
        return response.json()

# 使用示例
if __name__ == "__main__":
    client = KnowledgeBaseClient()

    # 上传文档
    doc_id = client.upload_document("document.pdf")
    print(f"文档上传成功: {doc_id}")

    # 检索
    results = client.search("什么是RAG？", top_k=5)
    for result in results:
        print(f"相似度: {result['relevanceScore']:.2f}")
        print(f"内容: {result['content'][:100]}...")
        print()

    # 获取统计
    stats = client.get_stats()
    print(f"文档数: {stats['documentCount']}, 分块数: {stats['chunkCount']}")
```

## 四、集成到 Agent 的示例

```java
@Service
public class RagAgentTool implements Tool {

    @Autowired
    private KnowledgeBaseApplicationService knowledgeBaseService;

    @Override
    public String getName() {
        return "knowledge_search";
    }

    @Override
    public String getDescription() {
        return "从知识库中检索相关信息";
    }

    @Override
    public ToolDefinition getDefinition() {
        return ToolDefinition.builder()
            .name(getName())
            .description(getDescription())
            .parameters(Map.of(
                "query", Map.of(
                    "type", "string",
                    "description", "检索查询"
                ),
                "topK", Map.of(
                    "type", "integer",
                    "description", "返回结果数量",
                    "default", 5
                )
            ))
            .build();
    }

    @Override
    public String execute(ToolCall toolCall) {
        String query = (String) toolCall.getArguments().get("query");
        Integer topK = (Integer) toolCall.getArguments().getOrDefault("topK", 5);

        List<DocumentChunk> results = knowledgeBaseService.search(query, topK);

        // 格式化结果
        StringBuilder response = new StringBuilder();
        response.append("找到 ").append(results.size()).append(" 个相关结果：\n\n");

        for (int i = 0; i < results.size(); i++) {
            DocumentChunk chunk = results.get(i);
            response.append(i + 1).append(". ")
                .append("(相似度: ").append(String.format("%.2f", chunk.getRelevanceScore())).append(")\n")
                .append(chunk.getContent()).append("\n")
                .append("来源: ").append(chunk.getMetadata().get("documentTitle")).append("\n\n");
        }

        return response.toString();
    }
}
```

## 五、完整使用流程示例

```java
@SpringBootTest
public class KnowledgeBaseUsageExample {

    @Autowired
    private KnowledgeBaseApplicationService knowledgeBaseService;

    @Test
    public void completeWorkflow() throws Exception {
        // 1. 准备测试文档
        MockMultipartFile file = new MockMultipartFile(
            "file",
            "test.txt",
            "text/plain",
            "RAG是一种结合检索和生成的AI技术。它先从知识库检索相关信息，然后基于检索结果生成回答。".getBytes()
        );

        // 2. 上传文档
        String documentId = knowledgeBaseService.uploadDocument(file);
        System.out.println("文档ID: " + documentId);

        // 3. 等待处理完成（实际应用中可能需要轮询或使用回调）
        Thread.sleep(2000);

        // 4. 执行检索
        List<DocumentChunk> results = knowledgeBaseService.search("什么是RAG", 3);

        // 5. 打印结果
        System.out.println("\n检索结果:");
        for (DocumentChunk chunk : results) {
            System.out.println("相似度: " + chunk.getRelevanceScore());
            System.out.println("内容: " + chunk.getContent());
            System.out.println("---");
        }

        // 6. 获取统计信息
        var stats = knowledgeBaseService.getStats();
        System.out.println("\n统计信息:");
        System.out.println("文档数: " + stats.documentCount());
        System.out.println("分块数: " + stats.chunkCount());

        // 7. 清理（可选）
        knowledgeBaseService.deleteDocument(documentId);
    }
}
```

## 六、批量导入示例

```java
public class BatchImportExample {

    public void batchImportDocuments(List<String> filePaths) {
        ExecutorService executor = Executors.newFixedThreadPool(5);

        List<CompletableFuture<String>> futures = filePaths.stream()
            .map(filePath -> CompletableFuture.supplyAsync(() -> {
                try {
                    File file = new File(filePath);
                    FileInputStream input = new FileInputStream(file);
                    MockMultipartFile multipartFile = new MockMultipartFile(
                        "file",
                        file.getName(),
                        Files.probeContentType(file.toPath()),
                        input
                    );

                    String documentId = knowledgeBaseService.uploadDocument(multipartFile);
                    System.out.println("导入成功: " + file.getName() + " -> " + documentId);
                    return documentId;

                } catch (Exception e) {
                    System.err.println("导入失败: " + filePath + " - " + e.getMessage());
                    return null;
                }
            }, executor))
            .collect(Collectors.toList());

        // 等待所有任务完成
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        executor.shutdown();

        // 统计结果
        long successCount = futures.stream()
            .map(CompletableFuture::join)
            .filter(Objects::nonNull)
            .count();

        System.out.println("\n批量导入完成:");
        System.out.println("总数: " + filePaths.size());
        System.out.println("成功: " + successCount);
        System.out.println("失败: " + (filePaths.size() - successCount));
    }
}
```

## 七、高级检索示例

```java
public class AdvancedSearchExample {

    // 带元数据过滤的检索
    public List<DocumentChunk> searchWithFilter(String query) {
        SearchQuery searchQuery = new SearchQuery();
        searchQuery.setQuery(query);
        searchQuery.setTopK(10);

        // 添加过滤条件
        Map<String, Object> filters = new HashMap<>();
        filters.put("documentType", "PDF");
        filters.put("language", "zh-CN");
        searchQuery.setFilters(filters);

        return knowledgeBaseService.search(searchQuery);
    }

    // 混合检索（向量 + 关键词）
    public List<DocumentChunk> hybridSearch(String query) {
        // 向量检索
        List<DocumentChunk> vectorResults = knowledgeBaseService.search(query, 20);

        // 关键词检索（简化示例）
        List<DocumentChunk> keywordResults = keywordSearch(query, 20);

        // 结果融合
        return fuseResults(vectorResults, keywordResults, 10);
    }

    // 多轮对话检索
    public List<DocumentChunk> conversationalSearch(
        String currentQuery,
        List<String> historyQueries
    ) {
        // 结合历史查询构建上下文
        String contextualQuery = buildContextualQuery(currentQuery, historyQueries);

        return knowledgeBaseService.search(contextualQuery, 5);
    }
}
```

## 八、监控和日志示例

```java
@Aspect
@Component
public class KnowledgeBaseMonitor {

    @Around("execution(* com.agent.application.service.KnowledgeBaseApplicationService.search(..))")
    public Object monitorSearch(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();

        try {
            Object result = joinPoint.proceed();

            long duration = System.currentTimeMillis() - startTime;
            log.info("检索完成: 耗时={}ms, 结果数={}",
                duration,
                ((List<?>) result).size()
            );

            return result;

        } catch (Exception e) {
            log.error("检索失败", e);
            throw e;
        }
    }

    @Around("execution(* com.agent.application.service.KnowledgeBaseApplicationService.uploadDocument(..))")
    public Object monitorUpload(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();

        try {
            Object result = joinPoint.proceed();

            long duration = System.currentTimeMillis() - startTime;
            log.info("文档导入完成: 耗时=ms, documentId={}", duration, result);

            return result;

        } catch (Exception e) {
            log.error("文档导入失败", e);
            throw e;
        }
    }
}
```
