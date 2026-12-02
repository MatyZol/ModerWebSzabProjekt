package hu.unideb.playthroughtracker.config;


import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Video Game Playthrough & Session Tracker API",
                version = "1.0.0",
                description = "Szigorúan RESTful (Richardson Maturity Model Level 3 / HAL HATEOAS) Web API "
        + "videójáték-katalógus, felhasználói végigjátszások és játékalkalmak kezelésére. "
        + "Hitelesítés: állapotmentes HTTP Basic (tesztfelhasználók: player1 / player1pass, player2 / player2pass)."
        )
)
@SecurityScheme(
        name = "basicAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "basic",
        description = "Állapotmentes HTTP Basic hitelesítés (player1 / player1pass vagy player2 / player2pass)"
)
public class OpenApiConfig {
}
