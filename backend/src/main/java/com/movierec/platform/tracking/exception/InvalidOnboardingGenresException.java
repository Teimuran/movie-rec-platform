package com.movierec.platform.tracking.exception;

public class InvalidOnboardingGenresException extends RuntimeException {

    public InvalidOnboardingGenresException() {
        super("Список любимых жанров не должен быть пустым");
    }
}
