package com.slipshelf.warranty.purchase;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/deadlines")
public class PurchaseDeadlineController {
    private final PurchaseService purchaseService;

    public PurchaseDeadlineController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @GetMapping("/upcoming")
    public List<PurchaseDeadlineResponse> listUpcomingDeadlines(
            @AuthenticationPrincipal Jwt token,
            @RequestParam("from") @DateTimeFormat(pattern = "uuuu-MM-dd") LocalDate fromDate) {
        return purchaseService.listUpcomingDeadlines(token.getSubject(), fromDate);
    }
}
