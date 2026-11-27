package hu.unideb.playthroughtracker.repository;


import hu.unideb.playthroughtracker.domain.Playthrough;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface PlaythroughRepository extends JpaRepository<Playthrough, Long>, JpaSpecificationExecutor<Playthrough> {

    @EntityGraph(attributePaths = {"game", "sessions"})
    Optional<Playthrough> findWithDetailsById(Long id);

    @Override
    @EntityGraph(attributePaths = {"game"})
    Page<Playthrough> findAll(Specification<Playthrough> spec, Pageable pageable);
}
