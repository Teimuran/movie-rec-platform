package com.movierec.platform.tracking.exception;

public class MovieNotInListException extends RuntimeException {

    public MovieNotInListException(Long movieId) {
        super("Фильм с id " + movieId + " отсутствует в списках пользователя");
    }
}
