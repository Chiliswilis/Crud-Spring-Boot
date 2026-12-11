package edu.tecmm.ksllg.crudspringboot.exception;

/** Se traduce a HTTP 409 (por ejemplo, usuario o email ya registrados). */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
