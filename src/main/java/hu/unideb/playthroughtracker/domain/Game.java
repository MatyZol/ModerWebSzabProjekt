package hu.unideb.playthroughtracker.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(
        name = "games",
        uniqueConstraints = @UniqueConstraint(
                name="uk_game_title_platform",
                columnNames = {"title","platform"}
        )
)
public class Game {

    protected Game() {}

    public Game(String title, String developer, String genre, String platform, Integer releaseYear, Integer estimatedHours, String description) {
        this.title = title;
        this.developer = developer;
        this.genre = genre;
        this.platform = platform;
        this.releaseYear = releaseYear;
        this.estimatedHours = estimatedHours;
        this.description = description;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 120)
    private String developer;

    @Column(nullable = false, length = 80)
    private String genre;

    @Column(nullable = false, length = 80)
    private String platform;

    @Column(nullable = false)
    private Integer releaseYear;

    private Integer estimatedHours;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;


    @PrePersist
    @PreUpdate
    void updateTimestamp() {
        this.updatedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    }

    public String getEtagValue() {
        long ver = version != null ? version : 0L;
        return "game-" + id + "-v" + ver;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDeveloper() {
        return developer;
    }

    public String getGenre() {
        return genre;
    }

    public String getPlatform() {
        return platform;
    }

    public Integer getReleaseYear() {
        return releaseYear;
    }

    public Integer getEstimatedHours() {
        return estimatedHours;
    }

    public String getDescription() {
        return description;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }


    public void setTitle(String title) {
        this.title = title;
    }

    public void setDeveloper(String developer) {
        this.developer = developer;
    }

    public void setGenre(String genre) {
        this.genre = genre;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public void setReleaseYear(Integer releaseYear) {
        this.releaseYear = releaseYear;
    }

    public void setEstimatedHours(Integer estimatedHours) {
        this.estimatedHours = estimatedHours;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}

