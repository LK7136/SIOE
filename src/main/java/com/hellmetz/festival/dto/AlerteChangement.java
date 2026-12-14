package com.hellmetz.festival.dto;

public record AlerteChangement(
        String nomScene,
        String concertAvant,
        String concertApres,
        long ecartMinutes) {
}
