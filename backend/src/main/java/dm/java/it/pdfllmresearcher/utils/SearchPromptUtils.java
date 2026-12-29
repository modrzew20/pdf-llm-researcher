package dm.java.it.pdfllmresearcher.utils;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class SearchPromptUtils {

    private SearchPromptUtils() {
    }

    public static String escapePromptData(String value) {
        log.debug("Escaping untrusted prompt data");
        return value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;");
    }
}