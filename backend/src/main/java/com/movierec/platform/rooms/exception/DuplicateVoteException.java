package com.movierec.platform.rooms.exception;

public class DuplicateVoteException extends RuntimeException {

    public DuplicateVoteException() {
        super("Вы уже проголосовали за этот фильм");
    }
}
