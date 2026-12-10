package com.movierec.platform.rooms.exception;

public class DeckMovieMismatchException extends RuntimeException {

    public DeckMovieMismatchException() {
        super("Фильм не принадлежит колоде комнаты");
    }
}
