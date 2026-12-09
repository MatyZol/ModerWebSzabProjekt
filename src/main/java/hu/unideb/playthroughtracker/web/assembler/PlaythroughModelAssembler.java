package hu.unideb.playthroughtracker.web.assembler;

import hu.unideb.playthroughtracker.domain.Playthrough;
import hu.unideb.playthroughtracker.web.controller.GameController;
import hu.unideb.playthroughtracker.web.controller.PlaythroughController;
import hu.unideb.playthroughtracker.web.controller.RootController;
import hu.unideb.playthroughtracker.web.controller.PlaySessionController;
import hu.unideb.playthroughtracker.web.dto.PlaythroughResponse;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class PlaythroughModelAssembler implements RepresentationModelAssembler<Playthrough, EntityModel<PlaythroughResponse>> {

    @Override
    public EntityModel<PlaythroughResponse> toModel(Playthrough playthrough) {
        EntityModel<PlaythroughResponse> model = EntityModel.of(
                PlaythroughResponse.fromEntity(playthrough),
                linkTo(PlaythroughController.class).slash(playthrough.getId()).withSelfRel(),
                linkTo(PlaythroughController.class).slash(playthrough.getId()).withRel(IanaLinkRelations.EDIT),
                linkTo(PlaythroughController.class).withRel(IanaLinkRelations.COLLECTION),
                linkTo(GameController.class).slash(playthrough.getGame().getId()).withRel(IanaLinkRelations.RELATED),
                linkTo(methodOn(PlaySessionController.class).getAllSessions(playthrough.getId(),null)).withRel("sessions"),
                linkTo(RootController.class).withRel(IanaLinkRelations.START));

        if(playthrough.getStatus().canLogSessions()){
            model.add(linkTo(methodOn(PlaySessionController.class).getAllSessions(playthrough.getId(),null)).withRel("log-session"));
        }
        return model;
    }
}
