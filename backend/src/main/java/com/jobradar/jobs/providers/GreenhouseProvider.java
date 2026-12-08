package com.jobradar.jobs.providers;

import com.fasterxml.jackson.databind.JsonNode;
import com.jobradar.jobs.IndiaLocations;
import com.jobradar.jobs.JobDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Official career pages of companies that hire through Greenhouse. Each company publishes its openings as public JSON.
 * The board name is the last part of its careers URL: boards.greenhouse.io/<board>. Only India-based roles are kept.
 */
@Component
public class GreenhouseProvider implements JobProvider {
    private static final Logger log = LoggerFactory.getLogger(GreenhouseProvider.class);

    private final RestClient http;
    private final List<String> boards;

    public GreenhouseProvider(RestClient jobHttpClient, @Value("${app.jobs.greenhouse-boards:}") String boards) {
        this.http = jobHttpClient;
        this.boards = Arrays.stream(boards.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    @Override public String name() { return "Company careers (Greenhouse)"; }

    @Override
    public List<JobDto> fetch() {
        List<JobDto> out = new ArrayList<>();
        for (String board : boards) {
            try {
                // content=true is needed to get first_published, the real posting date (updated_at changes on every edit)
                JsonNode root = http.get().uri("https://boards-api.greenhouse.io/v1/boards/{b}/jobs?content=true", board)
                        .retrieve().body(JsonNode.class);
                if (root == null) continue;
                for (JsonNode j : root.path("jobs")) {
                    String location = j.path("location").path("name").asText("");
                    if (!IndiaLocations.matches(location)) continue;
                    Instant posted = JobUtil.parseDate(j.path("first_published").asText(null));
                    if (posted == null) posted = JobUtil.parseDate(j.path("updated_at").asText(null));
                    if (posted == null) continue;
                    List<String> tags = new ArrayList<>();
                    j.path("departments").forEach(d -> tags.add(d.path("name").asText()));
                    out.add(new JobDto(
                            "gh-" + board + "-" + j.path("id").asText(),
                            j.path("title").asText(),
                            j.path("company_name").asText(board),
                            location,
                            "",
                            name(),
                            j.path("absolute_url").asText(),
                            posted,
                            JobUtil.firstN(tags, 5),
                            ""));
                }
            } catch (Exception e) {
                log.warn("Greenhouse board '{}' skipped: {}", board, e.getMessage());
            }
        }
        return out;
    }
}
