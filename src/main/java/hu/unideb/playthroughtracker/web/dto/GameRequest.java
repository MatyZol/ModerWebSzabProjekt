package hu.unideb.playthroughtracker.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

@Schema(description = "Új videójáték létrehozására vagy teljes módosítására szolgáló kérés")
public record GameRequest(
        @Schema(description = "a játék címe", example = "Hades II")
        @NotBlank(message = "A játék címe kötelező.")
        @Size(max = 150,message = "A játék címe legfeljebb 150 karakter lehet.")
        String title,

        @Schema(description = "A fejlesztői stúdió neve",example = "Supergiant Games")
        @NotBlank(message = "A fejlesztő megadása kötelező.")
        @Size(max = 120)
        String developer,

        @Schema(description = "Műfaj", example = "Roguelike")
        @NotBlank(message = "A műfaj megadása kötelező")
        @Size(max = 80)
        String genre,

        @Schema(description = "Platform", example = "PC")
        @NotBlank(message = "A platform megadása kötelező")
        @Size(max = 80)
        String platform,

        @Schema(description = "Megjelenés éve", example = "2025")
        @NotNull(message = "A megjelenési év kötelező.")
        @Min(value = 1970, message = "A megjelenési év legalább 1970 legyen.")
        @Max(value = 2035, message = "A megjelenési év legfeljebb 2035 lehet.")
        Integer releaseYear,

        @Schema(description = "Becsült végigjátszási idő órában (opcionális)", example = "30")
        @Positive(message = "A becsült játékidő pozitív szám legyen.")
        Integer estimatedHours,

        @Schema(description = "Rövid leírás a játékról", example = "A Hades folytatása Melinoë főszereplésével.")
        @Size(max = 1000)
        String description
) {
}
