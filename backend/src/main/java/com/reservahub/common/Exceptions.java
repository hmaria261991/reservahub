package com.reservahub.common;

/**
 * Excepciones de dominio. Cada una se traduce a un código HTTP en {@link GlobalExceptionHandler},
 * así los servicios no conocen nada de HTTP.
 */
public final class Exceptions {

    private Exceptions() {}

    /** 404 */
    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String message) { super(message); }
    }

    /** 409: el recurso existe pero el estado actual impide la operación (p. ej. horario ocupado). */
    public static class ConflictException extends RuntimeException {
        public ConflictException(String message) { super(message); }
    }

    /** 422: la petición es sintácticamente válida pero rompe una regla de negocio. */
    public static class BusinessRuleException extends RuntimeException {
        public BusinessRuleException(String message) { super(message); }
    }
}
