package dm.java.it.pdfllmresearcher.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.rag")
public class RagProperties {

    private int topK = 4;
    private double similarityThreshold = 0.5;
    private int maxContextChars = 8_000;
    private int maxDirectPdfChars = 20_000;
    private String directPdfInstructions;
    private String ragInstructions;
}