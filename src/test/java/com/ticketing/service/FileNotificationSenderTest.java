package com.ticketing.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileNotificationSenderTest {

    @TempDir
    Path folder;

    @Test
    void messagesAreAddedToTheFile() throws IOException {
        // arrange
        Path file = folder.resolve("notifications.log");
        FileNotificationSender sender = new FileNotificationSender(file.toString());

        // act
        sender.send("anna@example.com", "Your tickets for Indie Night", "Order ORD-00001, 2 tickets");
        sender.send("ben@example.com", "Ticket cancelled", "Ticket ORD-00002-1 was cancelled");

        // assert
        String text = Files.readString(file);
        assertEquals(2, text.lines().count());
        assertTrue(text.contains("to anna@example.com | Your tickets for Indie Night"));
    }

    @Test
    void fileThatCannotBeOpenedDoesNotCrash() {
        // a folder is not a file, so opening it throws FileNotFoundException inside send()
        FileNotificationSender sender = new FileNotificationSender(folder.toString());

        assertDoesNotThrow(() -> sender.send("anna@example.com", "Test", "Test"));
    }
}
