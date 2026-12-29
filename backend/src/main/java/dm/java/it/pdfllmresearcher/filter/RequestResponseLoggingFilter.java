package dm.java.it.pdfllmresearcher.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
@Component
public class RequestResponseLoggingFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        var method = request.getMethod();
        var requestUri = request.getRequestURI().replaceAll("\\p{Cntrl}", "_");
        var startTime = System.nanoTime();

        log.info("Incoming request: method={}, uri={}", method, requestUri);

        try {
            filterChain.doFilter(request, response);
        } finally {
            var durationMs = (System.nanoTime() - startTime) / 1_000_000;
            log.info(
                "Completed request: method={}, uri={}, status={}, durationMs={}",
                method,
                requestUri,
                response.getStatus(),
                durationMs
            );
        }
    }
}