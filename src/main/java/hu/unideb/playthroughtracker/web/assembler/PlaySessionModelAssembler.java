package hu.unideb.playthroughtracker.web.assembler;

import hu.unideb.playthroughtracker.domain.PlaySession;
import hu.unideb.playthroughtracker.web.controller.PlaythroughController;
import hu.unideb.playthroughtracker.web.controller.RootController;
import hu.unideb.playthroughtracker.web.controller.PlaySessionController;
import hu.unideb.playthroughtracker.web.dto.PlaySessionResponse;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class PlaySessionModelAssembler implements RepresentationModelAssembler<PlaySession, EntityModel<PlaySessionResponse>>
{
    @Override
    public EntityModel<PlaySessionResponse> toModel(PlaySession session) {
        Long playthroughId = session.getPlaythrough().getId();
        Long sessionId = session.getId();

        return EntityModel.of(
                PlaySessionResponse.fromEntity(session),
                linkTo(methodOn(PlaySessionController.class).getSession(playthroughId,sessionId,null,null)).withSelfRel(),
                linkTo(methodOn(PlaySessionController.class).getSession(playthroughId,sessionId,null,null)).withRel(IanaLinkRelations.EDIT),
                linkTo(methodOn(PlaySessionController.class).getAllSessions(playthroughId,null)).withRel(IanaLinkRelations.COLLECTION),
                linkTo(PlaythroughController.class).slash(playthroughId).withRel(IanaLinkRelations.UP),
                linkTo(RootController.class).withRel(IanaLinkRelations.START)
        );
    }
}
