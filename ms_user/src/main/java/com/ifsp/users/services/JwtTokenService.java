package com.ifsp.users.services;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

@Service
public class JwtTokenService {

    private static final String SECRET_KEY = "4Z^XrroxR@dWxqf$mTTKwW$!@#qGr4P";
    private static final String ISSUER = "secrets-api";
    private static final String TIMEZONE = "America/Sao_Paulo";
    private static final int TOKEN_EXPIRATION_HOURS = 4;

    public String generateToken(UserDetailsImpl userDetails) {
        try {
            Algorithm algorithm = Algorithm.HMAC256(SECRET_KEY);

            return JWT.create()
                    .withIssuer(ISSUER)
                    .withIssuedAt(now())
                    .withExpiresAt(expiration())
                    .withSubject(userDetails.getUsername())
                    .sign(algorithm);

        } catch (JWTCreationException e) {
            throw new JWTCreationException("Erro ao gerar token JWT", e);
        }
    }

    public String getSubjectFromToken(String token) {
        try {
            Algorithm algorithm = Algorithm.HMAC256(SECRET_KEY);

            return JWT.require(algorithm)
                    .withIssuer(ISSUER)
                    .build()
                    .verify(token)
                    .getSubject();

        } catch (JWTVerificationException e) {
            throw new JWTVerificationException("Token JWT inválido ou expirado");
        }
    }

    private Instant now() {
        return ZonedDateTime.now(ZoneId.of(TIMEZONE)).toInstant();
    }

    private Instant expiration() {
        return ZonedDateTime.now(ZoneId.of(TIMEZONE)).plusHours(TOKEN_EXPIRATION_HOURS).toInstant();
    }
}
