package hu.unideb.playthroughtracker.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import hu.unideb.playthroughtracker.domain.Game;
import hu.unideb.playthroughtracker.domain.PlaySession;
import hu.unideb.playthroughtracker.domain.Playthrough;
import hu.unideb.playthroughtracker.domain.PlaythroughStatus;
import hu.unideb.playthroughtracker.repository.GameRepository;
import hu.unideb.playthroughtracker.repository.PlaythroughRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class DataSeeder implements CommandLineRunner {

    private final GameRepository gameRepository;
    private final PlaythroughRepository playthroughRepository;
    private final ObjectMapper objectMapper;


    public DataSeeder(GameRepository gameRepository, PlaythroughRepository playthroughRepository, ObjectMapper objectMapper) {
        this.gameRepository = gameRepository;
        this.playthroughRepository = playthroughRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {

        if( gameRepository.count() > 0 ) {
            return;
        }

        ClassPathResource resource = new ClassPathResource("seed-data.json");

        try (InputStream inputStream = resource.getInputStream()) {
            SeedPayload payload = objectMapper.readValue(inputStream,SeedPayload.class);

            Map<String, Game> gamesByKey = new HashMap<>();

            for (SeedGame sg : payload.games()){
                Game saved = gameRepository.save(new Game(
                   sg.title(), sg.developer(),sg.genre(),sg.platform(), sg.releaseYear(),
                   sg.estimatedHours(),sg.description()
                ));
                gamesByKey.put(gameKey(sg.title(),sg.platform()),saved);
            }

            for(SeedPlaythrough sp : payload.playthroughs()){
                Game game = gamesByKey.get(gameKey(sp.gameTitle(),sp.gamePlatform()));
                Playthrough playthrough = new Playthrough(
                        game,sp.ownerUsername(),sp.runTitle(),sp.status(),sp.difficulty(),
                        sp.rating(),sp.notes(),sp.startedAt(),sp.completedAt()
                );

                if(sp.sessions() != null){
                    for(SeedSession ss : sp.sessions()){
                        playthrough.addSession(new PlaySession(
                                ss.sessionDate(),ss.durationMinutes(),
                                ss.progressionNote(),ss.achievementsUnlocked()
                        ));
                    }
                }
                playthroughRepository.save(playthrough);
            }
        }

    }

    private String gameKey(String title, String platform) {
        return title.toLowerCase() + "::" + platform.toLowerCase();
    }

    private record SeedPayload(List<SeedGame> games, List<SeedPlaythrough> playthroughs) {}

    private record SeedGame(String title,String developer, String genre,
                            String platform, Integer releaseYear, Integer estimatedHours,String description) {}

    private record SeedPlaythrough(String gameTitle, String gamePlatform, String ownerUsername, String runTitle,
                                   PlaythroughStatus status, String difficulty, Integer rating, String notes,
                                   LocalDate startedAt, LocalDate completedAt, List<SeedSession> sessions) {}
    private record SeedSession(LocalDate sessionDate, Integer durationMinutes, String progressionNote, Integer achievementsUnlocked) {}
}
