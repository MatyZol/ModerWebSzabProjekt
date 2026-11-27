package hu.unideb.playthroughtracker.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Entity
@Table(name = "play_sessions")
public class PlaySession {

    protected PlaySession() {}

    public PlaySession(LocalDate sessionDate, Integer durationMinutes, String progressionNote, Integer achievementsUnlocked) {
        this.sessionDate = sessionDate;
        this.durationMinutes = durationMinutes;
        this.progressionNote = progressionNote;
        this.achievementsUnlocked = achievementsUnlocked != null ? achievementsUnlocked : 0;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "playthrough_id", nullable = false)
    private Playthrough playthrough;

    @Column(nullable = false)
    private LocalDate sessionDate;

    @Column(nullable = false)
    private Integer durationMinutes;

    @Column(nullable = false,length = 500)
    private String progressionNote;

    @Column(nullable = false)
    private Integer achievementsUnlocked = 0;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;


    public Long getId() {
        return id;
    }

    public Playthrough getPlaythrough() {
        return playthrough;
    }

    public LocalDate getSessionDate() {
        return sessionDate;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public String getProgressionNote() {
        return progressionNote;
    }

    public Integer getAchievementsUnlocked() {
        return achievementsUnlocked;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }


    public void setSessionDate(LocalDate sessionDate) {
        this.sessionDate = sessionDate;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public void setProgressionNote(String progressionNote) {
        this.progressionNote = progressionNote;
    }

    public void setAchievementsUnlocked(Integer achievementsUnlocked) {
        this.achievementsUnlocked = achievementsUnlocked != null ? achievementsUnlocked : 0;
    }

    void setPlaythrough(Playthrough playthrough) {
        this.playthrough = playthrough;
    }

    @PrePersist
    @PreUpdate
    void updateTimestamp() {
        this.updatedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public String getEtagValue() {
        long ver = version != null ? version : 0L;
        return "session-" + id + "-v" + ver;
    }
}
