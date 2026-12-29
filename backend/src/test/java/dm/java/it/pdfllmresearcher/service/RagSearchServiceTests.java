package dm.java.it.pdfllmresearcher.service;

import dm.java.it.pdfllmresearcher.config.RagProperties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RagSearchServiceTests {

    @Test
    void searchesWithinTheRequestedOwnerAndDocumentAndReturnsDistinctSources() {
        var vectorStore = mock(VectorStore.class);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(
            new Document("first fragment", Map.of("source", "manual.pdf")),
            new Document("second fragment", Map.of("source", "manual.pdf")),
            new Document("third fragment", Map.of())
        ));
        var chatClient = chatClient("rag answer");
        var properties = ragProperties(4, 0.65, 100);
        properties.setRagInstructions("Configured RAG instructions");
        var service = new RagSearchService(chatClient, vectorStore, properties);

        var response = service.search("question", "local", "document-123");

        assertEquals("RAG", response.mode());
        assertEquals("rag answer", response.answer());
        assertEquals(List.of("manual.pdf", "unknown"), response.sources());
        verify(chatClient.prompt()).system("Configured RAG instructions");

        var request = ArgumentCaptor.forClass(SearchRequest.class);
        verify(vectorStore).similaritySearch(request.capture());
        assertEquals("question", request.getValue().getQuery());
        assertEquals(4, request.getValue().getTopK());
        assertEquals(0.65, request.getValue().getSimilarityThreshold());
        assertNotNull(request.getValue().getFilterExpression());
        var filter = request.getValue().getFilterExpression().toString();
        assertTrue(filter.contains("owner"));
        assertTrue(filter.contains("local"));
        assertTrue(filter.contains("documentId"));
        assertTrue(filter.contains("document-123"));
    }

    @Test
    void truncatesAndEscapesRetrievedContextBeforeSendingItToTheModel() {
        var vectorStore = mock(VectorStore.class);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(
            new Document("A <B>&", Map.of("source", "manual.pdf")),
            new Document("123456789", Map.of("source", "manual.pdf"))
        ));
        var chatClient = chatClient("rag answer");
        var properties = ragProperties(4, 0.5, 10);
        properties.setRagInstructions("RAG instructions");
        var service = new RagSearchService(chatClient, vectorStore, properties);

        var response = service.search("<ask>&", "local", "document-123");

        assertEquals(List.of("manual.pdf"), response.sources());
        var prompt = ArgumentCaptor.forClass(String.class);
        verify(chatClient.prompt().system("RAG instructions"), times(2)).user(prompt.capture());
        assertEquals("<question>\n&lt;ask&gt;&amp;\n</question>\n"
            + "<context>\nA &lt;B&gt;&amp;\n---\n</context>", prompt.getAllValues().getLast());
    }

    @Test
    void sendsAnEmptyContextAndNoSourcesWhenNoDocumentsMatch() {
        var vectorStore = mock(VectorStore.class);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());
        var chatClient = chatClient("no matching content");
        var properties = ragProperties(4, 0.5, 100);
        properties.setRagInstructions("RAG instructions");
        var service = new RagSearchService(chatClient, vectorStore, properties);

        var response = service.search("question", "local", "document-123");

        assertEquals(List.of(), response.sources());
        assertEquals("no matching content", response.answer());
        var prompt = ArgumentCaptor.forClass(String.class);
        verify(chatClient.prompt().system("RAG instructions"), times(2)).user(prompt.capture());
        assertTrue(prompt.getAllValues().getLast().contains("<context>\n\n</context>"));
    }

    private ChatClient chatClient(String answer) {
        var chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        when(chatClient.prompt().system(anyString()).user(anyString()).call().content()).thenReturn(answer);
        return chatClient;
    }

    private RagProperties ragProperties(int topK, double similarityThreshold, int maxContextChars) {
        var properties = new RagProperties();
        properties.setTopK(topK);
        properties.setSimilarityThreshold(similarityThreshold);
        properties.setMaxContextChars(maxContextChars);
        return properties;
    }
}