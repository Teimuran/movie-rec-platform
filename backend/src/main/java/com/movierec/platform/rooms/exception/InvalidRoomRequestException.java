package com.movierec.platform.rooms.exception;

public class InvalidRoomRequestException extends RuntimeException {

    public InvalidRoomRequestException(String message) {
        super(message);
    }
}
