package com.cinestream.android.model;

public enum Genre {
    ALL("", 0, 0),
    ACTION("Action", 28, 10759),
    ADVENTURE("Adventure", 12, 10759),
    ANIMATION("Animation", 16, 16),
    COMEDY("Comedy", 35, 35),
    CRIME("Crime", 80, 80),
    DOCUMENTARY("Documentary", 99, 99),
    DRAMA("Drama", 18, 18),
    FAMILY("Family", 10751, 10751),
    FANTASY("Fantasy", 14, 10765),
    HISTORY("History", 36, 0),
    HORROR("Horror", 27, 0, "horror"),
    MUSIC("Music", 10402, 0),
    MYSTERY("Mystery", 9648, 9648),
    ROMANCE("Romance", 10749, 0),
    SCIENCE_FICTION("Science Fiction", 878, 10765),
    THRILLER("Thriller", 53, 0, "thriller"),
    WAR("War", 10752, 10768),
    WESTERN("Western", 37, 37);

    public final String label;
    public final String tvKeyword;
    private final int movieId;
    private final int tvId;

    Genre(String label, int movieId, int tvId) {
        this(label, movieId, tvId, "");
    }

    Genre(String label, int movieId, int tvId, String tvKeyword) {
        this.label = label;
        this.movieId = movieId;
        this.tvId = tvId;
        this.tvKeyword = tvKeyword;
    }

    public int idFor(String type) {
        return "movie".equals(type) ? movieId : tvId;
    }

    public boolean supports(String filter) {
        return this == ALL || !"tv".equals(filter) || tvId != 0 || !tvKeyword.isEmpty();
    }
}
