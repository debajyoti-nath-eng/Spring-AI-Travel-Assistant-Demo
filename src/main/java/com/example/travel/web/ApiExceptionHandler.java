package com.example.travel.web;

import com.anthropic.errors.AnthropicException;
import com.openai.errors.OpenAIException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import tools.jackson.core.JacksonException;

import java.net.ConnectException;

/**
 * Turns failures of the model provider into RFC 9457 problem details with a hint, instead of a stack trace.
 * Validation errors are already handled by Spring MVC (400 with a problem detail, see
 * {@code spring.mvc.problemdetails.enabled}).
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler({ResourceAccessException.class, TransientAiException.class})
    ProblemDetail modelUnavailable(RuntimeException e) {
        log.warn("Model call failed: {}", e.toString());
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Model not reachable", describe(e));
    }

    /**
     * Spring AI's Ollama client reports errors as {@code NonTransientAiException}; the OpenAI and Anthropic
     * integrations use the providers' official Java SDKs, which throw their own exceptions (for example 401 for
     * a wrong API key).
     */
    @ExceptionHandler({NonTransientAiException.class, OpenAIException.class, AnthropicException.class})
    ProblemDetail modelRejected(RuntimeException e) {
        log.warn("Model call rejected: {}", e.toString());
        return problem(HttpStatus.BAD_GATEWAY, "Model request rejected", describe(e));
    }

    /**
     * Structured output could not parse the model's reply as JSON (small models sometimes break the format).
     * Spring Boot 4 uses Jackson 3, whose exceptions live in {@code tools.jackson} and are unchecked.
     */
    @ExceptionHandler(JacksonException.class)
    ProblemDetail unreadableReply(JacksonException e) {
        log.warn("Model reply is not valid JSON: {}", e.getOriginalMessage());
        return problem(HttpStatus.BAD_GATEWAY, "Unexpected model reply",
                "The model's reply was not the expected JSON (" + e.getOriginalMessage()
                        + "). Try again, or use a larger model.");
    }

    /** A short, user-facing explanation of a failure, also used for errors inside a stream. */
    public static String describe(Throwable e) {
        if (hasCause(e, ConnectException.class) || e instanceof ResourceAccessException) {
            return "The AI model could not be reached. Is Ollama running on http://localhost:11434 "
                    + "(or is the API key of the selected provider set)? See the README.";
        }
        if (e instanceof NonTransientAiException || e instanceof OpenAIException || e instanceof AnthropicException) {
            return "The model provider rejected the request: " + e.getMessage();
        }
        return "The model call failed: " + e.getMessage();
    }

    private static boolean hasCause(Throwable e, Class<? extends Throwable> type) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (type.isInstance(t)) {
                return true;
            }
        }
        return false;
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
