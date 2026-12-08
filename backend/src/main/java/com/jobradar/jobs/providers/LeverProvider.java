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
 * Official career pages of companies that hire through Lever (jobs.lever.co/<company>).
 * Only India-based roles are kept.
 */
@Component
public class LeverProvider implements JobProvider {
    private static final Logger log = LoggerFactory.getLogger(LeverProvider.class);

    private final RestClient http;
    private final List<String> companies;

    public LeverProvider(RestClient jobHttpClient, @Value("${app.jobs.lever-companies:}") String companies) {
        this.http = jobHttpClient;
        this.companies = Arrays.stream(companies.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    @Override public String name() { return "Company careers (Lever)"; }

    @Override
    public List<JobDto> fetch() {
        List<JobDto> out = new ArrayList<>();
        for (String company : companies) {
            try {
                JsonNode root = http.get().uri("https://api.lever.co/v0/postings/{c}?mode=json", company)
                        .retrieve().body(JsonNode.class);
                if (root == null || !root.isArray()) continue;
                for (JsonNode j : root) {
                    JsonNode cat = j.path("categories");
                    String location = cat.path("location").asText("");
                    boolean india = "IN".equalsIgnoreCase(j.path("country").asText("")) || IndiaLocations.matches(location);
                    if (!india) continue;
                    long created = j.path("createdAt").asLong(0);
                    if (created == 0) continue;
                    List<String> tags = new ArrayList<>();
                    for (String key : List.of("team", "department")) {
                        String v = cat.path(key).asText("");
                        if (!v.isBlank() && !tags.contains(v)) tags.add(v);
                    }
                    out.add(new JobDto(
                            "lever-" + company + "-" + j.path("id").asText(),
                            j.path("text").asText(),
                            pretty(company),
                            location.isBlank() ? "India" : location,
                            cat.path("commitment").asText(""),
                            name(),
                            j.path("hostedUrl").asText(),
                            Instant.ofEpochMilli(created),
                            JobUtil.firstN(tags, 5),
                            ""));
                }
            } catch (Exception e) {
                log.warn("Lever company '{}' skipped: {}", company, e.getMessage());
            }
        }
        return out;
    }

    private static String pretty(String slug) {
        return slug.isEmpty() ? slug : Character.toUpperCase(slug.charAt(0)) + slug.substring(1);
    }
}
