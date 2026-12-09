package hu.unideb.playthroughtracker.web.controller;

import com.fasterxml.jackson.databind.JsonNode;
import hu.unideb.playthroughtracker.domain.Playthrough;
import hu.unideb.playthroughtracker.domain.PlaythroughStatus;
import hu.unideb.playthroughtracker.service.PlaythroughService;
import hu.unideb.playthroughtracker.web.assembler.PlaythroughModelAssembler;
import hu.unideb.playthroughtracker.web.dto.PlaythroughCreateRequest;
import hu.unideb.playthroughtracker.web.dto.PlaythroughPutRequest;
import hu.unideb.playthroughtracker.web.dto.PlaythroughResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedResourcesAssembler;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.UriTemplate;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;

import java.net.URI;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
@RestController
@RequestMapping(
        value = "/api/v1/playthroughs",
        produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE}
)
@SecurityRequirement(name = "basicAuth")
@Tag(name = "3. Végigjátszások (Playthroughs)", description = "Felhasználóhoz kötött végigjátszások kezelése, RFC 7396 PATCH és ETag/304 támogatással")
public class PlaythroughController {

    private static final String MERGE_PATCH_MEDIA_TYPE = "application/merge-patch+json";

    private final PlaythroughService playthroughService;
    private final PlaythroughModelAssembler playthroughModelAssembler;
    private final PagedResourcesAssembler<Playthrough> pagedResourcesAssembler;

    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public PlaythroughController(PlaythroughService playthroughService,
                                 PlaythroughModelAssembler playthroughModelAssembler,
                                 PagedResourcesAssembler<Playthrough> pagedResourcesAssembler) {
        this.playthroughService = playthroughService;
        this.playthroughModelAssembler = playthroughModelAssembler;
        this.pagedResourcesAssembler = pagedResourcesAssembler;
    }

    @GetMapping
    @Operation(
            summary = "Saját végigjátszások listázása",
            description = "Kizárólag a bejelentkezett felhasználó saját végigjátszásait adja vissza, opcionális állapot és játék szerinti szűréssel."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sikeres lekérdezés"),
            @ApiResponse(responseCode = "401", description = "Hiányzó vagy hibás hitelesítés (RFC 9457)"),
            @ApiResponse(responseCode = "406", description = "Nem támogatott Accept fejléc (RFC 9457)")
    })
    public ResponseEntity<PagedModel<EntityModel<PlaythroughResponse>>> getAllPlaythroughs(
            @Parameter(description = "Szűrés állapotra (BACKLOG, PLAYING, COMPLETED, DROPPED)") @RequestParam(required = false) PlaythroughStatus status,
            @Parameter(description = "Szűrés játék azonosítóra") @RequestParam(required = false) Long gameId,
            @ParameterObject @PageableDefault(size = 10, sort = "id") Pageable pageable,
            Authentication authentication
    ) {
        Page<Playthrough> page = playthroughService.findAllForOwner(authentication.getName(), status, gameId, pageable);
        PagedModel<EntityModel<PlaythroughResponse>> model = pagedResourcesAssembler.toModel(page, playthroughModelAssembler);

        String baseUrl = linkTo(PlaythroughController.class).toUri().toString();
        model.add(linkTo(RootController.class).withRel(IanaLinkRelations.UP));
        model.add(Link.of(UriTemplate.of(baseUrl + "{?status,gameId,page,size,sort}"), IanaLinkRelations.SEARCH));

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache().cachePrivate())
                .varyBy("Origin", "Accept", "Authorization")
                .body(model);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Új végigjátszás indítása/létrehozása",
            description = "Új végigjátszást hoz létre a bejelentkezett felhasználó nevében. Siker esetén 201 Created + Location fejléc."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Végigjátszás létrehozva"),
            @ApiResponse(responseCode = "400", description = "Validációs hiba (RFC 9457)"),
            @ApiResponse(responseCode = "401", description = "Hiányzó hitelesítés (RFC 9457)"),
            @ApiResponse(responseCode = "404", description = "A megadott gameId nem létezik (RFC 9457)"),
            @ApiResponse(responseCode = "415", description = "Nem támogatott Content-Type (RFC 9457)")
    })
    public ResponseEntity<EntityModel<PlaythroughResponse>> createPlaythrough(
            @Valid @RequestBody PlaythroughCreateRequest request,
            Authentication authentication
    ) {
        Playthrough created = playthroughService.create(request, authentication.getName());
        EntityModel<PlaythroughResponse> model = playthroughModelAssembler.toModel(created);
        URI location = model.getRequiredLink(IanaLinkRelations.SELF).toUri();

        return ResponseEntity.created(location)
                .eTag(created.getEtagValue())
                .lastModified(created.getUpdatedAt())
                .varyBy("Origin", "Accept", "Authorization")
                .body(model);
    }

    @RequestMapping(method = RequestMethod.OPTIONS)
    @Operation(summary = "Engedélyezett HTTP metódusok a végigjátszások gyűjteményén")
    public ResponseEntity<Void> optionsPlaythroughsCollection() {
        return ResponseEntity.ok()
                .allow(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.POST, HttpMethod.OPTIONS)
                .build();
    }

    @GetMapping("/{playthroughId}")
    @Operation(
            summary = "Egyedi végigjátszás lekérdezése",
            description = "Csak a tulajdonos kérdezheti le (más felhasználónak 403 Forbidden). Támogatja az ETag / If-None-Match (304 Not Modified) és a dinamikus HATEOAS linkeket."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sikeres lekérdezés"),
            @ApiResponse(responseCode = "304", description = "Not Modified – a végigjátszás nem változott"),
            @ApiResponse(responseCode = "401", description = "Hiányzó hitelesítés (RFC 9457)"),
            @ApiResponse(responseCode = "403", description = "Más felhasználó erőforrása (RFC 9457)"),
            @ApiResponse(responseCode = "404", description = "A végigjátszás nem található (RFC 9457)"),
            @ApiResponse(responseCode = "406", description = "Nem támogatott Accept fejléc (RFC 9457)")
    })
    public ResponseEntity<EntityModel<PlaythroughResponse>> getPlaythrough(
            @Parameter(description = "A végigjátszás azonosítója", example = "1") @PathVariable Long playthroughId,
            WebRequest webRequest,
            Authentication authentication
    ) {
        Playthrough playthrough = playthroughService.findByIdForOwner(playthroughId, authentication.getName());
        CacheControl cacheControl = CacheControl.noCache().cachePrivate();

        if (webRequest.checkNotModified(playthrough.getEtagValue(), playthrough.getUpdatedAt().toEpochMilli())) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                    .cacheControl(cacheControl)
                    .eTag(playthrough.getEtagValue())
                    .lastModified(playthrough.getUpdatedAt())
                    .varyBy("Origin", "Accept", "Authorization")
                    .build();
        }

        return ResponseEntity.ok()
                .cacheControl(cacheControl)
                .eTag(playthrough.getEtagValue())
                .lastModified(playthrough.getUpdatedAt())
                .varyBy("Origin", "Accept", "Authorization")
                .body(playthroughModelAssembler.toModel(playthrough));
    }

    @PutMapping(value = "/{playthroughId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Végigjátszás teljes cseréje (PUT)",
            description = "Lecseréli a végigjátszás összes mezőjét. Csak a tulajdonos hajthatja végre (más felhasználónak 403)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sikeres teljes csere"),
            @ApiResponse(responseCode = "400", description = "Validációs hiba (RFC 9457)"),
            @ApiResponse(responseCode = "401", description = "Hiányzó hitelesítés (RFC 9457)"),
            @ApiResponse(responseCode = "403", description = "Más felhasználó erőforrása (RFC 9457)"),
            @ApiResponse(responseCode = "404", description = "Nem található végigjátszás vagy játék (RFC 9457)"),
            @ApiResponse(responseCode = "415", description = "Nem támogatott Content-Type (RFC 9457)")
    })
    public ResponseEntity<EntityModel<PlaythroughResponse>> replacePlaythrough(
            @PathVariable Long playthroughId,
            @Valid @RequestBody PlaythroughPutRequest request,
            Authentication authentication
    ) {
        Playthrough updated = playthroughService.replace(playthroughId, request, authentication.getName());
        return ResponseEntity.ok()
                .eTag(updated.getEtagValue())
                .lastModified(updated.getUpdatedAt())
                .varyBy("Origin", "Accept", "Authorization")
                .body(playthroughModelAssembler.toModel(updated));
    }

    @PatchMapping(value = "/{playthroughId}", consumes = MERGE_PATCH_MEDIA_TYPE)
    @Operation(
            summary = "Végigjátszás részleges módosítása (RFC 7396 JSON Merge Patch)",
            description = "Kötelező Content-Type: application/merge-patch+json. A kihagyott mezők változatlanok maradnak, az opcionális mezők null értékkel törölhetők.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MERGE_PATCH_MEDIA_TYPE,
                            examples = @ExampleObject(
                                    name = "Állapot módosítása és jegyzet törlése",
                                    value = "{\"status\": \"COMPLETED\", \"rating\": 10, \"notes\": null, \"completedAt\": \"2026-12-09\"}"
                            )
                    )
            )
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sikeres részleges módosítás"),
            @ApiResponse(responseCode = "401", description = "Hiányzó hitelesítés (RFC 9457)"),
            @ApiResponse(responseCode = "403", description = "Más felhasználó erőforrása (RFC 9457)"),
            @ApiResponse(responseCode = "404", description = "A végigjátszás nem található (RFC 9457)"),
            @ApiResponse(responseCode = "415", description = "Nem application/merge-patch+json Content-Type (RFC 9457)"),
            @ApiResponse(responseCode = "422", description = "Érvénytelen PATCH művelet (RFC 9457)")
    })
    public ResponseEntity<EntityModel<PlaythroughResponse>> patchPlaythrough(
            @PathVariable Long playthroughId,
            @RequestBody JsonNode patchNode,
            Authentication authentication
    ) {
        Playthrough patched = playthroughService.applyMergePatch(playthroughId, patchNode, authentication.getName());
        return ResponseEntity.ok()
                .eTag(patched.getEtagValue())
                .lastModified(patched.getUpdatedAt())
                .varyBy("Origin", "Accept", "Authorization")
                .body(playthroughModelAssembler.toModel(patched));
    }


    @DeleteMapping("/{playthroughId}")
    @Operation(
            summary = "Végigjátszás és játékalkalmainak törlése",
            description = "Véglegesen törli a végigjátszást és a hozzá tartozó összes játékalkalmat (204 No Content). Csak a tulajdonos törölheti."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Sikeresen törölve"),
            @ApiResponse(responseCode = "401", description = "Hiányzó hitelesítés (RFC 9457)"),
            @ApiResponse(responseCode = "403", description = "Más felhasználó erőforrása (RFC 9457)"),
            @ApiResponse(responseCode = "404", description = "A végigjátszás nem található (RFC 9457)")
    })
    public ResponseEntity<Void> deletePlaythrough(
            @PathVariable Long playthroughId,
            Authentication authentication
    ) {
        playthroughService.delete(playthroughId, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @RequestMapping(value = "/{playthroughId}", method = RequestMethod.OPTIONS)
    @Operation(summary = "Engedélyezett HTTP metódusok egyedi végigjátszáson")
    public ResponseEntity<Void> optionsPlaythroughItem(@PathVariable Long playthroughId) {
        return ResponseEntity.ok()
                .allow(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE, HttpMethod.OPTIONS)
                .build();
    }

}
