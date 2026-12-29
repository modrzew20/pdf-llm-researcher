package dm.java.it.pdfllmresearcher.service;

import dm.java.it.pdfllmresearcher.config.RagProperties;
import dm.java.it.pdfllmresearcher.dto.SearchResponse;
import dm.java.it.pdfllmresearcher.utils.SearchPromptUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Slf4j
@Service
public class RagSearchService {

    private final ChatClient chatClient;
    private final VectorStore vectorStore;
    private final RagProperties ragProperties;

    public SearchResponse search(String question, String owner, String documentId) {
        log.info("Starting RAG search");
        var filterBuilder = new FilterExpressionBuilder();
        var filter = filterBuilder.and(
            filterBuilder.eq("owner", owner),
            filterBuilder.eq("documentId", documentId)
        ).build();
        SearchRequest request = SearchRequest.builder()
            .query(question)
            .topK(ragProperties.getTopK())
            .similarityThreshold(ragProperties.getSimilarityThreshold())
            .filterExpression(filter)
            .build();
        List<Document> documents = vectorStore.similaritySearch(request);
        log.info("Retrieved RAG documents: count={}", documents.size());

        String context = documents.stream()
            .map(Document::getText)
            .collect(Collectors.joining("\n---\n"));
        if (context.length() > ragProperties.getMaxContextChars()) {
            context = context.substring(0, ragProperties.getMaxContextChars());
        }

        List<String> sources = documents.stream()
            .map(document -> String.valueOf(document.getMetadata().getOrDefault("source", "unknown")))
            .distinct()
            .toList();

        String promptData = "<question>\n" + SearchPromptUtils.escapePromptData(question) + "\n</question>\n"
            + "<context>\n" + SearchPromptUtils.escapePromptData(context) + "\n</context>";
        String answer = chatClient.prompt()
            .system(ragProperties.getRagInstructions())
            .user(promptData)
            .call()
            .content();
        log.info("Completed RAG search");
        return new SearchResponse("RAG", answer, sources);
    }
}