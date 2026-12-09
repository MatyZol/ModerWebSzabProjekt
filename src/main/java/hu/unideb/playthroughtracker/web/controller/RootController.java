package hu.unideb.playthroughtracker.web.controller;

import hu.unideb.playthroughtracker.web.dto.ApiRootModel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.UriTemplate;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.concurrent.TimeUnit;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;

@RestController
@RequestMapping(
        value = "/api/v1",
        produces = {MediaTypes.HAL_JSON_VALUE, MediaType.APPLICATION_JSON_VALUE}
)
@Tag(name = "1. Belépési pont (Discovery)", description = "Az API gyökér belépési pontja a HATEOAS navigáció elindításához")
public class RootController {

    @GetMapping
    @Operation(
            summary = "API belépési pont lekérdezése",
            description = "Visszaadja az API alapadatait és a fő erőforrásokhoz vezető HAL/HATEOAS linkeket."
    )
    @ApiResponse(responseCode = "200",description = "Sikeres lekérdezés")
    @ApiResponse(responseCode = "406",description = "Nem támogatott Accept fejléc (RFC 9457)")
    public ResponseEntity<ApiRootModel> getRoot(){
        ApiRootModel root = new ApiRootModel(
                "Video Game Playthrough & Session Tracker API",
                "1.0.0",
                "Szigorúan RESTful (RMM Level 3) videójáték-katalógus, végigjátszás- és játékalkalom-nyilvántartó API."
        );

        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        String gamesBaseUrl = linkTo(GameController.class).toUri().toString();

        root.add(linkTo(RootController.class).withSelfRel());
        root.add(linkTo(GameController.class).withRel("games"));
        root.add(linkTo(PlaythroughController.class).withRel("playthroughs"));
        root.add(Link.of(UriTemplate.of(gamesBaseUrl + "{?genre,platform,title,page,size,sort}"), IanaLinkRelations.SEARCH));
        root.add(Link.of(baseUrl + "/v3/api-docs.yaml", IanaLinkRelations.DESCRIBED_BY));

        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(300, TimeUnit.SECONDS).cachePublic())
                .varyBy("Origin","Accept")
                .body(root);
    }

    @RequestMapping(method = RequestMethod.OPTIONS)
    @Operation(summary = "Engedélyezett HTTP metódusok lekérdezése a belépési ponton")
    @ApiResponse(responseCode = "200", description = "Allow fejlécben a támogatott metódusok")
    public ResponseEntity<Void> optionsRoot() {
        return ResponseEntity.ok()
                .allow(HttpMethod.GET,HttpMethod.HEAD,HttpMethod.OPTIONS)
                .build();
    }
}
