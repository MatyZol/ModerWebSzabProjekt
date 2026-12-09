package hu.unideb.playthroughtracker.web.controller;

import hu.unideb.playthroughtracker.domain.PlaySession;
import hu.unideb.playthroughtracker.service.PlaySessionService;
import hu.unideb.playthroughtracker.web.assembler.PlaySessionModelAssembler;
import hu.unideb.playthroughtracker.web.dto.PlaySessionRequest;
import hu.unideb.playthroughtracker.web.dto.PlaySessionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;

import java.net.URI;
import java.util.List;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@RestController
@RequestMapping(
        value = "/api/v1/playthroughs/{playthroughId}/sessions",
        produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE}
)
@SecurityRequirement(name = "basicAuth")
@Tag(name = "4. Játékalkalmak (Play Sessions)", description = "Egy végigjátszáshoz tartozó játékalkalmak naplózása és kezelése")
public class PlaySessionController {

    private final PlaySessionService playSessionService;
    private final PlaySessionModelAssembler playSessionModelAssembler;

    public PlaySessionController(PlaySessionService playSessionService,
                                 PlaySessionModelAssembler playSessionModelAssembler) {
        this.playSessionService = playSessionService;
        this.playSessionModelAssembler = playSessionModelAssembler;
    }

    @GetMapping
    @Operation(
            summary = "Végigjátszás játékalkalmainak listázása",
            description = "Dátum szerint csökkenő sorrendben adja vissza a végigjátszás játékalkalmait. Csak a tulajdonos érheti el (403)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sikeres lekérdezés"),
            @ApiResponse(responseCode = "401", description = "Hiányzó hitelesítés (RFC 9457)"),
            @ApiResponse(responseCode = "403", description = "Más felhasználó végigjátszása (RFC 9457)"),
            @ApiResponse(responseCode = "404", description = "A végigjátszás nem található (RFC 9457)"),
            @ApiResponse(responseCode = "406", description = "Nem támogatott Accept fejléc (RFC 9457)")
    })
    public ResponseEntity<CollectionModel<EntityModel<PlaySessionResponse>>> getAllSessions(
            @PathVariable Long playthroughId,
            Authentication authentication
    ) {
        List<EntityModel<PlaySessionResponse>> sessions = playSessionService
                .findAllForPlaythrough(playthroughId, authentication.getName())
                .stream()
                .map(playSessionModelAssembler::toModel)
                .toList();

        CollectionModel<EntityModel<PlaySessionResponse>> model = CollectionModel.of(
                sessions,
                linkTo(methodOn(PlaySessionController.class).getAllSessions(playthroughId, null)).withSelfRel(),
                linkTo(PlaythroughController.class).slash(playthroughId).withRel(IanaLinkRelations.UP),
                linkTo(RootController.class).withRel(IanaLinkRelations.START)
        );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache().cachePrivate())
                .varyBy("Origin", "Accept", "Authorization")
                .body(model);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Új játékalkalom rögzítése",
            description = "Csak PLAYING állapotú végigjátszáshoz engedélyezett! Lezárt (COMPLETED/DROPPED) vagy BACKLOG végigjátszás esetén 409 Conflict (RFC 9457) hibát ad."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Játékalkalom létrehozva (Location fejléccel)"),
            @ApiResponse(responseCode = "400", description = "Validációs hiba (RFC 9457)"),
            @ApiResponse(responseCode = "401", description = "Hiányzó hitelesítés (RFC 9457)"),
            @ApiResponse(responseCode = "403", description = "Más felhasználó végigjátszása (RFC 9457)"),
            @ApiResponse(responseCode = "404", description = "A végigjátszás nem található (RFC 9457)"),
            @ApiResponse(responseCode = "409", description = "A végigjátszás nem PLAYING állapotú (RFC 9457)"),
            @ApiResponse(responseCode = "415", description = "Nem támogatott Content-Type (RFC 9457)")
    })
    public ResponseEntity<EntityModel<PlaySessionResponse>> createSession(
            @PathVariable Long playthroughId,
            @Valid @RequestBody PlaySessionRequest request,
            Authentication authentication
    ) {
        PlaySession created = playSessionService.create(playthroughId, request, authentication.getName());
        EntityModel<PlaySessionResponse> model = playSessionModelAssembler.toModel(created);
        URI location = model.getRequiredLink(IanaLinkRelations.SELF).toUri();

        return ResponseEntity.created(location)
                .eTag(created.getEtagValue())
                .lastModified(created.getUpdatedAt())
                .varyBy("Origin", "Accept", "Authorization")
                .body(model);
    }

    @RequestMapping(method = RequestMethod.OPTIONS)
    @Operation(summary = "Engedélyezett HTTP metódusok a játékalkalmak gyűjteményén")
    public ResponseEntity<Void> optionsSessionsCollection(@PathVariable Long playthroughId) {
        return ResponseEntity.ok()
                .allow(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.POST, HttpMethod.OPTIONS)
                .build();
    }

    @GetMapping("/{sessionId}")
    @Operation(
            summary = "Egyedi játékalkalom lekérdezése",
            description = "Visszaadja az adott játékalkalmat ETag/Last-Modified támogatással. Csak a tulajdonos érheti el."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sikeres lekérdezés"),
            @ApiResponse(responseCode = "304", description = "Not Modified – a játékalkalom nem változott"),
            @ApiResponse(responseCode = "401", description = "Hiányzó hitelesítés (RFC 9457)"),
            @ApiResponse(responseCode = "403", description = "Más felhasználó végigjátszása (RFC 9457)"),
            @ApiResponse(responseCode = "404", description = "Nem található végigjátszás vagy játékalkalom (RFC 9457)"),
            @ApiResponse(responseCode = "406", description = "Nem támogatott Accept fejléc (RFC 9457)")
    })
    public ResponseEntity<EntityModel<PlaySessionResponse>> getSession(
            @PathVariable Long playthroughId,
            @PathVariable Long sessionId,
            WebRequest webRequest,
            Authentication authentication
    ) {
        PlaySession session = playSessionService.findByIdForPlaythrough(playthroughId, sessionId, authentication.getName());
        CacheControl cacheControl = CacheControl.noCache().cachePrivate();

        if (webRequest.checkNotModified(session.getEtagValue(), session.getUpdatedAt().toEpochMilli())) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                    .cacheControl(cacheControl)
                    .eTag(session.getEtagValue())
                    .lastModified(session.getUpdatedAt())
                    .varyBy("Origin", "Accept", "Authorization")
                    .build();
        }

        return ResponseEntity.ok()
                .cacheControl(cacheControl)
                .eTag(session.getEtagValue())
                .lastModified(session.getUpdatedAt())
                .varyBy("Origin", "Accept", "Authorization")
                .body(playSessionModelAssembler.toModel(session));
    }

    @PutMapping(value = "/{sessionId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Játékalkalom módosítása (PUT)",
            description = "Teljesen lecseréli egy meglévő játékalkalom adatait."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sikeres módosítás"),
            @ApiResponse(responseCode = "400", description = "Validációs hiba (RFC 9457)"),
            @ApiResponse(responseCode = "401", description = "Hiányzó hitelesítés (RFC 9457)"),
            @ApiResponse(responseCode = "403", description = "Más felhasználó erőforrása (RFC 9457)"),
            @ApiResponse(responseCode = "404", description = "Nem található végigjátszás vagy játékalkalom (RFC 9457)"),
            @ApiResponse(responseCode = "415", description = "Nem támogatott Content-Type (RFC 9457)")
    })
    public ResponseEntity<EntityModel<PlaySessionResponse>> replaceSession(
            @PathVariable Long playthroughId,
            @PathVariable Long sessionId,
            @Valid @RequestBody PlaySessionRequest request,
            Authentication authentication
    ) {
        PlaySession updated = playSessionService.replace(playthroughId, sessionId, request, authentication.getName());
        return ResponseEntity.ok()
                .eTag(updated.getEtagValue())
                .lastModified(updated.getUpdatedAt())
                .varyBy("Origin", "Accept", "Authorization")
                .body(playSessionModelAssembler.toModel(updated));
    }

    @DeleteMapping("/{sessionId}")
    @Operation(
            summary = "Játékalkalom törlése",
            description = "Véglegesen törli az adott játékalkalmat (204 No Content)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Sikeresen törölve"),
            @ApiResponse(responseCode = "401", description = "Hiányzó hitelesítés (RFC 9457)"),
            @ApiResponse(responseCode = "403", description = "Más felhasználó erőforrása (RFC 9457)"),
            @ApiResponse(responseCode = "404", description = "Nem található végigjátszás vagy játékalkalom (RFC 9457)")
    })
    public ResponseEntity<Void> deleteSession(
            @PathVariable Long playthroughId,
            @PathVariable Long sessionId,
            Authentication authentication
    ) {
        playSessionService.delete(playthroughId, sessionId, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @RequestMapping(value = "/{sessionId}", method = RequestMethod.OPTIONS)
    @Operation(summary = "Engedélyezett HTTP metódusok egyedi játékalkalmon")
    public ResponseEntity<Void> optionsSessionItem(@PathVariable Long playthroughId, @PathVariable Long sessionId) {
        return ResponseEntity.ok()
                .allow(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.PUT, HttpMethod.DELETE, HttpMethod.OPTIONS)
                .build();
    }
}