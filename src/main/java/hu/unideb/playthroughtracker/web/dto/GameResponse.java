package hu.unideb.playthroughtracker.web.dto;

import hu.unideb.playthroughtracker.domain.Game;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.time.Instant;

@Relation(collectionRelation = "games", itemRelation = "game")
@Schema(description = "A videójáték-katalógus egy elemének reprezentációja")
public record GameResponse(
        @Schema(description = "Egyedi játék azonosító", example = "1")
        Long id,
        @Schema(description = "A játék címe", example = "Elden Ring")
        String title,
        @Schema(description = "Fejlesztő stúdió", example = "FromSoftware")
        String developer,
        @Schema(description = "Műfaj", example = "Action RPG")
        String genre,
        @Schema(description = "Platform", example = "PC")
        String platform,
        @Schema(description = "Megjelenés éve", example = "2022")
        Integer releaseYear,
        @Schema(description = "Becsült végigjátszási idő órában", example = "60")
        Integer estimatedHours,
        @Schema(description = "Játék leírása")
        String description,
        @Schema(description = "Utolsó módosítás időpontja (UTC)")
        Instant updatedAt
) {
    public static GameResponse fromEntity(Game game) {
        return new GameResponse(
                game.getId(),
                game.getTitle(),
                game.getDeveloper(),
                game.getGenre(),
                game.getPlatform(),
                game.getReleaseYear(),
                game.getEstimatedHours(),
                game.getDescription(),
                game.getUpdatedAt()
        );
    }
}
