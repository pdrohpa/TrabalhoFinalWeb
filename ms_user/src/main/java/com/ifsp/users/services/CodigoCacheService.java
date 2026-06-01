package com.ifsp.users.services;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CodigoCacheService {

    private record EntradaCache(String codigo, Instant expiracao) {}

    private final Map<String, EntradaCache> cache = new ConcurrentHashMap<>();

    private static final long EXPIRACAO_MILLIS = 5 * 60 * 1000L;

    public void armazenar(String email, String codigo) {
        Instant expiracao = Instant.now().plusMillis(EXPIRACAO_MILLIS);
        cache.put(email, new EntradaCache(codigo, expiracao));
    }
    
    public String obter(String email) {
        EntradaCache entrada = cache.get(email);
        if (entrada == null) return null;
        if (Instant.now().isAfter(entrada.expiracao())) {
            cache.remove(email);
            return null;
        }
        return entrada.codigo();
    }

    public void remover(String email) {
        cache.remove(email);
    }

    @Scheduled(fixedDelay = 60_000)
    public void limparExpirados() {
        Instant agora = Instant.now();
        cache.entrySet().removeIf(e -> agora.isAfter(e.getValue().expiracao()));
    }
}
