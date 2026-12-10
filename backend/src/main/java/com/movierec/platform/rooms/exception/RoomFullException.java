package com.movierec.platform.rooms.exception;

public class RoomFullException extends RuntimeException {

    public RoomFullException() {
        super("В комнате достигнут максимум участников (6 человек)");
    }
}
