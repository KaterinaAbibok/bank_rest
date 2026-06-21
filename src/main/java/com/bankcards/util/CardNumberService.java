package com.bankcards.util;

import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;

@Service
public class CardNumberService {

    public String generate() {
        StringBuilder sb = new StringBuilder("4000");
        while (sb.length() < 16) {
            sb.append(ThreadLocalRandom.current().nextInt(10));
        }
        return sb.toString();
    }

    public String mask(String number) {
        return "**** **** **** "
                + number.substring(number.length() - 4);
    }

}
