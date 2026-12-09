package com.movierec.platform.catalog.exception;

public class CollectionNotFoundException extends RuntimeException {

    public CollectionNotFoundException(Long collectionId) {
        super("Подборка с id " + collectionId + " не найдена");
    }
}
