package com.erp.rh.commun.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "erp.security.jwt")
public record JwtProperties(
        String secret,
        long expirationMs
) {}
