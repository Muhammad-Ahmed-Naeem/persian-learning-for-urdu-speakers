package com.persianlearning.contract.mapper;

// WP-02: implement on the server to map evaluation output into ExerciseResultDTO (safe to include model answers now).
// WP-03: implement on the client if you map ExerciseResultDTO into Swing display panels/rows.
public interface ResultMapper<Source, Target> {

    Target mapResult(Source source);
}
