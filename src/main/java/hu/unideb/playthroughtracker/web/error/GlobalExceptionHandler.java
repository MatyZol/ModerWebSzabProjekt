package hu.unideb.playthroughtracker.web.error;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.io.IOException;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String PROBLEM_BASE_URI = "https://api.playthrough-tracker.local/problems/";

    private final ObjectMapper objectMapper;

    public GlobalExceptionHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    private ProblemDetail buildProblem(HttpStatus status, String typeSlug, String title, String detail, HttpServletRequest request){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status,detail);
        problem.setType(URI.create(PROBLEM_BASE_URI+typeSlug));
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        return problem;
    }

    private ResponseEntity<ProblemDetail> problemResponse(HttpStatus status, String typeSlug,String title, String detail,HttpServletRequest request) {
        ProblemDetail problem = buildProblem(status, typeSlug, title, detail, request);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
    }

    //404
    @ExceptionHandler({ResourceNotFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ProblemDetail> handleNotFound(Exception ex, HttpServletRequest request) {
        return problemResponse(HttpStatus.NOT_FOUND, "not-found", "Not Found", ex.getMessage(), request);
    }

    //403
    @ExceptionHandler(ResourceOwnershipException.class)
    public ResponseEntity<ProblemDetail> handleForbidden(ResourceOwnershipException ex, HttpServletRequest request) {
        return problemResponse(HttpStatus.FORBIDDEN, "forbidden", "Forbidden", ex.getMessage(), request);
    }

    //409
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ProblemDetail> handleConflict(ConflictException ex, HttpServletRequest request) {
        return problemResponse(HttpStatus.CONFLICT, "conflict", "Conflict", ex.getMessage(), request);
    }

    //422
    @ExceptionHandler(InvalidPatchException.class)
    public ResponseEntity<ProblemDetail> handleInvalidPatch(InvalidPatchException ex, HttpServletRequest request) {
        return problemResponse(HttpStatus.UNPROCESSABLE_ENTITY, "unprocessable-content", "Unprocessable Content", ex.getMessage(), request);
    }


    //400 - invalid mező
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String,String> fieldErrors = new LinkedHashMap<>();
        for(FieldError fe : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(fe.getField(), fe.getDefaultMessage());
        }
        ProblemDetail problem = buildProblem(HttpStatus.BAD_REQUEST, "validation-error", "Validation Failed", "A kérés egy vagy több mezője érvénytelen.", request);
        problem.setProperty("errors",fieldErrors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
    }

    //400 - Rossz JSON
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ProblemDetail> handleBadRequest(Exception ex, HttpServletRequest request) {
        return problemResponse(HttpStatus.BAD_REQUEST, "bad-request", "Bad Request", "Hibás kérésformátum vagy érvénytelen paraméterérték.", request);
    }

    //405 - not allowed method
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ProblemDetail> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        ProblemDetail problem = buildProblem(HttpStatus.METHOD_NOT_ALLOWED,"method-not-allowed","Method Not Allowed",ex.getMessage(), request);

        ResponseEntity.BodyBuilder builder = ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).contentType(MediaType.APPLICATION_PROBLEM_JSON);

        if(ex.getSupportedHttpMethods() != null){
            builder.allow(ex.getSupportedHttpMethods().toArray(new HttpMethod[0]));
        }
        return builder.body(problem);
    }

    //406- - not supported Accept header field
    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public void handleNotAcceptable(HttpMediaTypeNotAcceptableException ex, HttpServletRequest request, HttpServletResponse response) throws IOException {
        ProblemDetail problem = buildProblem(HttpStatus.NOT_ACCEPTABLE, "not-acceptable", "Not Acceptable",
                "A kért médiaformátum (Accept fejléc) nem támogatott. Támogatott formátumok: application/hal+json, application/json.", request);
        response.setStatus(HttpStatus.NOT_ACCEPTABLE.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE); // hogy ne nézze meg az accept header fieldet újra
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), problem);
    }

    //415 - Not supported content-type header field
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ProblemDetail> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
        String detail = "Nem támogatott Content-Type fejléc: "+ ex.getContentType() + ". Támogatott típusok ezen a végponton: "+ ex.getSupportedMediaTypes();
        return  problemResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"unsupported-content-type", "Unsupported Media Type", detail, request);
    }

    //500 - unexpected server error
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex, HttpServletRequest request) {
        return problemResponse(HttpStatus.INTERNAL_SERVER_ERROR, "internal-server-error", "Internal Server Error",
                "Váratlan szerveroldali hiba történt.", request);
    }

}
