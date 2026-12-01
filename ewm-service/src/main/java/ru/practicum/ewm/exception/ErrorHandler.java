package ru.practicum.ewm.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import ru.practicum.ewm.util.DateTimeFormatPatterns;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

@Slf4j
@RestControllerAdvice
public class ErrorHandler {

	private static final String BAD_REQUEST_REASON = "Некорректный запрос";

	private static final String CONFLICT_REASON = "Нарушение целостности данных";

	@ExceptionHandler(BadRequestException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ApiError handleBadRequest(BadRequestException exception) {
		log.warn("Некорректный запрос: {}", exception.getMessage());
		return makeError(HttpStatus.BAD_REQUEST, BAD_REQUEST_REASON, exception.getMessage());
	}

	@ExceptionHandler(NotFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public ApiError handleNotFound(NotFoundException exception) {
		log.warn("Объект не найден: {}", exception.getMessage());
		return makeError(HttpStatus.NOT_FOUND, "Объект не найден", exception.getMessage());
	}

	@ExceptionHandler(ConflictException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public ApiError handleConflict(ConflictException exception) {
		log.warn("Конфликт данных: {}", exception.getMessage());
		return makeError(HttpStatus.CONFLICT, CONFLICT_REASON, exception.getMessage());
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	@ResponseStatus(HttpStatus.CONFLICT)
	public ApiError handleDataIntegrity(DataIntegrityViolationException exception) {
		log.warn("Нарушение целостности данных", exception);
		return makeError(HttpStatus.CONFLICT, CONFLICT_REASON, "Операция нарушает ограничения целостности данных");
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ApiError handleNotValid(MethodArgumentNotValidException exception) {
		List<String> errors = exception.getBindingResult().getFieldErrors().stream()
				.map(error -> "Поле " + error.getField() + ": " + error.getDefaultMessage())
				.toList();
		String message = String.join("; ", errors);
		log.warn("Ошибка валидации: {}", message);
		return makeError(HttpStatus.BAD_REQUEST, BAD_REQUEST_REASON, message, errors);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ApiError handleConstraintViolation(ConstraintViolationException exception) {
		List<String> errors = exception.getConstraintViolations().stream()
				.map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
				.toList();
		String message = String.join("; ", errors);
		log.warn("Ошибка валидации: {}", message);
		return makeError(HttpStatus.BAD_REQUEST, BAD_REQUEST_REASON, message, errors);
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ApiError handleMethodValidation(HandlerMethodValidationException exception) {
		List<String> errors = exception.getAllValidationResults().stream()
				.flatMap(result -> result.getResolvableErrors().stream())
				.map(error -> error.getDefaultMessage() == null ? "Некорректный параметр" : error.getDefaultMessage())
				.toList();
		String message = errors.isEmpty() ? "Некорректные параметры запроса" : String.join("; ", errors);
		log.warn("Ошибка валидации параметров: {}", message);
		return makeError(HttpStatus.BAD_REQUEST, BAD_REQUEST_REASON, message, errors);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ApiError handleNotReadable(HttpMessageNotReadableException exception) {
		String message = isDateParseError(exception)
				? "Некорректная дата, ожидается " + DateTimeFormatPatterns.DATE_TIME
				: "Некорректное тело запроса";
		log.warn("Не удалось прочитать тело запроса: {}", exception.getMessage());
		return makeError(HttpStatus.BAD_REQUEST, BAD_REQUEST_REASON, message);
	}

	@ExceptionHandler({
			MethodArgumentTypeMismatchException.class,
			MissingServletRequestParameterException.class
	})
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ApiError handleInvalidParameter(Exception exception) {
		log.warn("Некорректный параметр запроса: {}", exception.getMessage());
		return makeError(HttpStatus.BAD_REQUEST, BAD_REQUEST_REASON, "Некорректное значение параметра запроса");
	}

	@ExceptionHandler(NoResourceFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public ApiError handleNoResource(NoResourceFoundException exception) {
		log.warn("Ресурс не найден: {}", exception.getMessage());
		return makeError(HttpStatus.NOT_FOUND, "Ресурс не найден", "Запрошенный ресурс не найден");
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	@ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
	public ApiError handleMethodNotSupported(HttpRequestMethodNotSupportedException exception) {
		log.warn("Метод не поддерживается: {}", exception.getMessage());
		return makeError(HttpStatus.METHOD_NOT_ALLOWED, "Метод не поддерживается", "HTTP-метод не поддерживается");
	}

	@ExceptionHandler(Exception.class)
	@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
	public ApiError handleUnexpected(Exception exception) {
		log.error("Внутренняя ошибка сервера", exception);
		return makeError(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера",
				"Произошла непредвиденная ошибка");
	}

	private ApiError makeError(HttpStatus status, String reason, String message) {
		return makeError(status, reason, message, List.of());
	}

	private ApiError makeError(HttpStatus status, String reason, String message, List<String> errors) {
		return new ApiError(errors, message, reason, status.name(), LocalDateTime.now());
	}

	private boolean isDateParseError(Throwable exception) {
		Throwable current = exception;
		while (current != null) {
			if (current instanceof DateTimeParseException) {
				return true;
			}
			if (
					current instanceof InvalidFormatException invalidFormatException
					&& LocalDateTime.class.isAssignableFrom(invalidFormatException.getTargetType())
			) {
				return true;
			}
			current = current.getCause();
		}
		return false;
	}
}
