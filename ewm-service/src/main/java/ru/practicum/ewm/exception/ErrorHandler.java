package ru.practicum.ewm.exception;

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
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestControllerAdvice
public class ErrorHandler {

	@ExceptionHandler({
			BadRequestException.class,
			MethodArgumentNotValidException.class,
			ConstraintViolationException.class,
			HttpMessageNotReadableException.class,
			MethodArgumentTypeMismatchException.class,
			MissingServletRequestParameterException.class
	})
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ApiError handleBadRequest(Exception exception) {
		log.warn("Некорректный запрос: {}", exception.getMessage());
		return makeError(HttpStatus.BAD_REQUEST, "Некорректный запрос", exception.getMessage());
	}

	@ExceptionHandler(NotFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public ApiError handleNotFound(NotFoundException exception) {
		log.warn("Объект не найден: {}", exception.getMessage());
		return makeError(HttpStatus.NOT_FOUND, "Объект не найден", exception.getMessage());
	}

	@ExceptionHandler({ConflictException.class, DataIntegrityViolationException.class})
	@ResponseStatus(HttpStatus.CONFLICT)
	public ApiError handleConflict(Exception exception) {
		log.warn("Конфликт данных: {}", exception.getMessage());
		return makeError(HttpStatus.CONFLICT, "Нарушение целостности данных", exception.getMessage());
	}

	@ExceptionHandler(NoResourceFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public ApiError handleNoResource(NoResourceFoundException exception) {
		log.warn("Ресурс не найден: {}", exception.getMessage());
		return makeError(HttpStatus.NOT_FOUND, "Ресурс не найден", exception.getMessage());
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	@ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
	public ApiError handleMethodNotSupported(HttpRequestMethodNotSupportedException exception) {
		log.warn("Метод не поддерживается: {}", exception.getMessage());
		return makeError(HttpStatus.METHOD_NOT_ALLOWED, "Метод не поддерживается", exception.getMessage());
	}

	@ExceptionHandler(Exception.class)
	@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
	public ApiError handleUnexpected(Exception exception) {
		log.error("Внутренняя ошибка сервера", exception);
		return makeError(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера",
				"Произошла непредвиденная ошибка");
	}

	private ApiError makeError(HttpStatus status, String reason, String message) {
		return new ApiError(List.of(), message, reason, status.name(), LocalDateTime.now());
	}
}
