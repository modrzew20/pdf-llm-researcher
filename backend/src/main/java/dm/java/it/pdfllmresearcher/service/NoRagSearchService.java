package dm.java.it.pdfllmresearcher.service;

import dm.java.it.pdfllmresearcher.config.RagProperties;
import dm.java.it.pdfllmresearcher.dto.SearchResponse;
import dm.java.it.pdfllmresearcher.utils.SearchPromptUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;

@RequiredArgsConstructor
@Slf4j
@Service
public class NoRagSearchService {

    private final ChatClient chatClient;
    private final RagProperties ragProperties;

    public SearchResponse search(String question, String pdfText, String source) {
        log.info("Starting NO_RAG search");
        if (pdfText.length() > ragProperties.getMaxDirectPdfChars()) {
            log.warn("Rejecting NO_RAG search because PDF text exceeds the configured limit");
            throw new IllegalArgumentException("The PDF text is too long to send directly to the model. Use RAG mode.");
        }
        String promptData = "<question>\n" + SearchPromptUtils.escapePromptData(question) + "\n</question>\n"
            + "<pdf>\n" + SearchPromptUtils.escapePromptData(pdfText) + "\n</pdf>";
        String answer = chatClient.prompt()
            .system(ragProperties.getDirectPdfInstructions())
            .user(promptData)
            .call()
            .content();
        log.info("Completed NO_RAG search");
        return new SearchResponse("NO_RAG", answer, List.of(source));
    }
}