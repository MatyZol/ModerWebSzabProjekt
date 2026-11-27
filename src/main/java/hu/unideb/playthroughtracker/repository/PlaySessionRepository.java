package hu.unideb.playthroughtracker.repository;

import hu.unideb.playthroughtracker.domain.PlaySession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface PlaySessionRepository extends JpaRepository<PlaySession, Long>{

    List<PlaySession> findByPlaythroughIdOrderBySessionDateDescIdDesc(Long playthroughId);

    Optional<PlaySession> findByIdAndPlaythroughId(Long id, Long playthroughId);

}
