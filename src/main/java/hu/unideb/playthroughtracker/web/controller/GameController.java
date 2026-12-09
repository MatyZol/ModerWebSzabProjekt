package hu.unideb.playthroughtracker.web.controller;

import hu.unideb.playthroughtracker.domain.Game;
import hu.unideb.playthroughtracker.service.GameService;
import hu.unideb.playthroughtracker.web.assembler.GameModelAssembler;
import hu.unideb.playthroughtracker.web.dto.GameRequest;
import hu.unideb.playthroughtracker.web.dto.GameResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;

import java.net.URI;
import java.util.concurrent.TimeUnit;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
@RestController
@RequestMapping(
        value = "/api/v1/games",
        produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE}
)
@Tag(name = "2. Játékkatalógus (Games)", description = "A megosztott videójáték-katalógus megtekintése és bővítése")
public class GameController {

    private final GameService gameService;
    private final GameModelAssembler gameModelAssembler;
    private final PagedResourcesAssembler<Game> pagedResourcesAssembler;

    @SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
    public GameController(GameService gameService,
                          GameModelAssembler gameModelAssembler,
                          PagedResourcesAssembler<Game> pagedResourcesAssembler) {
        this.gameService = gameService;
        this.gameModelAssembler = gameModelAssembler;
        this.pagedResourcesAssembler = pagedResourcesAssembler;
    }

    @GetMapping
    @Operation(
            summary = "Játékok listázása és szűrése",
            description = "Lapozva visszaadja a közös videójáték-katalógus elemeit opcionális műfaj, platform és cím szerinti szűréssel."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sikeres lekérdezés (HAL lapozott gyűjtemény)"),
            @ApiResponse(responseCode = "406", description = "Nem támogatott Accept fejléc")
    })
    public ResponseEntity<PagedModel<EntityModel<GameResponse>>> getAllGames(
            @Parameter(description = "Szűrés műfajra (pl. RPG, Action RPG)") @RequestParam(required = false) String genre,
            @Parameter(description = "Szűrés platformra (pl. PC, PS5, Nintendo Switch)") @RequestParam(required = false) String platform,
            @Parameter(description = "Részsztring keresés a címben (pl. witcher)") @RequestParam(required = false) String title,
            @ParameterObject @PageableDefault(size = 10, sort = "id") Pageable pageable
    ){
        Page<Game> games = gameService.findAll(genre, platform, title, pageable);
        PagedModel<EntityModel<GameResponse>> model = pagedResourcesAssembler.toModel(games, gameModelAssembler);

        String gamesBaseUrl = linkTo(GameController.class).toUri().toString();
        model.add(linkTo(RootController.class).withRel(IanaLinkRelations.UP));
        model.add(Link.of(UriTemplate.of(gamesBaseUrl + "{?genre,platform,title,page,size,sort}"), IanaLinkRelations.SEARCH));

        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(60, TimeUnit.SECONDS).cachePublic())
                .varyBy("Origin", "Accept")
                .body(model);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirement(name = "basicAuth")
    @Operation(
            summary = "Új játék felvétele a katalógusba",
            description = "Hitelesített felhasználó (player1 vagy player2) új játékot adhat a közös katalógushoz. Siker esetén 201 Created és Location fejléc."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Játék sikeresen létrehozva (Location fejléccel)"),
            @ApiResponse(responseCode = "400", description = "Validációs hiba"),
            @ApiResponse(responseCode = "401", description = "Hiányzó vagy hibás hitelesítés"),
            @ApiResponse(responseCode = "409", description = "Már létezik ilyen játék ezen a platformon"),
            @ApiResponse(responseCode = "415", description = "Nem támogatott Content-Type")
    })
    public ResponseEntity<EntityModel<GameResponse>> createGame(@Valid @RequestBody GameRequest request) {
        Game created = gameService.create(request);
        EntityModel<GameResponse> model = gameModelAssembler.toModel(created);
        URI location = model.getRequiredLink(IanaLinkRelations.SELF).toUri();

        return ResponseEntity.created(location)
                .eTag(created.getEtagValue())
                .lastModified(created.getUpdatedAt())
                .varyBy("Origin", "Accept")
                .body(model);
    }

    @RequestMapping(method = RequestMethod.OPTIONS)
    @Operation(summary = "Engedélyezett HTTP metódusok a játékgyűjteményen")
    public ResponseEntity<Void> optionsGamesCollection() {
        return ResponseEntity.ok()
                .allow(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.POST, HttpMethod.OPTIONS)
                .build();
    }

    @GetMapping("/{gameId}")
    @Operation(
            summary = "Egyedi játék lekérdezése",
            description = "Visszaadja a kiválasztott játék adatait HAL linkekkel, ETag és Last-Modified fejlécekkel (feltételes GET / 304 támogatással)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sikeres lekérdezés"),
            @ApiResponse(responseCode = "304", description = "Not Modified – az erőforrás nem változott az ETag/Last-Modified óta"),
            @ApiResponse(responseCode = "404", description = "A játék nem található (RFC 9457)"),
            @ApiResponse(responseCode = "406", description = "Nem támogatott Accept fejléc (RFC 9457)")
    })
    public ResponseEntity<EntityModel<GameResponse>> getGame(
            @Parameter(description = "A játék azonosítója", example = "1") @PathVariable Long gameId,
            WebRequest webRequest
    ) {
        Game game = gameService.findById(gameId);
        CacheControl cacheControl = CacheControl.maxAge(60, TimeUnit.SECONDS).cachePublic();

        if (webRequest.checkNotModified(game.getEtagValue(), game.getUpdatedAt().toEpochMilli())) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                    .cacheControl(cacheControl)
                    .eTag(game.getEtagValue())
                    .lastModified(game.getUpdatedAt())
                    .varyBy("Origin", "Accept")
                    .build();
        }

        return ResponseEntity.ok()
                .cacheControl(cacheControl)
                .eTag(game.getEtagValue())
                .lastModified(game.getUpdatedAt())
                .varyBy("Origin", "Accept")
                .body(gameModelAssembler.toModel(game));
    }

    @PutMapping(value = "/{gameId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirement(name = "basicAuth")
    @Operation(
            summary = "Játék adatainak teljes cseréje (PUT)",
            description = "Hitelesített felhasználó lecserélheti egy meglévő játék adatait."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sikeres módosítás"),
            @ApiResponse(responseCode = "400", description = "Validációs hiba (RFC 9457)"),
            @ApiResponse(responseCode = "401", description = "Hiányzó hitelesítés (RFC 9457)"),
            @ApiResponse(responseCode = "404", description = "A játék nem található (RFC 9457)"),
            @ApiResponse(responseCode = "409", description = "Ütközés egy másik játékkal (RFC 9457)"),
            @ApiResponse(responseCode = "415", description = "Nem támogatott Content-Type (RFC 9457)")
    })
    public ResponseEntity<EntityModel<GameResponse>> replaceGame(
            @Parameter(description = "A módosítandó játék azonosítója", example = "1") @PathVariable Long gameId,
            @Valid @RequestBody GameRequest request
    ) {
        Game updated = gameService.replace(gameId, request);
        return ResponseEntity.ok()
                .eTag(updated.getEtagValue())
                .lastModified(updated.getUpdatedAt())
                .varyBy("Origin", "Accept")
                .body(gameModelAssembler.toModel(updated));
    }

    @RequestMapping(value = "/{gameId}", method = RequestMethod.OPTIONS)
    @Operation(summary = "Engedélyezett HTTP metódusok egyedi játékon")
    public ResponseEntity<Void> optionsGameItem(@PathVariable Long gameId) {
        return ResponseEntity.ok()
                .allow(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.PUT, HttpMethod.OPTIONS)
                .build();
    }

}
