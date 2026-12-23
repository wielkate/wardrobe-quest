package app.wardrobequest.item;

import app.wardrobequest.generation.GenerationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
final class GenerationErrorHandler {

    @ExceptionHandler
    static ProblemDetail handle(final GenerationException exception) {
        final var status = switch (exception.reason()) {
            case OFFLINE -> HttpStatus.SERVICE_UNAVAILABLE;
            case TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;
            case FAILED -> HttpStatus.BAD_GATEWAY;
        };
        return ProblemDetail.forStatusAndDetail(status, exception.getMessage());
    }
}
