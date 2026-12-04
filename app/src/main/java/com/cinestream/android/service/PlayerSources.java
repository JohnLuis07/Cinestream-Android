package com.cinestream.android.service;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class PlayerSources {
    public static final List<String> ALL = Collections.unmodifiableList(Arrays.asList(
        "BingeAPI", "VidLink", "Vidsrc.to"));

    public static boolean supports(String source, String id) {
        return ALL.contains(source) && (!"VidLink".equals(source) || id.matches("\\d+"));
    }

    public static String url(String source, String id, boolean tv, int season, int episode) {
        if (!id.matches("(?:\\d+|tt\\d+)")) {
            throw new IllegalArgumentException("Invalid title identifier.");
        }
        if (!supports(source, id)) {
            throw new IllegalArgumentException("This source requires a TMDB ID.");
        }
        if (tv && (season < 1 || episode < 1)) {
            throw new IllegalArgumentException("Select an aired episode first.");
        }
        String kind = tv ? "tv" : "movie";
        String suffix = tv ? "/" + season + "/" + episode : "";
        switch (source) {
            case "VidLink":
                return "https://vidlink.pro/" + kind + "/" + id + suffix;
            case "BingeAPI":
                return "https://bingeapi.st/embed/" + kind + "/" + id + suffix;
            default:
                return "https://vidsrc.to/embed/" + kind + "/" + id + suffix;
        }
    }
}
