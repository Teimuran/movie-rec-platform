package com.movierec.platform.catalog.exception;

public class MovieNotFoundException extends RuntimeException {

    public MovieNotFoundException(Long movieId) {
        super("Фильм с id " + movieId + " не найден");
    }
}
