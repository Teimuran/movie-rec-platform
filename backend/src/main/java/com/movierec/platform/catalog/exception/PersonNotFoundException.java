package com.movierec.platform.catalog.exception;

public class PersonNotFoundException extends RuntimeException {

    public PersonNotFoundException(Long personId) {
        super("Персона с id " + personId + " не найдена");
    }
}
