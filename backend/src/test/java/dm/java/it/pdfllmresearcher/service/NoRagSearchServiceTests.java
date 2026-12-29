package dm.java.it.pdfllmresearcher.service;

import dm.java.it.pdfllmresearcher.config.RagProperties;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class NoRagSearchServiceTests {

    @Test
    void sendsEscapedQuestionAndPdfTextUsingConfiguredInstructions() {
        var chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        when(chatClient.prompt().system(anyString()).user(anyString()).call().content()).thenReturn("model answer");
        var properties = ragProperties(100);
        properties.setDirectPdfInstructions("Configured direct PDF instructions");
        var service = new NoRagSearchService(chatClient, properties);

        var response = service.search("What <topic> & why?", "PDF <instructions> & content", "manual.pdf");

        assertEquals("NO_RAG", response.mode());
        assertEquals("model answer", response.answer());
        assertEquals(java.util.List.of("manual.pdf"), response.sources());
        verify(chatClient.prompt()).system("Configured direct PDF instructions");
        var prompt = ArgumentCaptor.forClass(String.class);
        verify(chatClient.prompt().system("Configured direct PDF instructions"), times(2)).user(prompt.capture());
        assertEquals("<question>\nWhat &lt;topic&gt; &amp; why?\n</question>\n"
            + "<pdf>\nPDF &lt;instructions&gt; &amp; content\n</pdf>", prompt.getAllValues().getLast());
    }

    @Test
    void rejectsPdfTextAboveTheConfiguredLimitBeforeCallingTheModel() {
        var chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        var service = new NoRagSearchService(chatClient, ragProperties(4));

        assertThrows(IllegalArgumentException.class,
            () -> service.search("question", "12345", "manual.pdf"));

        verifyNoInteractions(chatClient);
    }

    private RagProperties ragProperties(int maxDirectPdfChars) {
        var properties = new RagProperties();
        properties.setMaxDirectPdfChars(maxDirectPdfChars);
        return properties;
    }
}