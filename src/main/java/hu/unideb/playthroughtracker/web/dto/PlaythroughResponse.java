package hu.unideb.playthroughtracker.web.dto;

import hu.unideb.playthroughtracker.domain.Playthrough;
import hu.unideb.playthroughtracker.domain.PlaythroughStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.time.Instant;
import java.time.LocalDate;

@Relation(collectionRelation = "playthroughs", itemRelation = "playthrough")
@Schema(description = "Egy felhasználó végigjátszásának reprezentációja összefoglaló statisztikákkal")
public record PlaythroughResponse(
        @Schema(description = "Végigjátszás azonosító", example = "1")
        Long id,
        @Schema(description = "Kapcsolódó játék azonosítója", example = "1")
        Long gameId,
        @Schema(description = "Kapcsolódó játék címe", example = "Elden Ring")
        String gameTitle,
        @Schema(description = "Kapcsolódó játék platformja", example = "PC")
        String gamePlatform,
        @Schema(description = "Tulajdonos felhasználóneve", example = "player1")
        String ownerUsername,
        @Schema(description = "Végigjátszás elnevezése", example = "First Blind Dexterity Run")
        String runTitle,
        @Schema(description = "Aktuális állapot", example = "PLAYING")
        PlaythroughStatus status,
        @Schema(description = "Nehézségi szint", example = "Standard")
        String difficulty,
        @Schema(description = "Értékelés (1–10)", example = "9")
        Integer rating,
        @Schema(description = "Személyes jegyzet")
        String notes,
        @Schema(description = "Kezdés dátuma")
        LocalDate startedAt,
        @Schema(description = "Befejezés dátuma")
        LocalDate completedAt,
        @Schema(description = "Rögzített játékalkalmak száma", example = "2")
        int sessionCount,
        @Schema(description = "Összes játszott idő percben", example = "315")
        int totalPlayedMinutes,
        @Schema(description = "Utolsó módosítás időpontja (UTC)")
        Instant updatedAt
) {
    public static PlaythroughResponse fromEntity(Playthrough pt) {
        return new PlaythroughResponse(
                pt.getId(),
                pt.getGame().getId(),
                pt.getGame().getTitle(),
                pt.getGame().getPlatform(),
                pt.getOwnerUsername(),
                pt.getRunTitle(),
                pt.getStatus(),
                pt.getDifficulty(),
                pt.getRating(),
                pt.getNotes(),
                pt.getStartedAt(),
                pt.getCompletedAt(),
                pt.getSessionCount(),
                pt.getTotalPlayedMinutes(),
                pt.getUpdatedAt()
        );
    }
}
