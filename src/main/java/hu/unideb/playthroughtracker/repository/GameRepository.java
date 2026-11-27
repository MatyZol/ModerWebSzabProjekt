package hu.unideb.playthroughtracker.repository;


import hu.unideb.playthroughtracker.domain.Game;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface GameRepository extends JpaRepository<Game, Long>, JpaSpecificationExecutor<Game> {

    boolean existsByTitleIgnoreCaseAndPlatformIgnoreCase(String title, String platform);

    Optional<Game> findByTitleIgnoreCaseAndPlatformIgnoreCase(String title, String platform);
}
