package dm.java.it.pdfllmresearcher.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.upload")
public class UploadProperties {

    private long maxBytes = 10_485_760;
    private int maxPages = 100;
    private int maxTextChars = 200_000;
}