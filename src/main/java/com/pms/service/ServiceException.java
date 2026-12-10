package com.pms.service;

/**
 * A business rule or validation problem with a message that is safe to show
 * in a dialog. The technical cause (if any) is kept for the log, never shown.
 */
public class ServiceException extends Exception {

    public ServiceException(String userMessage) {
        super(userMessage);
    }

    public ServiceException(String userMessage, Throwable cause) {
        super(userMessage, cause);
    }
}
