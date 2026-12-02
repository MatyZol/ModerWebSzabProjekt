package hu.unideb.playthroughtracker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.hateoas.UriTemplate;
import org.springframework.hateoas.mediatype.hal.CurieProvider;
import org.springframework.hateoas.mediatype.hal.DefaultCurieProvider;

@Configuration
public class HateoasConfig {

    @Bean
    public CurieProvider curieProvider() {
        return new DefaultCurieProvider(
                "vg",
                UriTemplate.of("https://api.playthrough-tracker.local/rels/{rel}")
        );
    }
}
