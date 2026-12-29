package dm.java.it.pdfllmresearcher;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@SpringBootApplication
@ConfigurationPropertiesScan
public class PdfLlmResearcherApplication {

	public static void main(String[] args) {
		log.info("Starting PDF LLM Researcher application");
		SpringApplication.run(PdfLlmResearcherApplication.class, args);
	}

}
