package com.slipshelf.warranty.purchase;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
class PurchaseNotificationController {
    private final PurchaseReminderService reminders;

    PurchaseNotificationController(PurchaseReminderService reminders) {
        this.reminders = reminders;
    }

    @GetMapping
    List<PurchaseNotificationResponse> listNotifications(@AuthenticationPrincipal Jwt token) {
        return reminders.listNotifications(token.getSubject());
    }
}
