package app.wardrobequest.doll;

import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
final class PhotoDollErrorHandler {

    @ExceptionHandler
    static ProblemDetail handle(final PhotoDollException exception) {
        return ProblemDetail.forStatusAndDetail(exception.reason().status(), exception.getMessage());
    }
}
