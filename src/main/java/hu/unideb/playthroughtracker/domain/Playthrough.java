package hu.unideb.playthroughtracker.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;
import java.util.List;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;

@Entity
@Table(name = "playthroughs")
public class Playthrough {

    protected Playthrough() {}

    public Playthrough(Game game, String ownerUsername, String runTitle, PlaythroughStatus status, String difficulty, Integer rating, String notes, LocalDate startedAt, LocalDate completedAt) {
        this.game = game;
        this.ownerUsername = ownerUsername;
        this.runTitle = runTitle;
        this.status = status;
        this.difficulty = difficulty;
        this.rating = rating;
        this.notes = notes;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
    }


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn( name = "game_id", nullable = false)
    private Game game;

    @Column(nullable = false,length = 64)
    private String ownerUsername;

    @Column(nullable = false,length = 150)
    private String runTitle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false,length = 20)
    private PlaythroughStatus status;

    @Column(nullable = false,length = 60)
    private String difficulty;

    private Integer rating;

    @Column(length = 2000)
    private String notes;

    private LocalDate startedAt;

    private LocalDate completedAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    @OneToMany(mappedBy = "playthrough", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sessionDate DESC, id DESC")
    @BatchSize(size = 20)
    private List<PlaySession> sessions = new ArrayList<>();

    public Long getId() {
        return id;
    }

    public Game getGame() {
        return game;
    }

    public String getOwnerUsername() {
        return ownerUsername;
    }

    public String getRunTitle() {
        return runTitle;
    }

    public PlaythroughStatus getStatus() {
        return status;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public Integer getRating() {
        return rating;
    }

    public String getNotes() {
        return notes;
    }

    public LocalDate getStartedAt() {
        return startedAt;
    }

    public LocalDate getCompletedAt() {
        return completedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    public List<PlaySession> getSessions() {
        return sessions;
    }

    public void setGame(Game game) {
        this.game = game;
    }

    public void setRunTitle(String runTitle) {
        this.runTitle = runTitle;
    }

    public void setStatus(PlaythroughStatus playthroughStatus) {
        this.status = playthroughStatus;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setStartedAt(LocalDate startedAT) {
        this.startedAt = startedAT;
    }

    public void setCompletedAt(LocalDate completedAT) {
        this.completedAt = completedAT;
    }

    @PrePersist
    @PreUpdate
    void updateTimestamp() {
        this.updatedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public void touch() {
        this.updatedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public void addSession(PlaySession session) {
        sessions.add(session);
        session.setPlaythrough(this);
        touch();
    }

    public void removeSession(PlaySession session) {
        sessions.remove(session);
        session.setPlaythrough(null);
        touch();
    }

    public int getTotalPlayedMinutes() {
        return sessions.stream()
                .mapToInt(PlaySession::getDurationMinutes)
                .sum();
    }

    public int getSessionCount() {
        return sessions.size();
    }

    public String getEtagValue() {
        long ver = version != null ? version : 0L;
        return "pt-" + id + "-v" + ver + "-s" + sessions.size() + "-m" + getTotalPlayedMinutes();
    }


}
