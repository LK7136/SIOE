
package com.hellmetz.festival.security;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class DetecteurForceBrute {

    private static final int MAX_ECHECS = 5;
    private static final Duration FENETRE = Duration.ofMinutes(5);

    private final ConcurrentMap<String, Deque<Instant>> tentatives =
            new ConcurrentHashMap<>();

    public boolean enregistrerEchec(String ip, Instant instant) {

        Deque<Instant> echecs = tentatives.computeIfAbsent(
                ip, cle -> new ArrayDeque<>()
        );

        synchronized (echecs) {

            Instant limite = instant.minus(FENETRE);

            // Supprime les échecs qui sont trop anciens
            while (!echecs.isEmpty()
                    && echecs.peekFirst().isBefore(limite)) {
                echecs.removeFirst();
            }

            // Enregistre le nouvel échec
            echecs.addLast(instant);

            // Alerte uniquement au cinquième échec
            return echecs.size() == MAX_ECHECS;
        }
    }

    public void reinitialiser(String ip) {

        Deque<Instant> echecs = tentatives.get(ip);

        if (echecs != null) {
            synchronized (echecs) {
                echecs.clear();
            }
        }
    }
}
