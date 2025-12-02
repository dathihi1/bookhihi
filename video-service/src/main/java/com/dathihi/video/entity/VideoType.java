package com.dathihi.video.entity;

public enum VideoType {
    // Movie content types
    MOVIE("Movie"),
    DOCUMENTARY("Documentary"),
    SHORT_FILM("Short Film"),
    TRAILER("Trailer"),
    BEHIND_THE_SCENES("Behind the Scenes"),

    // Series content types
    SERIES_EPISODE("Series Episode"),
    SERIES_TRAILER("Series Trailer"),
    SERIES_BONUS("Series Bonus Content"),
    SERIES_RECAP("Series Recap"),
    SERIES_INTERVIEW("Series Interview"),

    // Live content types
    LIVE_STREAM("Live Stream"),
    LIVE_EVENT("Live Event"),
    LIVE_CONCERT("Live Concert"),
    LIVE_SPORTS("Live Sports"),
    LIVE_NEWS("Live News"),

    // Educational content
    EDUCATIONAL("Educational"),
    TUTORIAL("Tutorial"),
    LECTURE("Lecture"),
    COURSE("Course"),
    WEBINAR("Webinar"),

    // Entertainment content
    MUSIC_VIDEO("Music Video"),
    COMEDY_SPECIAL("Comedy Special"),
    VARIETY_SHOW("Variety Show"),
    GAME_SHOW("Game Show"),
    REALITY_SHOW("Reality Show"),

    // News and informational
    NEWS_CLIP("News Clip"),
    WEATHER_REPORT("Weather Report"),
    INVESTIGATIVE_REPORT("Investigative Report"),
    INTERVIEW("Interview"),
    PODCAST("Podcast"),

    // User generated content
    USER_GENERATED("User Generated"),
    VLOG("Vlog"),
    REVIEW("Review"),
    REACTION("Reaction"),
    CHALLENGE("Challenge"),

    // Promotional content
    PROMOTIONAL("Promotional"),
    ADVERTISEMENT("Advertisement"),
    PUBLIC_SERVICE_ANNOUNCEMENT("Public Service Announcement"),
    SPONSORED_CONTENT("Sponsored Content"),

    // Special content types
    CLIP("Clip"),
    HIGHLIGHT("Highlight"),
    RECAP("Recap"),
    COMPILATION("Compilation"),
    ANIMATION("Animation");

    private final String displayName;

    VideoType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isMovieContent() {
        return this == MOVIE || this == DOCUMENTARY || this == SHORT_FILM ||
               this == TRAILER || this == BEHIND_THE_SCENES;
    }

    public boolean isSeriesContent() {
        return this == SERIES_EPISODE || this == SERIES_TRAILER || this == SERIES_BONUS ||
               this == SERIES_RECAP || this == SERIES_INTERVIEW;
    }

    public boolean isLiveContent() {
        return this == LIVE_STREAM || this == LIVE_EVENT || this == LIVE_CONCERT ||
               this == LIVE_SPORTS || this == LIVE_NEWS;
    }

    public boolean isEducationalContent() {
        return this == EDUCATIONAL || this == TUTORIAL || this == LECTURE ||
               this == COURSE || this == WEBINAR;
    }

    public boolean isEntertainmentContent() {
        return this == MUSIC_VIDEO || this == COMEDY_SPECIAL || this == VARIETY_SHOW ||
               this == GAME_SHOW || this == REALITY_SHOW;
    }

    public boolean isNewsContent() {
        return this == NEWS_CLIP || this == WEATHER_REPORT || this == INVESTIGATIVE_REPORT ||
               this == INTERVIEW || this == PODCAST;
    }

    public boolean isUserGeneratedContent() {
        return this == USER_GENERATED || this == VLOG || this == REVIEW ||
               this == REACTION || this == CHALLENGE;
    }

    public boolean isPromotionalContent() {
        return this == PROMOTIONAL || this == ADVERTISEMENT || this == PUBLIC_SERVICE_ANNOUNCEMENT ||
               this == SPONSORED_CONTENT;
    }

    public boolean isShortFormContent() {
        return this == SHORT_FILM || this == CLIP || this == TRAILER ||
               this == HIGHLIGHT || this == RECAP;
    }

    public boolean isLongFormContent() {
        return this == MOVIE || this == DOCUMENTARY || this == SERIES_EPISODE ||
               this == LIVE_EVENT || this == LIVE_CONCERT || this == COMEDY_SPECIAL;
    }

    public boolean requiresTranscoding() {
        // Live content and user content typically don't need transcoding
        return !isLiveContent() && !isUserGeneratedContent();
    }

    public boolean supportsMultipleQualities() {
        // Premium content typically supports multiple qualities
        return isMovieContent() || isSeriesContent() || isEducationalContent() ||
               isEntertainmentContent();
    }

    public boolean supportsOfflineDownload() {
        // Only certain types support offline download
        return isMovieContent() || isSeriesContent() || isEducationalContent();
    }

    public boolean supportsSubtitles() {
        // Most content types support subtitles
        return isMovieContent() || isSeriesContent() || isEducationalContent() ||
               isEntertainmentContent() || isNewsContent();
    }

    public boolean supportsLiveStreaming() {
        return isLiveContent();
    }

    public boolean supportsDVR() {
        // Only certain live events support DVR functionality
        return this == LIVE_EVENT || this == LIVE_CONCERT || this == LIVE_SPORTS;
    }

    public boolean requiresModeration() {
        // User generated content typically requires moderation
        return isUserGeneratedContent() || this == COMMENT || this == REACTION;
    }

    public boolean isPremiumContent() {
        // Movie, series, and entertainment content is typically premium
        return isMovieContent() || isSeriesContent() || isEntertainmentContent() ||
               isEducationalContent() || this == LIVE_CONCERT;
    }

    public boolean supportsMonetization() {
        // Most content can be monetized except some promotional types
        return !isPromotionalContent() && this != PUBLIC_SERVICE_ANNOUNCEMENT;
    }

    public boolean supportsAnalytics() {
        // All content types support analytics
        return true;
    }

    public int getRecommendedDurationMinutes() {
        switch (this) {
            case MOVIE: return 120;  // 2 hours
            case DOCUMENTARY: return 90;
            case SHORT_FILM: return 15;
            case TRAILER: return 3;
            case SERIES_EPISODE: return 45;
            case SERIES_TRAILER: return 2;
            case SERIES_BONUS: return 10;
            case TUTORIAL: return 20;
            case MUSIC_VIDEO: return 4;
            case VLOG: return 10;
            case NEWS_CLIP: return 3;
            case CLIP: return 5;
            case HIGHLIGHT: return 8;
            default: return 30;
        }
    }

    public String getCategory() {
        if (isMovieContent()) return "Movies";
        if (isSeriesContent()) return "Series";
        if (isLiveContent()) return "Live";
        if (isEducationalContent()) return "Educational";
        if (isEntertainmentContent()) return "Entertainment";
        if (isNewsContent()) return "News";
        if (isUserGeneratedContent()) return "User Generated";
        if (isPromotionalContent()) return "Promotional";
        return "Other";
    }

    public boolean isAgeRestricted() {
        // Some content types may be age restricted by default
        return this == LIVE_SPORTS || this == ADVERTISEMENT || this == REALITY_SHOW;
    }

    public boolean supportsInteractiveFeatures() {
        // Live content and educational content often supports interactive features
        return isLiveContent() || isEducationalContent();
    }
}