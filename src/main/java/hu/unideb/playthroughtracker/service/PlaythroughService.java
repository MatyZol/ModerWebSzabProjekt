package hu.unideb.playthroughtracker.service;


import com.fasterxml.jackson.databind.JsonNode;
import hu.unideb.playthroughtracker.domain.Game;
import hu.unideb.playthroughtracker.domain.Playthrough;
import hu.unideb.playthroughtracker.domain.PlaythroughStatus;
import hu.unideb.playthroughtracker.repository.PlaythroughRepository;
import hu.unideb.playthroughtracker.web.dto.PlaythroughCreateRequest;
import hu.unideb.playthroughtracker.web.dto.PlaythroughPutRequest;
import hu.unideb.playthroughtracker.web.error.InvalidPatchException;
import hu.unideb.playthroughtracker.web.error.ResourceNotFoundException;
import hu.unideb.playthroughtracker.web.error.ResourceOwnershipException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Iterator;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class PlaythroughService {

    private static final Set<String> PATCHABLE_FIELDS = Set.of("runTitle", "status", "difficulty", "rating", "notes", "startedAt", "completedAt");

    private final PlaythroughRepository playthroughRepository;
    private final GameService gameService;

    public PlaythroughService(PlaythroughRepository playthroughRepository, GameService gameService) {
        this.playthroughRepository = playthroughRepository;
        this.gameService = gameService;
    }


    private void validatePatchFields(JsonNode patchNode){
        Iterator<String> fieldNames = patchNode.fieldNames();
        while(fieldNames.hasNext()){
            String field = fieldNames.next();
            if(!PATCHABLE_FIELDS.contains(field)){
                throw new InvalidPatchException( "A '" + field + "' mező nem módosítható PATCH-csel (engedélyezett mezők: " + PATCHABLE_FIELDS + ").");
            }
        }
    }

    private LocalDate parseOptionalDate(JsonNode node, String fieldName){
        if(node.isNull()){
            return null;
        }
        if(!node.isTextual()){
            throw new InvalidPatchException("A '" + fieldName + "' mezőnek ISO dátumnak (YYYY-MM-DD) vagy null-nak kell lennie.");
        }
        try {
            return LocalDate.parse(node.asText().trim());
        }catch (DateTimeParseException e){
            throw new InvalidPatchException("Érvénytelen dátumformátum a '" + fieldName + "' mezőben (elvárt: YYYY-MM-DD).");
        }
    }


    public Page<Playthrough> findAllForOwner(String ownerUsername, PlaythroughStatus status, Long gameId, Pageable pageable) {
        Specification<Playthrough> spec = (root, query, cb) -> cb.equal(root.get("ownerUsername"), ownerUsername);

        if(status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if(gameId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("game").get("id"), gameId));
        }

        Page<Playthrough> page = playthroughRepository.findAll(spec, pageable);

        page.forEach(pt -> pt.getSessions().size());

        return page;
    }

    public Playthrough findByIdForOwner(Long playthroughId,String ownerUsername) {
        Playthrough playthrough = playthroughRepository.findWithDetailsById(playthroughId).orElseThrow(() -> new ResourceNotFoundException("Nem található végigjátszás ezzel az azonosítóval: " + playthroughId));

        if(!playthrough.getOwnerUsername().equals(ownerUsername)) {
            throw new ResourceOwnershipException("Nincs jogosultságod más felhasználó végigjátszásának eléréséhez vagy módosításához.");
        }
        return playthrough;
    }

    @Transactional
    public Playthrough create(PlaythroughCreateRequest request,String currentUsername){
        Game game = gameService.findById(request.gameId());
        PlaythroughStatus status = request.status() !=null ? request.status() : PlaythroughStatus.BACKLOG;

        Playthrough playthrough = new Playthrough(
                game,
                currentUsername,
                request.runTitle().trim(),
                status,
                request.difficulty().trim(),
                request.rating(),
                request.notes(),
                request.startedAt(),
                request.completedAt()
        );

        return playthroughRepository.saveAndFlush(playthrough);
    }

    @Transactional
    public Playthrough replace(Long playthroughId, PlaythroughPutRequest request, String currentUsername){
        Playthrough existing = findByIdForOwner(playthroughId,currentUsername);
        Game game = gameService.findById(request.gameId());

        existing.setGame(game);
        existing.setRunTitle(request.runTitle().trim());
        existing.setStatus(request.status());
        existing.setDifficulty(request.difficulty().trim());
        existing.setRating(request.rating());
        existing.setNotes(request.notes());
        existing.setStartedAt(request.startedAt());
        existing.setCompletedAt(request.completedAt());

        return playthroughRepository.saveAndFlush(existing);
    }


    @Transactional
    public Playthrough applyMergePatch(Long playthroughId, JsonNode patchNode, String currentUsername){
        if (patchNode == null || !patchNode.isObject()){
            throw  new InvalidPatchException("A JSON Merge Patch (RFC 7396) törzsének JSON objektumnak kell lennie.");
        }
        validatePatchFields(patchNode);

        Playthrough existing = findByIdForOwner(playthroughId,currentUsername);

        //kötelező mezők
        if (patchNode.has("runTitle")){
            JsonNode node = patchNode.get("runTitle");
            if(node.isNull() || !node.isTextual() || node.asText().isBlank() || node.asText().length() > 150){
                throw new InvalidPatchException("A 'runTitle' nem lehet null/üres, és legfeljebb 150 karakter lehet.");
            }
            existing.setRunTitle(node.asText().trim());

        }

        if (patchNode.has("status")){
            JsonNode node = patchNode.get("status");
            if(node.isNull() || !node.isTextual()){
                throw new InvalidPatchException("A 'status' nem lehet null; érvényes értékek: BACKLOG, PLAYING, COMPLETED, DROPPED.");
            }
            try {
                existing.setStatus(PlaythroughStatus.valueOf(node.asText().trim().toUpperCase()));
            }catch (IllegalArgumentException e){
                throw new InvalidPatchException("Érvénytelen status érték: " + node.asText());
            }
        }

        if(patchNode.has("difficulty")){
            JsonNode node = patchNode.get("difficulty");
            if(node.isNull() || !node.isTextual() || node.asText().isBlank() || node.asText().length() > 60){
                throw new InvalidPatchException("A 'difficulty' nem lehet null/üres, és legfeljebb 60 karakter lehet.");
            }
            existing.setDifficulty(node.asText().trim());
        }

        //opcionális mezők
        if(patchNode.has("rating")){
            JsonNode node = patchNode.get("rating");
            if(node.isNull()){
                existing.setRating(null);
            } else if (!node.isIntegralNumber() || node.asInt() < 1 || node.asInt()> 10) {
                throw new InvalidPatchException("A 'rating' 1 és 10 közötti egész szám vagy null lehet.");
            }else{
                existing.setRating(node.asInt());
            }
        }
        
        if(patchNode.has("notes")){
            JsonNode node = patchNode.get("notes");
            if(node.isNull()){
                existing.setNotes(null);
            } else if (!node.isTextual() || node.asText().length() > 2000) {
                throw new InvalidPatchException("A 'notes' legfeljebb 2000 karakteres szöveg vagy null lehet.");
            }else{
                existing.setNotes(node.asText());
            }
        }

        if(patchNode.has("startedAt")){
            existing.setStartedAt(parseOptionalDate(patchNode.get("startedAt"),"startedAt"));
        }
        if(patchNode.has("completedAt")){
            existing.setCompletedAt(parseOptionalDate(patchNode.get("completedAt"),"completedAt"));
        }

        return playthroughRepository.saveAndFlush(existing);
    }
    @Transactional
    public void delete(Long playthroughId,String currentUsername){
        Playthrough existing = findByIdForOwner(playthroughId,currentUsername);
        playthroughRepository.delete(existing);
    }
}
