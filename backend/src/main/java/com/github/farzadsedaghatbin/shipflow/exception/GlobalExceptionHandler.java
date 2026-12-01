package com.github.farzadsedaghatbin.shipflow.exception;

import com.github.farzadsedaghatbin.shipflow.license.AutomationLimitExceededException;
import com.github.farzadsedaghatbin.shipflow.license.LicenseFeatureException;
import com.github.farzadsedaghatbin.shipflow.license.LicenseInvalidException;
import com.github.farzadsedaghatbin.shipflow.license.SeatLimitExceededException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.catalina.connector.ClientAbortException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @Autowired
  private MessageSource messageSource;

  /** Get a localized message for the given key. */
  private String getMessage(String key, Object... args) {
    Locale locale = LocaleContextHolder.getLocale();
    return messageSource.getMessage(key, args, key, locale);
  }

  @ExceptionHandler(PluginPageException.class)
  public ResponseEntity<Map<String, Object>> handlePluginPageException(PluginPageException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", getMessage("plugin.page.failed"));
    error.put("messageKey", "plugin.page.failed");
    error.put("status", HttpStatus.BAD_GATEWAY.value());
    return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(error);
  }

  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<Map<String, Object>> handleAccessDeniedException(AccessDeniedException ex,
      HttpServletRequest request) {
    log.warn("HTTP 403 - {} {} by '{}': access denied", request.getMethod(), request.getRequestURI(),
        request.getUserPrincipal() != null ? request.getUserPrincipal().getName() : "anonymous");
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", getMessage("auth.access.denied"));
    error.put("messageKey", "auth.access.denied");
    error.put("status", HttpStatus.FORBIDDEN.value());
    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
  }

  @ExceptionHandler(RegistrationDisabledException.class)
  public ResponseEntity<Map<String, Object>> handleRegistrationDisabledException(
      RegistrationDisabledException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", getMessage("auth.registration.disabled"));
    error.put("messageKey", "auth.registration.disabled");
    error.put("status", HttpStatus.FORBIDDEN.value());
    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
  }

  @ExceptionHandler(AuthenticationException.class)
  public ResponseEntity<Map<String, Object>> handleAuthenticationException(AuthenticationException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", getMessage("auth.login.failed"));
    error.put("messageKey", "auth.login.failed");
    error.put("status", HttpStatus.UNAUTHORIZED.value());
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
  }

  @ExceptionHandler(BadCredentialsException.class)
  public ResponseEntity<Map<String, Object>> handleBadCredentialsException(BadCredentialsException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", getMessage("auth.login.failed"));
    error.put("messageKey", "auth.login.failed");
    error.put("status", HttpStatus.UNAUTHORIZED.value());
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
  }

  @ExceptionHandler(ResourceNotFoundException.class)
  public ResponseEntity<Map<String, Object>> handleResourceNotFoundException(ResourceNotFoundException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", getMessage("error.resource.not.found"));
    error.put("messageKey", "error.resource.not.found");
    error.put("detail", ex.getMessage());
    error.put("status", HttpStatus.NOT_FOUND.value());
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<Map<String, Object>> handleIllegalArgumentException(IllegalArgumentException ex,
      HttpServletRequest request) {
    log.warn("HTTP 400 - {} {} by '{}': {}", request.getMethod(), request.getRequestURI(),
        request.getUserPrincipal() != null ? request.getUserPrincipal().getName() : "anonymous", ex.getMessage());
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", ex.getMessage());
    error.put("status", HttpStatus.BAD_REQUEST.value());
    return ResponseEntity.badRequest().body(error);
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<Map<String, Object>> handleDataIntegrityViolationException(
      DataIntegrityViolationException ex) {
    log.error("Data integrity violation: {}", ex.getMessage());
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());

    String message = getMessage("error.data.integrity");
    String messageKey = "error.data.integrity";
    String rootCause = ex.getMostSpecificCause().getMessage();

    if (rootCause != null) {
      if (rootCause.contains("Unique index or primary key violation") || rootCause.contains("duplicate key")) {
        if (rootCause.contains("PROJECT_KEY") || rootCause.contains("project_key")) {
          message = getMessage("project.key.duplicate");
          messageKey = "project.key.duplicate";
        } else if (rootCause.contains("USERNAME") || rootCause.contains("username")) {
          message = getMessage("user.username.duplicate");
          messageKey = "user.username.duplicate";
        } else if (rootCause.contains("EMAIL") || rootCause.contains("email")) {
          message = getMessage("user.email.duplicate");
          messageKey = "user.email.duplicate";
        } else {
          message = getMessage("error.resource.already.exists");
          messageKey = "error.resource.already.exists";
        }
      } else if (rootCause.contains("foreign key constraint")) {
        message = getMessage("error.resource.in.use");
        messageKey = "error.resource.in.use";
      }
    }

    error.put("message", message);
    error.put("messageKey", messageKey);
    error.put("status", HttpStatus.CONFLICT.value());
    return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
  }

  @ExceptionHandler(BadRequestException.class)
  public ResponseEntity<Map<String, Object>> handleBadRequestException(BadRequestException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", ex.getMessage());
    error.put("status", HttpStatus.BAD_REQUEST.value());
    return ResponseEntity.badRequest().body(error);
  }

  /**
   * A client sent a stale {@code expectedVersion} on a Pitch/RetroItem/WikiPage update — someone
   * else saved a change in between. Returns 409 with the entity's current version and current
   * state (folded into the standard error envelope) so the client can reconcile without a second
   * fetch.
   */
  @ExceptionHandler(OptimisticLockConflictException.class)
  public ResponseEntity<Map<String, Object>> handleOptimisticLockConflictException(
      OptimisticLockConflictException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("status", HttpStatus.CONFLICT.value());
    error.put("message", getMessage("error.optimistic.lock.conflict"));
    error.put("messageKey", "error.optimistic.lock.conflict");
    error.put("entityType", ex.getEntityType());
    error.put("entityId", ex.getEntityId());
    error.put("currentVersion", ex.getCurrentVersion());
    error.put("current", ex.getCurrentState());
    return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
  }

  /**
   * The uploaded licence file (POST /api/license) is malformed or failed Ed25519 signature
   * verification. See {@code LicenseService#uploadLicense}.
   */
  @ExceptionHandler(LicenseInvalidException.class)
  public ResponseEntity<Map<String, Object>> handleLicenseInvalidException(LicenseInvalidException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", getMessage("license.invalid"));
    error.put("messageKey", "license.invalid");
    error.put("status", HttpStatus.BAD_REQUEST.value());
    return ResponseEntity.badRequest().body(error);
  }

  /**
   * A method annotated {@code @RequiresLicensedFeature} was called without an active licence
   * granting that feature. See {@code LicenseFeatureAspect}.
   */
  @ExceptionHandler(LicenseFeatureException.class)
  public ResponseEntity<Map<String, Object>> handleLicenseFeatureException(LicenseFeatureException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", getMessage("license.feature.required"));
    error.put("messageKey", "license.feature.required");
    error.put("feature", ex.getFeatureName());
    error.put("status", HttpStatus.FORBIDDEN.value());
    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
  }

  /**
   * Creating or reactivating a user would exceed the current licence's active-user seat cap. See
   * {@code LicenseLimits}/{@code UserService}.
   */
  @ExceptionHandler(SeatLimitExceededException.class)
  public ResponseEntity<Map<String, Object>> handleSeatLimitExceededException(SeatLimitExceededException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", getMessage("license.seats.exceeded"));
    error.put("messageKey", "license.seats.exceeded");
    error.put("limit", ex.getLimit());
    error.put("status", HttpStatus.CONFLICT.value());
    return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
  }

  /**
   * Enabling a workflow automation rule would exceed the current licence's enabled-automation cap.
   * See {@code LicenseLimits}/{@code WorkflowAutomationService}.
   */
  @ExceptionHandler(AutomationLimitExceededException.class)
  public ResponseEntity<Map<String, Object>> handleAutomationLimitExceededException(
      AutomationLimitExceededException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", getMessage("license.automations.exceeded"));
    error.put("messageKey", "license.automations.exceeded");
    error.put("limit", ex.getLimit());
    error.put("status", HttpStatus.CONFLICT.value());
    return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
  }

  /**
   * SSE/async connections time out when the client idles or disconnects. This is
   * normal — swallow it silently so the generic RuntimeException handler doesn't
   * try to write a HashMap body onto an already-committed text/event-stream response.
   */
  @ExceptionHandler(AsyncRequestTimeoutException.class)
  public void handleAsyncRequestTimeout(AsyncRequestTimeoutException ex) {
    log.debug("Async/SSE request timed out (normal client disconnect): {}", ex.getMessage());
  }

  /**
   * Handle client disconnection exceptions (ClientAbortException, IOException:
   * Connection reset by peer, etc.) These are normal network conditions, not
   * server errors, so we log them at DEBUG level instead of ERROR.
   */
  @ExceptionHandler(ClientAbortException.class)
  public void handleClientAbortException(ClientAbortException ex) {
    log.debug("Client disconnected during response: {}", ex.getMessage());
    // Don't return a response - the client has already disconnected
  }

  /**
   * Handle general IO exceptions, particularly connection reset errors. Log at
   * DEBUG level if it's a connection issue, ERROR level otherwise.
   */
  @ExceptionHandler(IOException.class)
  public ResponseEntity<Map<String, Object>> handleIOException(IOException ex) {
    String message = ex.getMessage();

    // Check if this is a client disconnection issue
    if (message != null && (message.contains("Connection reset by peer") || message.contains("Broken pipe")
        || message.contains("An established connection was aborted"))) {
      log.debug("Client connection issue: {}", message);
      return ResponseEntity.status(HttpStatus.REQUEST_TIMEOUT).build();
    }

    // For other IO exceptions, treat as server error
    log.error("IO Exception: {}", ex.getMessage(), ex);
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", getMessage("error.generic"));
    error.put("messageKey", "error.generic");
    error.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
  }

  /**
   * A controller/service threw {@code ResponseStatusException} to signal a specific,
   * intentional HTTP status (e.g. SCIM, import, MCP endpoints). Without this handler,
   * {@code ResponseStatusException} falls through to {@link #handleRuntimeException}
   * below (it extends {@code RuntimeException}) and every such response gets flattened
   * into a generic 500, discarding the status and reason the caller chose.
   */
  @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
  public ResponseEntity<Map<String, Object>> handleResponseStatusException(
      org.springframework.web.server.ResponseStatusException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("status", ex.getStatusCode().value());
    error.put("message", ex.getReason() != null ? ex.getReason() : getMessage("error.generic"));
    return ResponseEntity.status(ex.getStatusCode()).body(error);
  }

  @ExceptionHandler(RuntimeException.class)
  public ResponseEntity<Map<String, Object>> handleRuntimeException(RuntimeException ex) {
    log.error("Unexpected runtime exception: {}", ex.getMessage(), ex);
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", getMessage("error.generic"));
    error.put("messageKey", "error.generic");
    error.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<Map<String, Object>> handleHttpRequestMethodNotSupported(
      HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
    String requestUrl = request.getRequestURI();
    String method = request.getMethod();
    String queryString = request.getQueryString();
    String fullUrl = queryString != null ? requestUrl + "?" + queryString : requestUrl;
    
    // Bot/scanner probes: log at WARN without stack trace to reduce noise
    log.warn("HTTP 405 - Method: {}, URL: {}, Supported: {} [likely bot probe]", 
        method, fullUrl, String.join(", ", ex.getSupportedMethods() != null ? ex.getSupportedMethods() : new String[]{"UNKNOWN"}));
    
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", String.format("Request method '%s' is not supported for URL '%s'", method, requestUrl));
    error.put("requestedUrl", requestUrl);
    error.put("method", method);
    error.put("supportedMethods", ex.getSupportedMethods());
    error.put("status", HttpStatus.METHOD_NOT_ALLOWED.value());
    return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(error);
  }

  /**
   * Handle NoResourceFoundException – typically triggered by bots probing
   * non-existent static resources (e.g., /api/public). Log at WARN (no stack
   * trace) to keep logs clean.
   */
  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<Map<String, Object>> handleNoResourceFound(
      NoResourceFoundException ex, HttpServletRequest request) {
    log.warn("HTTP 404 - No resource: {} {} [likely bot probe]",
        request.getMethod(), request.getRequestURI());
    
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", "Resource not found");
    error.put("status", HttpStatus.NOT_FOUND.value());
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
    // Check if this is a wrapped client disconnection issue
    if (isClientDisconnectionException(ex)) {
      log.debug("Client disconnection detected in generic exception: {}", ex.getMessage());
      return ResponseEntity.status(HttpStatus.REQUEST_TIMEOUT).build();
    }

    log.error("Unexpected exception: {}", ex.getMessage(), ex);
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("message", getMessage("error.generic"));
    error.put("messageKey", "error.generic");
    error.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
  }

  /**
   * Check if an exception is related to client disconnection by examining the
   * exception chain and error messages for common client disconnection
   * indicators.
   */
  private boolean isClientDisconnectionException(Exception ex) {
    // Check the exception chain for client disconnection indicators
    Throwable cause = ex;
    while (cause != null) {
      // Check exception type
      if (cause instanceof ClientAbortException || cause instanceof java.net.SocketException
          || (cause instanceof IOException && isConnectionResetMessage(cause.getMessage()))) {
        return true;
      }

      // Check for common client disconnection messages
      String message = cause.getMessage();
      if (message != null && isConnectionResetMessage(message)) {
        return true;
      }

      cause = cause.getCause();
    }
    return false;
  }

  /** Check if a message indicates a client disconnection. */
  private boolean isConnectionResetMessage(String message) {
    if (message == null) {
      return false;
    }

    String lowerMessage = message.toLowerCase();
    return lowerMessage.contains("connection reset by peer") || lowerMessage.contains("broken pipe")
        || lowerMessage.contains("an established connection was aborted")
        || lowerMessage.contains("connection was forcibly closed") || lowerMessage.contains("socket closed")
        || lowerMessage.contains("client abort");
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, Object>> handleValidationExceptions(MethodArgumentNotValidException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("status", HttpStatus.BAD_REQUEST.value());

    Map<String, String> fieldErrors = new HashMap<>();
    ex.getBindingResult().getAllErrors().forEach((err) -> {
      String fieldName = ((FieldError) err).getField();
      String errorMessage = err.getDefaultMessage();
      fieldErrors.put(fieldName, errorMessage);
    });
    error.put("errors", fieldErrors);

    return ResponseEntity.badRequest().body(error);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<Map<String, Object>> handleConstraintViolationException(ConstraintViolationException ex) {
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("status", HttpStatus.BAD_REQUEST.value());

    String message = ex.getConstraintViolations().stream().map(ConstraintViolation::getMessage)
        .collect(Collectors.joining(", "));

    error.put("message", message);
    return ResponseEntity.badRequest().body(error);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<Map<String, Object>> handleTypeMismatchException(MethodArgumentTypeMismatchException ex) {
    log.warn("Type mismatch for parameter '{}': received '{}', expected type '{}'", ex.getName(), ex.getValue(),
        ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown");

    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("status", HttpStatus.BAD_REQUEST.value());

    String parameterName = ex.getName();
    String receivedValue = String.valueOf(ex.getValue());
    String expectedType = ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown";

    error.put("message", String.format("Invalid value '%s' for parameter '%s'. Expected a valid %s.", receivedValue,
        parameterName, expectedType));
    error.put("parameter", parameterName);
    error.put("invalidValue", receivedValue);
    error.put("expectedType", expectedType);

    return ResponseEntity.badRequest().body(error);
  }

  @ExceptionHandler(MissingRequestHeaderException.class)
  public ResponseEntity<Map<String, Object>> handleMissingRequestHeaderException(MissingRequestHeaderException ex) {
    log.warn("Missing required header: {}", ex.getHeaderName());

    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("status", HttpStatus.BAD_REQUEST.value());
    error.put("message", String.format("Missing required header: %s", ex.getHeaderName()));
    error.put("header", ex.getHeaderName());

    return ResponseEntity.badRequest().body(error);
  }

  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<Map<String, Object>> handleMissingServletRequestParameterException(
      MissingServletRequestParameterException ex) {
    log.warn("Missing required request parameter: {}", ex.getParameterName());

    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("status", HttpStatus.BAD_REQUEST.value());
    error.put("message", String.format("Missing required parameter: '%s'", ex.getParameterName()));
    error.put("parameter", ex.getParameterName());

    return ResponseEntity.badRequest().body(error);
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<Map<String, Object>> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex) {
    log.warn("File upload size exceeded: {}", ex.getMessage());

    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("status", HttpStatus.PAYLOAD_TOO_LARGE.value());
    error.put("message", "File size exceeds maximum allowed limit (10MB)");
    error.put("messageKey", "error.file.size.exceeded");

    return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(error);
  }

  @ExceptionHandler(MultipartException.class)
  public ResponseEntity<Map<String, Object>> handleMultipartException(MultipartException ex) {
    // Check if client disconnected during upload
    if (isClientDisconnectionException(ex)) {
      log.debug("Client disconnected during file upload: {}", ex.getMessage());
      return ResponseEntity.status(HttpStatus.REQUEST_TIMEOUT).build();
    }

    // Check for malformed stream (incomplete upload or bot probe sending truncated multipart).
    // The outer MultipartException message is generic; the actual cause text is in the chain.
    String message = ex.getMessage();
    if (isMalformedMultipartCause(ex)) {
      log.warn("Incomplete/malformed multipart upload (possible bot probe): {}", message);

      Map<String, Object> error = new HashMap<>();
      error.put("timestamp", LocalDateTime.now());
      error.put("status", HttpStatus.BAD_REQUEST.value());
      error.put("message", "File upload was incomplete. Please try again.");
      error.put("messageKey", "error.file.upload.incomplete");

      return ResponseEntity.badRequest().body(error);
    }

    log.warn("Multipart request parsing failed: {}", message);
    
    Map<String, Object> error = new HashMap<>();
    error.put("timestamp", LocalDateTime.now());
    error.put("status", HttpStatus.BAD_REQUEST.value());
    error.put("message", "Failed to process file upload. Please check the file and try again.");
    error.put("messageKey", "error.file.upload.failed");

    return ResponseEntity.badRequest().body(error);
  }

  /**
   * Traverses the full exception cause chain to detect a malformed/truncated
   * multipart stream, which is the fingerprint of bot probes that send a valid
   * Content-Type: multipart/form-data header but an incomplete body.
   */
  private boolean isMalformedMultipartCause(Throwable ex) {
    Throwable cause = ex;
    while (cause != null) {
      String msg = cause.getMessage();
      if (msg != null && (msg.contains("Stream ended unexpectedly")
          || msg.contains("MalformedStreamException")
          || msg.contains("stream ended unexpectedly"))) {
        return true;
      }
      if (cause.getClass().getSimpleName().contains("MalformedStreamException")) {
        return true;
      }
      cause = cause.getCause();
    }
    return false;
  }
}
