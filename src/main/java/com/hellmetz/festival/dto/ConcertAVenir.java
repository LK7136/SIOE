package com.hellmetz.festival.dto;
import java.time.LocalDateTime;


public record ConcertAVenir(
        LocalDateTime debut,
        String nomGroupe,
        String nomScene) {
}