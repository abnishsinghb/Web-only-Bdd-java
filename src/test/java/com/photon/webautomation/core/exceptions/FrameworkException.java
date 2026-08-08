package com.photon.webautomation.core.exceptions;

/**
 * Unchecked wrapper for anything the framework itself fails at.
 *
 * WHY: step definitions and page objects should never contain try/catch noise for
 * IOException / SQLException. We wrap once, with a message that names the FRAMEWORK
 * OPERATION that failed, so a report reader sees
 *   "Failed to read test data file: users.json"
 * rather than a raw stack trace from three layers down.
 */
public class FrameworkException extends RuntimeException {

    public FrameworkException(String message) {
        super(message);
    }

    public FrameworkException(String message, Throwable cause) {
        super(message, cause);
    }
}
