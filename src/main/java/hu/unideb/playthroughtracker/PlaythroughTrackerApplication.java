package hu.unideb.playthroughtracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * A Video Game Playthrough &amp; Session Tracker RESTful Web API belépési pontja.
 */
@SpringBootApplication
public class PlaythroughTrackerApplication {

    public static void main(String[] args) {
        SpringApplication.run(PlaythroughTrackerApplication.class, args);
    }
}
