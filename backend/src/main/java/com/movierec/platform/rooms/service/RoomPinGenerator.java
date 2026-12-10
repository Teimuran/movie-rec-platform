package com.movierec.platform.rooms.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Generates human-friendly 4-character PIN codes without ambiguous 0/O, 1/I
 * characters.
 */
@Component
public class RoomPinGenerator {

    static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int PIN_LENGTH = 4;

    private final SecureRandom random = new SecureRandom();

    public String generate() {
        StringBuilder pin = new StringBuilder(PIN_LENGTH);
        for (int i = 0; i < PIN_LENGTH; i++) {
            pin.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return pin.toString();
    }
}
