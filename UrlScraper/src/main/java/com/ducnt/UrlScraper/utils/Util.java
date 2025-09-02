package com.ducnt.UrlScraper.utils;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.UtilityClass;

import java.util.Random;

@UtilityClass
public class Util {
    public static long randomSleepTime(Random random) {
        return (long) (random.nextDouble() * 2000 + 2000);
    }
}
