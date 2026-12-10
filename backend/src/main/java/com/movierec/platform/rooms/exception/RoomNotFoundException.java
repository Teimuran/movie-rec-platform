package com.movierec.platform.rooms.exception;

public class RoomNotFoundException extends RuntimeException {

    public RoomNotFoundException(String code) {
        super("Комната с кодом " + code + " не найдена");
    }
}
