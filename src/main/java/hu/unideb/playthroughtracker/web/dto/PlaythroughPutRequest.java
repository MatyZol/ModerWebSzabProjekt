package hu.unideb.playthroughtracker.web.dto;

import hu.unideb.playthroughtracker.domain.PlaythroughStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

@Schema(description = "Meglévő végigjátszás teljes cseréjére szolgáló PUT kérés")
public record PlaythroughPutRequest(
        @Schema(description = "A játék azonosítója", example = "1")
        @NotNull(message = "A játék azonosítója (gameId) kötelező.")
        Long gameId,

        @Schema(description = "A végigjátszás elnevezése", example = "100% Platinum Run")
        @NotBlank(message = "A végigjátszás címe (runTitle) kötelező.")
        @Size(max = 150)
        String runTitle,

        @Schema(description = "Végigjátszás állapota (PUT esetén kötelező)", example = "PLAYING")
        @NotNull(message = "Az állapot (status) megadása PUT esetén kötelező.")
        PlaythroughStatus status,

        @Schema(description = "Nehézségi szint", example = "Standard")
        @NotBlank(message = "A nehézségi szint megadása kötelező.")
        @Size(max = 60)
        String difficulty,

        @Schema(description = "Értékelés 1–10 között (opcionális)", example = "10")
        @Min(value = 1, message = "Az értékelés legalább 1 legyen.")
        @Max(value = 10, message = "Az értékelés legfeljebb 10 lehet.")
        Integer rating,

        @Schema(description = "Személyes jegyzet (opcionális)")
        @Size(max = 2000)
        String notes,

        @Schema(description = "Kezdés dátuma (opcionális)")
        LocalDate startedAt,

        @Schema(description = "Befejezés dátuma (opcionális)")
        LocalDate completedAt
) {

}
