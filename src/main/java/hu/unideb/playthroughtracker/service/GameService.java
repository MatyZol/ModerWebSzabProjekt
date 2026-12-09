package hu.unideb.playthroughtracker.service;



import hu.unideb.playthroughtracker.domain.Game;
import hu.unideb.playthroughtracker.repository.GameRepository;
import hu.unideb.playthroughtracker.web.dto.GameRequest;
import hu.unideb.playthroughtracker.web.error.ConflictException;
import hu.unideb.playthroughtracker.web.error.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GameService {

    private final GameRepository gameRepository;

    public GameService(GameRepository gameRepository) {
        this.gameRepository = gameRepository;
    }


    public Page<Game> findAll(String genre, String platform, String title, Pageable pageable) {
        Specification<Game> spec = Specification.where(null);

        if(genre != null && !genre.isBlank()) {
            String value = genre.trim().toLowerCase();
            spec = spec.and((root,query,cb) -> cb.equal(cb.lower(root.get("genre")), value));
        }

        if(platform != null && !platform.isBlank()) {
            String value = platform.trim().toLowerCase();
            spec = spec.and((root,query,cb) -> cb.equal(cb.lower(root.get("platform")), value));
        }

        if(title != null && !title.isBlank()) {
            String pattern = "%"+title.trim().toLowerCase()+"%";
            spec = spec.and((root,query,cb) -> cb.like(cb.lower(root.get("title")), pattern));
        }

        return gameRepository.findAll(spec, pageable);
    }

    public Game findById(Long gameId) {
        return gameRepository.findById(gameId).orElseThrow(()-> new ResourceNotFoundException("Nem található játék ezzel az azonosítóval: " + gameId));
    }

    @Transactional
    public Game create(GameRequest request){
        if(gameRepository.existsByTitleIgnoreCaseAndPlatformIgnoreCase(request.title().trim(), request.platform().trim())) {
            throw new ConflictException("Már létezik '" + request.title() + "' című játék ezen a platformon: " + request.platform());
        }
        Game game = new Game(
                request.title().trim(),
                request.developer().trim(),
                request.genre().trim(),
                request.platform().trim(),
                request.releaseYear(),
                request.estimatedHours(),
                request.description()

        );
        return gameRepository.saveAndFlush(game);
    }

    @Transactional
    public Game replace(Long gameId,GameRequest request){
        Game existing = findById(gameId);

        gameRepository.findByTitleIgnoreCaseAndPlatformIgnoreCase(request.title().trim(), request.platform().trim())
                .filter(other -> !other.getId().equals(gameId))
                .ifPresent(other -> { throw new ConflictException("Már létezik másik játék ugyanezzel a címmel és platformmal: "
                        + request.title() + " (" + request.platform() + ")");
                });

        existing.setTitle(request.title().trim());
        existing.setDeveloper(request.developer().trim());
        existing.setGenre(request.genre().trim());
        existing.setPlatform(request.platform().trim());
        existing.setReleaseYear(request.releaseYear());
        existing.setEstimatedHours(request.estimatedHours());
        existing.setDescription(request.description());

        return gameRepository.saveAndFlush(existing);

    }

}
