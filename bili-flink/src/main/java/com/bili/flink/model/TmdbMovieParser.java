package com.bili.flink.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.flink.api.common.functions.MapFunction;

public class TmdbMovieParser implements MapFunction<String, TmdbMovie> {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public TmdbMovie map(String json) throws Exception {
        try {
            JsonNode node = MAPPER.readTree(json);
            TmdbMovie m = new TmdbMovie();
            m.tmdbId = node.path("tmdb_id").asLong();
            m.title = node.path("title").asText();
            m.originalTitle = node.path("original_title").asText();
            m.overview = node.path("overview").asText();
            m.releaseDate = node.path("release_date").asText();
            m.voteAverage = node.path("vote_average").asDouble();
            m.voteCount = node.path("vote_count").asInt();
            m.popularity = node.path("popularity").asDouble();
            m.posterPath = node.path("poster_path").asText();
            m.adult = node.path("adult").asBoolean() ? 1 : 0;
            m.originalLanguage = node.path("original_language").asText();
            m.sourceType = node.path("source_type").asText();
            m.ts = node.path("ts").asLong();
            return m;
        } catch (Exception e) {
            System.err.println("[PARSER][ERROR] " + e.getMessage());
            return null;
        }
    }
}