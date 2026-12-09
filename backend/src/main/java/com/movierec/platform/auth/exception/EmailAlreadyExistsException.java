package com.movierec.platform.auth.exception;

public class EmailAlreadyExistsException extends RuntimeException {

    public EmailAlreadyExistsException(String email) {
        super("Аккаунт с email '" + email + "' уже существует");
    }
}
