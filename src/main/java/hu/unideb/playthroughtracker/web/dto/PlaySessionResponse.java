package hu.unideb.playthroughtracker.web.dto;

import hu.unideb.playthroughtracker.domain.PlaySession;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.server.core.Relation;

import java.time.Instant;
import java.time.LocalDate;

@Relation(collectionRelation = "sessions", itemRelation = "session")
@Schema(description = "Egy játékalkalom (session) reprezentációja")
public record PlaySessionResponse(
        @Schema(description = "Játékalkalom azonosító", example = "1")
        Long id,
        @Schema(description = "Szülő végigjátszás azonosítója", example = "1")
        Long playthroughId,
        @Schema(description = "Játékalkalom dátuma", example = "2026-10-12")
        LocalDate sessionDate,
        @Schema(description = "Időtartam percben", example = "135")
        Integer durationMinutes,
        @Schema(description = "Haladási jegyzet")
        String progressionNote,
        @Schema(description = "Feloldott achievementek száma", example = "2")
        Integer achievementsUnlocked,
        @Schema(description = "Utolsó módosítás időpontja (UTC)")
        Instant updatedAt
) {
    public static PlaySessionResponse fromEntity(PlaySession session) {
        return new PlaySessionResponse(
                session.getId(),
                session.getPlaythrough().getId(),
                session.getSessionDate(),
                session.getDurationMinutes(),
                session.getProgressionNote(),
                session.getAchievementsUnlocked(),
                session.getUpdatedAt()
        );
    }
}
