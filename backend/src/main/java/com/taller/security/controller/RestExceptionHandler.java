package com.taller.security.controller;

import com.taller.security.service.VehicleDuplicateException;
import com.taller.security.service.VehicleNotFoundException;
import com.taller.security.service.TooManyLoginAttemptsException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class RestExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, String>> invalidCredentials(BadCredentialsException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Correo o contraseña inválidos"));
    }

    @ExceptionHandler(TooManyLoginAttemptsException.class)
    public ResponseEntity<Map<String, String>> tooManyLoginAttempts(TooManyLoginAttemptsException exception) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(VehicleDuplicateException.class)
    public ResponseEntity<Map<String, String>> vehicleDuplicate(VehicleDuplicateException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(VehicleNotFoundException.class)
    public ResponseEntity<Map<String, String>> vehicleNotFound(VehicleNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> validation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> friendlyValidationMessage(error.getField(), error.getDefaultMessage()))
                .orElse("Datos invalidos");
        return ResponseEntity.badRequest().body(Map.of("error", message));
    }

    private String friendlyValidationMessage(String field, String defaultMessage) {
        return switch (field) {
            case "firstName" -> "El nombre solo debe contener letras, acentos, ñ y espacios.";
            case "lastName" -> "El apellido paterno solo debe contener letras, acentos, ñ y espacios.";
            case "secondLastName" -> "El apellido materno solo debe contener letras, acentos, ñ y espacios.";
            case "alternateContactName" -> "El contacto alternativo solo debe contener letras, acentos, ñ y espacios.";
            case "contactPhone" -> "El telefono de contacto debe contener 10 digitos.";
            case "workPhone" -> "El telefono del trabajo debe contener 10 digitos.";
            case "phone" -> "El telefono debe contener 10 digitos.";
            case "curp" -> "La CURP no tiene un formato valido.";
            case "rfc" -> "El RFC no tiene un formato valido.";
            case "email" -> "El email debe tener un formato valido.";
            case "workEmail" -> "El email del trabajo debe tener un formato valido.";
            case "postalCode" -> "El codigo postal debe contener 5 digitos.";
            case "birthDate" -> "La fecha de nacimiento no puede ser futura.";
            case "currentWorkshopId", "workshopIds" -> "Selecciona al menos un taller.";
            default -> "Dato invalido: " + defaultMessage;
        };
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> maxUpload(MaxUploadSizeExceededException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", "La foto no debe superar 10 MB."));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> unreadable(HttpMessageNotReadableException exception) {
        log.warn("Solicitud JSON no legible: {}", exception.getClass().getSimpleName());
        return ResponseEntity.badRequest().body(Map.of("error", "La peticion contiene JSON invalido o datos no soportados"));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, String>> unsupportedMediaType(HttpMediaTypeNotSupportedException exception) {
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(Map.of("error", "El tipo de contenido no es compatible con este endpoint"));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, String>> methodNotSupported(HttpRequestMethodNotSupportedException exception) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(Map.of("error", "Metodo HTTP no permitido para este endpoint"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> integrity(DataIntegrityViolationException exception) {
        String cause = exception.getMostSpecificCause() == null
                ? exception.getMessage()
                : exception.getMostSpecificCause().getMessage();
        log.error("Error de integridad en base de datos: {}", cause, exception);
        boolean duplicated = cause != null && cause.toLowerCase().contains("duplicate");
        HttpStatus status = duplicated ? HttpStatus.CONFLICT : HttpStatus.BAD_REQUEST;
        String message = duplicated
                ? "Registro duplicado; la informacion ya existe"
                : "No se pudo guardar por una restriccion de base de datos";
        return ResponseEntity.status(status).body(Map.of("error", message));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> generic(Exception exception) {
        log.error("Error no controlado", exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Ocurrio un error interno del servidor."));
    }
}
