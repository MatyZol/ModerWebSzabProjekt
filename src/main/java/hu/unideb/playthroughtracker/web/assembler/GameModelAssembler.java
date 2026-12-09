package hu.unideb.playthroughtracker.web.assembler;

import hu.unideb.playthroughtracker.domain.Game;
import hu.unideb.playthroughtracker.web.controller.GameController;
import hu.unideb.playthroughtracker.web.controller.PlaythroughController;
import hu.unideb.playthroughtracker.web.controller.RootController;
import hu.unideb.playthroughtracker.web.dto.GameResponse;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;

@Component
public class GameModelAssembler implements RepresentationModelAssembler<Game, EntityModel<GameResponse>> {

    @Override
    public EntityModel<GameResponse> toModel(Game game) {
        String relatedPlaythroughsHref = linkTo(PlaythroughController.class)
                .toUriComponentsBuilder()
                .queryParam("gameId",game.getId())
                .toUriString();

        return EntityModel.of(
                GameResponse.fromEntity(game),
                linkTo(GameController.class).slash(game.getId()).withSelfRel(),
                linkTo(GameController.class).slash(game.getId()).withRel(IanaLinkRelations.EDIT),
                linkTo(GameController.class).withRel(IanaLinkRelations.COLLECTION),
                Link.of(relatedPlaythroughsHref,IanaLinkRelations.RELATED),
                linkTo(RootController.class).withRel(IanaLinkRelations.START)
        );
    }
}
