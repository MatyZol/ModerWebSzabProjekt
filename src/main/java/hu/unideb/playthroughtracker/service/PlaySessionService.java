package hu.unideb.playthroughtracker.service;

import hu.unideb.playthroughtracker.domain.PlaySession;
import hu.unideb.playthroughtracker.domain.Playthrough;
import hu.unideb.playthroughtracker.repository.PlaySessionRepository;
import hu.unideb.playthroughtracker.repository.PlaythroughRepository;
import hu.unideb.playthroughtracker.web.dto.PlaySessionRequest;
import hu.unideb.playthroughtracker.web.error.ConflictException;
import hu.unideb.playthroughtracker.web.error.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly=true)
public class PlaySessionService {

    private final PlaythroughRepository playthroughRepository;
    private final PlaySessionRepository playSessionRepository;
    private final PlaythroughService playthroughService;

    public PlaySessionService(PlaythroughRepository playthroughRepository, PlaySessionRepository playSessionRepository, PlaythroughService playthroughService) {
        this.playthroughRepository = playthroughRepository;
        this.playSessionRepository = playSessionRepository;
        this.playthroughService = playthroughService;
    }

    public List<PlaySession> findAllForPlaythrough(Long playthroughId,String currentUsername) {
        playthroughService.findByIdForOwner(playthroughId,currentUsername);
        return playSessionRepository.findByPlaythroughIdOrderBySessionDateDescIdDesc(playthroughId);
    }

    public PlaySession findByIdForPlaythrough(Long playthroughId,Long sessionId,String currentUsername) {
        playthroughService.findByIdForOwner(playthroughId,currentUsername);
        return playSessionRepository.findByIdAndPlaythroughId(sessionId,playthroughId).orElseThrow((() -> new ResourceNotFoundException("Nem található játékalkalom (id=" + sessionId + ") ehhez a végigjátszáshoz (id=" + playthroughId + ").")));
    }

    @Transactional
    public PlaySession create(Long playthroughId, PlaySessionRequest request, String currentUsername) {
        Playthrough playthrough =  playthroughService.findByIdForOwner(playthroughId,currentUsername);

        if(!playthrough.getStatus().canLogSessions()){
            throw new ConflictException("Nem rögzíthető új játékalkalom " + playthrough.getStatus()
                    + " állapotú végigjátszáshoz. Állítsd a státuszt PLAYING állapotra PATCH kéréssel!");
        }

        PlaySession session = new PlaySession(
                request.sessionDate(),
                request.durationMinutes(),
                request.progressionNote().trim(),
                request.achievementsUnlocked()
        );
        playthrough.addSession(session);
        PlaySession saved = playSessionRepository.saveAndFlush(session);
        playthroughRepository.saveAndFlush(playthrough);
        return saved;
    }

    @Transactional
    public PlaySession replace(Long playthroughId,Long sessionId,PlaySessionRequest request, String currentUsername) {
        Playthrough playthrough = playthroughService.findByIdForOwner(playthroughId,currentUsername);
        PlaySession existing = playSessionRepository.findByIdAndPlaythroughId(sessionId,playthroughId).orElseThrow(()-> new ResourceNotFoundException("Nem található játékalkalom (id=" + sessionId + ") ehhez a végigjátszáshoz (id=" + playthroughId + ")."));

        existing.setSessionDate(request.sessionDate());
        existing.setDurationMinutes(request.durationMinutes());
        existing.setProgressionNote(request.progressionNote().trim());
        existing.setAchievementsUnlocked(request.achievementsUnlocked());

        playthrough.touch();
        PlaySession saved = playSessionRepository.saveAndFlush(existing);
        playthroughRepository.saveAndFlush(playthrough);
        return saved;

    }

    @Transactional
    public void delete(Long playthroughId,Long sessionId,String currentUsername) {
        Playthrough playthrough = playthroughService.findByIdForOwner(playthroughId,currentUsername);
        PlaySession existing = playSessionRepository.findByIdAndPlaythroughId(sessionId,playthroughId).orElseThrow(()-> new ResourceNotFoundException("Nem található játékalkalom (id=" + sessionId + ") ehhez a végigjátszáshoz (id=" + playthroughId + ")."));
        playthrough.removeSession(existing);
        playthroughRepository.saveAndFlush(playthrough);

    }

}
