package com.photon.webautomation.core.driver;

import com.photon.webautomation.core.exceptions.FrameworkException;

import java.util.Arrays;

/**
 * WHY AN ENUM AND NOT A STRING:
 * an invalid browser name fails at startup with a readable message listing the
 * valid values, instead of falling through to a null driver forty steps later.
 */
public enum BrowserType {

    CHROME,
    FIREFOX,
    EDGE,
    SAFARI;

    public static BrowserType from(String value) {
        return Arrays.stream(values())
                .filter(b -> b.name().equalsIgnoreCase(value == null ? "" : value.trim()))
                .findFirst()
                .orElseThrow(() -> new FrameworkException(
                        "Unsupported browser '" + value + "'. Valid values: " + Arrays.toString(values())));
    }
}
