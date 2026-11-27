package hu.unideb.playthroughtracker.domain;

public enum PlaythroughStatus {
    BACKLOG,
    PLAYING,
    COMPLETED,
    DROPPED;

    public boolean canLogSessions(){
        return this == PLAYING;
    }

}

