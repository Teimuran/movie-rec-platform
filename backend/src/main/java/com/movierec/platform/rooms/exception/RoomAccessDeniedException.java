package com.movierec.platform.rooms.exception;

public class RoomAccessDeniedException extends RuntimeException {

    public RoomAccessDeniedException() {
        super("Доступ к колоде разрешён только участникам комнаты");
    }
}
