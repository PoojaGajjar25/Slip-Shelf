package com.slipshelf.warranty.purchase;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping(PurchaseController.PURCHASES_PATH + "/{id}/receipt")
class PurchaseReceiptController {
    private final PurchaseReceiptService receipts;

    PurchaseReceiptController(PurchaseReceiptService receipts) {
        this.receipts = receipts;
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    PurchaseReceipt.Metadata upload(@AuthenticationPrincipal Jwt token, @PathVariable("id") long id,
                                    @RequestPart("file") MultipartFile file) {
        return receipts.upload(token.getSubject(), id, file);
    }

    @GetMapping
    ResponseEntity<byte[]> download(@AuthenticationPrincipal Jwt token, @PathVariable("id") long id) {
        PurchaseReceiptService.Download receipt = receipts.download(token.getSubject(), id);
        String disposition = ContentDisposition.attachment()
                .filename(receipt.metadata().fileName(), StandardCharsets.UTF_8)
                .build().toString();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(receipt.metadata().contentType()))
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .body(receipt.bytes());
    }
}
