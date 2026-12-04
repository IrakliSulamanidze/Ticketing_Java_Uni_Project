package com.ticketing.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.time.LocalDateTime;

// writes every message to notifications.log instead of sending real emails
@Component
public class FileNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(FileNotificationSender.class);

    private final String fileName;

    public FileNotificationSender() {
        this("notifications.log");
    }

    // the tests give a temporary file here
    public FileNotificationSender(String fileName) {
        this.fileName = fileName;
    }

    @Override
    public void send(String to, String subject, String text) {
        // true means append, so the old messages stay in the file
        try (PrintWriter out = new PrintWriter(new FileOutputStream(fileName, true))) {
            out.println(LocalDateTime.now().withNano(0) + " to " + to + " | " + subject + " | " + text);
        } catch (FileNotFoundException e) {
            // a message we could not write should not cancel the order, so we only log it
            log.error("Could not write notification to {}", fileName, e);
        }
    }
}
