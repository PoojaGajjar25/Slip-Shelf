package com.slipshelf.warranty.purchase;

interface ReminderEmailSender {
    void send(String recipient, String subject, String body);
}
