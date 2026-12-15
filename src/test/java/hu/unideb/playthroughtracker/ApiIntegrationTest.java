package hu.unideb.playthroughtracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.hateoas.MediaTypes;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void rootEndpointReturnsHalLinksStrictCspAndIsStateless() throws Exception {
        mockMvc.perform(get("/api/v1").accept(MediaTypes.HAL_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaTypes.HAL_JSON))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL,containsString("public")))
                .andExpect(header().string("Content-Security-Policy","default-src 'none'; frame-ancestors 'none'"))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
                .andExpect(jsonPath("$._links.self.href").exists())
                .andExpect(jsonPath("$._links.describedBy.href").exists())
                .andExpect(jsonPath("$._links.search.templated").value(true))
                .andExpect(jsonPath("$._links['vg:games'].href").exists())
                .andExpect(jsonPath("$._links['vg:playthroughs'].href").exists())
                .andExpect(jsonPath("$._links.curies[0].name").value("vg"));
    }

    @Test
    void optionsAndHeadAreSupportedAcrossResources() throws Exception {
        mockMvc.perform(options("/api/v1"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ALLOW,containsString("GET")))
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("HEAD")))
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("OPTIONS")));

        mockMvc.perform(options("/api/v1/playthroughs/1"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("PATCH")))
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("DELETE")));

        mockMvc.perform(head("/api/v1/games/1"))
                .andExpect(status().isOk())
                .andExpect(header().exists(HttpHeaders.ETAG))
                .andExpect(header().exists(HttpHeaders.CACHE_CONTROL))
                .andExpect(header().exists(HttpHeaders.LAST_MODIFIED));
    }

    @Test
    void corsPreflightAllowsAuthenticatedCrossOriginRequests() throws Exception {
        mockMvc.perform(options("/api/v1/playthroughs/1")
                .header(HttpHeaders.ORIGIN,"http://localhost:3000")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization, Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS,containsString("PATCH")));
    }

    @Test
    void openApiAndSwaggerUiHaveRelaxedCsp() throws Exception {
        mockMvc.perform(get("/v3/api-docs.yaml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("openapi:")))
                .andExpect(header().string("Content-Security-Policy",containsString("'unsafe-inline'")));

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy",containsString("script-src 'self' 'unsafe-inline'")))
                .andExpect(header().string("Content-Security-Policy",not(nullValue())));
    }


    @Test
    void unauthenticatedAccessToPlaythroughsReturns401ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/v1/playthroughs"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("Basic")))
                .andExpect(header().string("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.type").exists())
                .andExpect(jsonPath("$.instance").value("/api/v1/playthroughs"));
    }

    @Test
    void usersAreIsolatedAndCrossUserAccessReturns403ProblemDetail() throws Exception {
        mockMvc.perform(get("/api/v1/playthroughs").with(httpBasic("player1", "player1pass")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("private")))
                .andExpect(jsonPath("$._embedded['vg:playthroughs'].length()").value(4))
                .andExpect(jsonPath("$._embedded['vg:playthroughs'][0].ownerUsername").value("player1"));

        mockMvc.perform(get("/api/v1/playthroughs/1").with(httpBasic("player2", "player2pass")))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.title").value("Forbidden"));

        mockMvc.perform(delete("/api/v1/playthroughs/1").with(httpBasic("player2", "player2pass")))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void playthroughCrudLifecycleWorks() throws Exception {
        String createJson = """
                {
                  "gameId": 1,
                  "runTitle": "Teszt Speedrun",
                  "status": "BACKLOG",
                  "difficulty": "Hard",
                  "notes": "Eredeti jegyzet"
                }
                """;

        String location = mockMvc.perform(post("/api/v1/playthroughs")
                        .with(httpBasic("player1", "player1pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.ownerUsername").value("player1"))
                .andExpect(jsonPath("$._links['vg:log-session']").doesNotExist())
                .andReturn()
                .getResponse()
                .getHeader(HttpHeaders.LOCATION);

        // PUT teljes csere
        String putJson = """
                {
                  "gameId": 1,
                  "runTitle": "Frissített Speedrun",
                  "status": "PLAYING",
                  "difficulty": "Very Hard",
                  "rating": 9,
                  "notes": "Már folyamatban"
                }
                """;

        mockMvc.perform(put(location)
                        .with(httpBasic("player1", "player1pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runTitle").value("Frissített Speedrun"))
                .andExpect(jsonPath("$.status").value("PLAYING"))
                .andExpect(jsonPath("$._links['vg:log-session'].href").exists()); // PLAYING -> megjelent a link!

        // DELETE
        mockMvc.perform(delete(location).with(httpBasic("player1", "player1pass")))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(location).with(httpBasic("player1", "player1pass")))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void mergePatchFollowsRfc7396AndRejectsInvalidMediaTypeOrNullRequiredField() throws Exception {

        String createJson = """
                {
                  "gameId": 2,
                  "runTitle": "Patch Teszt Menet",
                  "status": "PLAYING",
                  "difficulty": "Normal",
                  "rating": 7,
                  "notes": "Ezt majd töröljük null-lal"
                }
                """;
        String location = mockMvc.perform(post("/api/v1/playthroughs")
                        .with(httpBasic("player1", "player1pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);

        //Unsupported Media Type
        mockMvc.perform(patch(location)
                        .with(httpBasic("player1", "player1pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\": 10}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        // Kötelező mező null-ra állítása
        mockMvc.perform(patch(location)
                        .with(httpBasic("player1", "player1pass"))
                        .contentType("application/merge-patch+json")
                        .content("{\"status\": null}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        // Érvényes PATCH: rating frissül, notes törlődik (null), difficulty változatlan marad!
        mockMvc.perform(patch(location)
                        .with(httpBasic("player1", "player1pass"))
                        .contentType("application/merge-patch+json")
                        .content("{\"rating\": 10, \"notes\": null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(10))
                .andExpect(jsonPath("$.notes").value(nullValue()))
                .andExpect(jsonPath("$.difficulty").value("Normal"));

        // Takarítás
        mockMvc.perform(delete(location).with(httpBasic("player1", "player1pass")))
                .andExpect(status().isNoContent());
    }


    @Test
    void sessionsRespectPlaythroughStateAndOwnership() throws Exception {
        String sessionJson = """
                {
                  "sessionDate": "2026-12-10",
                  "durationMinutes": 90,
                  "progressionNote": "Radahn legyőzése Caelidben",
                  "achievementsUnlocked": 1
                }
                """;


        String sessionLocation = mockMvc.perform(post("/api/v1/playthroughs/1/sessions")
                        .with(httpBasic("player1", "player1pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sessionJson))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$._links.up.href").exists())
                .andReturn().getResponse().getHeader(HttpHeaders.LOCATION);


        mockMvc.perform(delete(sessionLocation).with(httpBasic("player1", "player1pass")))
                .andExpect(status().isNoContent());


        mockMvc.perform(post("/api/v1/playthroughs/2/sessions")
                        .with(httpBasic("player1", "player1pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sessionJson))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));


        mockMvc.perform(get("/api/v1/playthroughs/1/sessions")
                        .with(httpBasic("player2", "player2pass")))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    //Feltételes GET
    @Test
    void conditionalGetWithMatchingEtagReturns304NotModified() throws Exception {
        String etag = mockMvc.perform(get("/api/v1/playthroughs/1")
                        .with(httpBasic("player1", "player1pass")))
                .andExpect(status().isOk())
                .andExpect(header().exists(HttpHeaders.ETAG))
                .andExpect(header().exists(HttpHeaders.LAST_MODIFIED))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("private")))
                .andReturn().getResponse().getHeader(HttpHeaders.ETAG);

        mockMvc.perform(get("/api/v1/playthroughs/1")
                        .with(httpBasic("player1", "player1pass"))
                        .header(HttpHeaders.IF_NONE_MATCH, etag))
                .andExpect(status().isNotModified())
                .andExpect(header().string(HttpHeaders.ETAG, etag))
                .andExpect(content().string(""));
    }

    @Test
    void errorResponses() throws Exception {
        // 406: Accept: application/xml
        mockMvc.perform(get("/api/v1/games").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(406));

        // 415: Content-Type: text/plain
        mockMvc.perform(post("/api/v1/games")
                        .with(httpBasic("player1", "player1pass"))
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("nem json"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(415));

        // 400: Hibás validáció
        mockMvc.perform(post("/api/v1/games")
                        .with(httpBasic("player1", "player1pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"\", \"developer\": \"\", \"genre\": \"RPG\", \"platform\": \"PC\", \"releaseYear\": 1800}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.releaseYear").exists());

        // 404: Nem létező játék
        mockMvc.perform(get("/api/v1/games/9999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

}
