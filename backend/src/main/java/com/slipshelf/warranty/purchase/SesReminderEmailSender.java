package com.slipshelf.warranty.purchase;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.MailSendException;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sesv2.SesV2Client;
import software.amazon.awssdk.services.sesv2.model.SendEmailRequest;

import java.time.Duration;

@Component
@Profile("ses-mail")
class SesReminderEmailSender implements ReminderEmailSender {
    private final SesV2Client client;
    private final String from;
    private final String testRecipient;

    SesReminderEmailSender(@Value("${app.reminders.email.ses.region}") String region,
                           @Value("${app.reminders.email.ses.from}") String from,
                           @Value("${app.reminders.email.test-recipient}") String testRecipient) {
        this.from = from.strip();
        this.testRecipient = testRecipient.strip();
        if (this.from.isEmpty() || this.testRecipient.isEmpty()) {
            throw new IllegalArgumentException("SES_FROM_EMAIL and SES_TEST_RECIPIENT must be set for ses-mail.");
        }
        client = SesV2Client.builder()
                .region(Region.of(region))
                .overrideConfiguration(config -> config
                        .apiCallTimeout(Duration.ofSeconds(8))
                        .retryStrategy(retry -> retry.maxAttempts(1)))
                .build();
    }

    @Override
    public void send(String recipient, String subject, String body) {
        if (!testRecipient.equalsIgnoreCase(recipient)) {
            throw new MailSendException("The SES sandbox recipient must match SES_TEST_RECIPIENT.");
        }
        var request = SendEmailRequest.builder()
                .fromEmailAddress(from)
                .destination(destination -> destination.toAddresses(recipient))
                .content(content -> content.simple(message -> message
                        .subject(text -> text.data(subject).charset("UTF-8"))
                        .body(messageBody -> messageBody.text(text -> text.data(body).charset("UTF-8")))))
                .build();
        try {
            client.sendEmail(request);
        } catch (SdkException failure) {
            throw new MailSendException("Amazon SES could not send the reminder.", failure);
        }
    }

    @PreDestroy
    void close() {
        client.close();
    }
}
