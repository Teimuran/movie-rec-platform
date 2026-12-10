package com.movierec.platform.rooms.exception;

public class RoomClosedException extends RuntimeException {

    public RoomClosedException() {
        super("Сессия комнаты уже завершена или истекла");
    }
}
