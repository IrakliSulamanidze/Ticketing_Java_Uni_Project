package com.ticketing.service;

// now it writes to a text file, later it could send real emails
public interface NotificationSender {

    void send(String to, String subject, String text);
}
