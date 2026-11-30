package com.slipshelf.warranty.security;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class AccountService {
    private static final Duration ACCESS_TOKEN_LIFETIME = Duration.ofMinutes(30);

    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwtEncoder;
    private final AuthenticationManager authenticationManager;

    AccountService(AccountRepository accounts, PasswordEncoder passwords, JwtEncoder jwtEncoder) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.jwtEncoder = jwtEncoder;

        // Find credentials by email and use the stable account ID as the authenticated principal.
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(email -> accounts.findByEmail(email)
                .map(account -> User.withUsername(account.id().toString())
                        .password(account.passwordHash())
                        .roles("USER")
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Account not found.")));
        provider.setPasswordEncoder(passwords);
        this.authenticationManager = new ProviderManager(provider);
    }

    TokenResponse register(String email, String password) {
        Account account = new Account(normalizeEmail(email), passwords.encode(password));
        try {
            accounts.saveAndFlush(account);
        } catch (DataIntegrityViolationException failure) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account already exists for this email.");
        }
        return issueToken(account.id().toString());
    }

    TokenResponse login(String email, String password) {
        try {
            var identity = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(normalizeEmail(email), password));
            return issueToken(identity.getName());
        } catch (BadCredentialsException failure) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
    }

    public Optional<String> findEmailForSubject(String subject) {
        if (subject == null) {
            return Optional.empty();
        }
        UUID accountId;
        try {
            accountId = UUID.fromString(subject);
        } catch (IllegalArgumentException invalidSubject) {
            return Optional.empty();
        }
        return accounts.findById(accountId).map(Account::email);
    }

    public Optional<String> findSubjectForEmail(String email) {
        return accounts.findByEmail(normalizeEmail(email)).map(account -> account.id().toString());
    }

    private TokenResponse issueToken(String subject) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(ACCESS_TOKEN_LIFETIME);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(AccountAccessConfiguration.ISSUER)
                .subject(subject)
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();
        var parameters = JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims);
        return new TokenResponse(jwtEncoder.encode(parameters).getTokenValue(), expiresAt);
    }

    private String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    record TokenResponse(String accessToken, Instant expiresAt) {}
}
