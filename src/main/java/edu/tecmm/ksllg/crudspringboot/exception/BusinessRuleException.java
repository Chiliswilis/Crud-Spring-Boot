package edu.tecmm.ksllg.crudspringboot.exception;

/** Operación no permitida por una regla de negocio. Se traduce a HTTP 400. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
