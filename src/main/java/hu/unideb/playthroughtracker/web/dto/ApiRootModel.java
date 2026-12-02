package hu.unideb.playthroughtracker.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.hateoas.RepresentationModel;

@Schema(description = "Az API gyökér belépési pontja (HATEOAS navigáció kiindulópontja)")
public class ApiRootModel extends RepresentationModel<ApiRootModel> {

    @Schema(description = "Az API neve", example = "Video Game Playthrough & Session Tracker API")
    private final String apiName;

    @Schema(description = "Az API verziója", example = "1.0.0")
    private final String version;

    @Schema(description = "Rövid leírás", example = "Indulj ki a _links mezőből az erőforrások felfedezéséhez.")
    private final String description;


    public ApiRootModel(String apiName, String version, String description) {
        this.apiName = apiName;
        this.version = version;
        this.description = description;
    }

    public String getApiName() {
        return apiName;
    }

    public String getVersion() {
        return version;
    }

    public String getDescription() {
        return description;
    }
}
