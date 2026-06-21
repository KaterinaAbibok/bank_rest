package com.bankcards.exception;

public class CardNotFoundException extends RuntimeException {

    public CardNotFoundException(Long id) {
        super("Card not found: " + id);
    }

    public CardNotFoundException(String message) {
        super(message);
    }
}
