package hu.unideb.playthroughtracker.web.dto;

import hu.unideb.playthroughtracker.domain.PlaythroughStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

@Schema(description = "Új végigjátszás létrehozására szolgáló kérés")
public record PlaythroughCreateRequest(
        @Schema(description = "A játék azonosítója a katalógusból", example = "1")
        @NotNull(message = "A játék azonosítója (gameId) kötelező.")
        Long gameId,

        @Schema(description = "A végigjátszás elnevezése", example = "No-Hit Boss Challenge")
        @NotBlank(message = "A végigjátszás címe (runTitle) kötelező.")
        @Size(max = 150)
        String runTitle,

        @Schema(description = "Kezdő állapot (opcionális, alapértelmezett: BACKLOG)", example = "PLAYING")
        PlaythroughStatus status,

        @Schema(description = "Nehézségi szint", example = "Hardcore")
        @NotBlank(message = "A nehézségi szint megadása kötelező.")
        @Size(max = 60)
        String difficulty,

        @Schema(description = "Értékelés 1–10 között (opcionális)", example = "9")
        @Min(value = 1, message = "Az értékelés legalább 1 legyen.")
        @Max(value = 10, message = "Az értékelés legfeljebb 10 lehet.")
        Integer rating,

        @Schema(description = "Személyes jegyzet (opcionális)", example = "Csak karddal játszom végig.")
        @Size(max = 2000)
        String notes,

        @Schema(description = "Kezdés dátuma (opcionális)", example = "2026-11-20")
        LocalDate startedAt,

        @Schema(description = "Befejezés dátuma (opcionális)", example = "2026-12-01")
        LocalDate completedAt
) {
}
