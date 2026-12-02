package hu.unideb.playthroughtracker.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

@Schema(description = "Új játékalkalom rögzítésére vagy módosítására szolgáló kérés")
public record PlaySessionRequest(
        @Schema(description = "A játékalkalom dátuma", example = "2026-11-25")
        @NotNull(message = "A játékalkalom dátuma kötelező.")
        LocalDate sessionDate,

        @Schema(description = "Időtartam percben (1–1440)", example = "95")
        @NotNull(message = "Az időtartam (durationMinutes) kötelező.")
        @Min(value = 1, message = "Az időtartam legalább 1 perc legyen.")
        @Max(value = 1440, message = "Egy alkalom legfeljebb 1440 perc (24 óra) lehet.")
        Integer durationMinutes,

        @Schema(description = "Haladási jegyzet", example = "Rennala legyőzése a Raya Lucaria akadémián.")
        @NotBlank(message = "A haladási jegyzet (progressionNote) kötelező.")
        @Size(max = 500)
        String progressionNote,

        @Schema(description = "Feloldott trófeák/achievementek száma (alapértelmezett: 0)", example = "1")
        @Min(value = 0, message = "Az achievementek száma nem lehet negatív.")
        Integer achievementsUnlocked
) {
}
