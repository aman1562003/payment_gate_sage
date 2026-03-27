package com.example.orchestrator_service.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.lang.NonNull;
import org.springframework.web.util.ContentCachingResponseWrapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Configuration
public class HttpEncodingConfig {

    @Bean
    public OncePerRequestFilter disableChunkedEncoding() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(@NonNull HttpServletRequest request, 
                    @NonNull HttpServletResponse response, 
                    @NonNull FilterChain filterChain) throws ServletException, IOException {
                
                // Wrap response to cache content and set Content-Length
                ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);
                
                filterChain.doFilter(request, wrappedResponse);
                
                // Set proper Content-Length to prevent chunked encoding
                byte[] content = wrappedResponse.getContentAsByteArray();
                if (content.length > 0) {
                    response.setContentLength(content.length);
                }
                response.setHeader("Transfer-Encoding", "");
                
                wrappedResponse.copyBodyToResponse();
            }
        };
    }
}

