package org.platform.life_log.handler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.orm.jpa.JpaObjectRetrievalFailureException;
import org.platform.life_log.exception.AiHttpException;
import org.platform.life_log.exception.AiNotConfiguredException;
import org.platform.life_log.exception.AiUnavailableException;
import org.platform.life_log.exception.DailyLimitExceededException;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.exception.IllegalRoleChangeException;
import org.platform.life_log.exception.InvalidAnswerException;
import org.platform.life_log.exception.MealNotActiveException;
import org.platform.life_log.exception.MealNotFoundException;
import org.platform.life_log.exception.NotFoodException;
import org.platform.life_log.exception.RateLimitedException;
import org.platform.life_log.exception.StorageException;
import org.platform.life_log.payload.errors.ErrorDTO;
import org.platform.life_log.payload.errors.FieldErrorDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.utils.Msg;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Web API xatolari: hammasi bitta konvertga o'raladi. Telegram webhook controller'iga tegmaydi.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 20:50
 */
@Slf4j
@RestControllerAdvice(basePackages = "org.platform.life_log.controller.api")
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final Msg msg;

    @ExceptionHandler(ErrorMessageException.class)
    public ResponseEntity<ResponseDTO<Void>> handleErrorMessage(ErrorMessageException e, HttpServletRequest request) {
        return error(e.getStatus(), e.getCode(), request, null, e.getArgs());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ResponseDTO<Void>> handleAuthentication(HttpServletRequest request) {
        return error(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", request, null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ResponseDTO<Void>> handleAccessDenied(HttpServletRequest request) {
        return error(HttpStatus.FORBIDDEN, "FORBIDDEN", request, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ResponseDTO<Void>> handleNotValid(MethodArgumentNotValidException e, HttpServletRequest request) {
        return validation(e.getBindingResult().getFieldErrors().stream().map(this::toFieldError).toList(), request);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ResponseDTO<Void>> handleBind(BindException e, HttpServletRequest request) {
        return validation(e.getBindingResult().getFieldErrors().stream().map(this::toFieldError).toList(), request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ResponseDTO<Void>> handleConstraint(ConstraintViolationException e, HttpServletRequest request) {
        return validation(e.getConstraintViolations().stream()
                .map(v -> new FieldErrorDTO(v.getPropertyPath().toString(), v.getMessage()))
                .toList(), request);
    }

    // @RequestParam / @PathVariable ustidagi @Min, @Max (Spring MVC o'zi tekshiradi)
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ResponseDTO<Void>> handleMethodValidation(HandlerMethodValidationException e, HttpServletRequest request) {
        return validation(e.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(err -> new FieldErrorDTO(result.getMethodParameter().getParameterName(), err.getDefaultMessage())))
                .toList(), request);
    }

    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            HttpMessageNotReadableException.class,
            IllegalArgumentException.class,
            InvalidAnswerException.class
    })
    public ResponseEntity<ResponseDTO<Void>> handleBadRequest(Exception e, HttpServletRequest request) {
        // xabar ko'pincha Spring/JPA ichki matni: faqat logga
        log.warn("Bad request. path={}, error={}", request.getRequestURI(), e.getClass().getSimpleName());
        String code = e instanceof InvalidAnswerException ? "INVALID_ANSWER" : "REQUEST_INVALID";
        return error(HttpStatus.BAD_REQUEST, code, request, null);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ResponseDTO<Void>> handleMediaType(HttpServletRequest request) {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "REQUEST_INVALID", request, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ResponseDTO<Void>> handleMethod(HttpServletRequest request) {
        return error(HttpStatus.METHOD_NOT_ALLOWED, "REQUEST_INVALID", request, null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ResponseDTO<Void>> handleNoResource(HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", request, null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ResponseDTO<Void>> handleTooLarge(HttpServletRequest request) {
        return error(HttpStatus.PAYLOAD_TOO_LARGE, "PAYLOAD_TOO_LARGE", request, null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ResponseDTO<Void>> handleIntegrity(HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, "CONFLICT", request, null);
    }

    @ExceptionHandler(DailyLimitExceededException.class)
    public ResponseEntity<ResponseDTO<Void>> handleDailyLimit(DailyLimitExceededException e, HttpServletRequest request) {
        String code = e.reason() == DailyLimitExceededException.Reason.FREE_POOL ? "AI_LIMIT_POOL" : "AI_LIMIT_USER";
        return error(HttpStatus.TOO_MANY_REQUESTS, code, request, null);
    }

    @ExceptionHandler(RateLimitedException.class)
    public ResponseEntity<ResponseDTO<Void>> handleRateLimited(RateLimitedException e, HttpServletRequest request) {
        ResponseEntity<ResponseDTO<Void>> response = error(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", request, null);
        return ResponseEntity.status(response.getStatusCode())
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(e.getRetryAfterSeconds()))
                .body(response.getBody());
    }

    @ExceptionHandler(AiNotConfiguredException.class)
    public ResponseEntity<ResponseDTO<Void>> handleAiNotConfigured(HttpServletRequest request) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "AI_NOT_CONFIGURED", request, null);
    }

    @ExceptionHandler(AiUnavailableException.class)
    public ResponseEntity<ResponseDTO<Void>> handleAiUnavailable(HttpServletRequest request) {
        return error(HttpStatus.BAD_GATEWAY, "AI_UNAVAILABLE", request, null);
    }

    @ExceptionHandler(NotFoodException.class)
    public ResponseEntity<ResponseDTO<Void>> handleNotFood(HttpServletRequest request) {
        return error(HttpStatus.UNPROCESSABLE_ENTITY, "NOT_FOOD", request, null);
    }

    @ExceptionHandler(MealNotFoundException.class)
    public ResponseEntity<ResponseDTO<Void>> handleMealNotFound(HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, "MEAL_NOT_FOUND", request, null);
    }

    @ExceptionHandler(MealNotActiveException.class)
    public ResponseEntity<ResponseDTO<Void>> handleMealNotActive(HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, "MEAL_NOT_ACTIVE", request, null);
    }

    @ExceptionHandler(IllegalRoleChangeException.class)
    public ResponseEntity<ResponseDTO<Void>> handleIllegalRole(HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, "ILLEGAL_ROLE_CHANGE", request, null);
    }

    @ExceptionHandler(StorageException.class)
    public ResponseEntity<ResponseDTO<Void>> handleStorage(HttpServletRequest request) {
        return error(HttpStatus.BAD_GATEWAY, "STORAGE_ERROR", request, null);
    }

    @ExceptionHandler({EntityNotFoundException.class, JpaObjectRetrievalFailureException.class})
    public ResponseEntity<ResponseDTO<Void>> handleEntityNotFound(HttpServletRequest request) {
        return error(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", request, null);
    }

    // Servislar "hozir bajarib bo'lmaydi" holatini shunday bildiradi (nomzod yo'q, sinov o'tmagan va h.k.)
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ResponseDTO<Void>> handleIllegalState(IllegalStateException e, HttpServletRequest request) {
        log.warn("Illegal state. path={}, error={}", request.getRequestURI(), e.getMessage());
        return error(HttpStatus.CONFLICT, "ILLEGAL_STATE", request, null);
    }

    @ExceptionHandler(AiHttpException.class)
    public ResponseEntity<ResponseDTO<Void>> handleAiHttp(AiHttpException e, HttpServletRequest request) {
        log.warn("AI provider error. path={}, status={}", request.getRequestURI(), e.status());
        return error(HttpStatus.BAD_GATEWAY, "AI_PROVIDER_ERROR", request, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ResponseDTO<Void>> handleException(Exception e, HttpServletRequest request) {
        log.error("Unhandled exception. path={}", request.getRequestURI(), e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", request, null);
    }

    private ResponseEntity<ResponseDTO<Void>> validation(List<FieldErrorDTO> fieldErrors, HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", request, fieldErrors);
    }

    private FieldErrorDTO toFieldError(FieldError e) {
        return new FieldErrorDTO(e.getField(), e.getDefaultMessage());
    }

    private ResponseEntity<ResponseDTO<Void>> error(
            HttpStatus status, String code, HttpServletRequest request, List<FieldErrorDTO> fieldErrors, Object... args) {
        ErrorDTO dto = new ErrorDTO(status.value(), code, msg.t("api.error." + code, args), request.getRequestURI(), fieldErrors);
        return ResponseEntity.status(status).body(ResponseDTO.error(dto));
    }
}
