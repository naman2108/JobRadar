package com.jobradar.jobs.providers;

import com.fasterxml.jackson.databind.JsonNode;
import com.jobradar.jobs.JobDto;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
public class ArbeitnowProvider implements JobProvider {
    private final RestClient http;

    public ArbeitnowProvider(RestClient jobHttpClient) { this.http = jobHttpClient; }

    @Override public String name() { return "Arbeitnow"; }

    @Override
    public List<JobDto> fetch() {
        JsonNode root = http.get().uri("https://www.arbeitnow.com/api/job-board-api")
                .retrieve().body(JsonNode.class);
        List<JobDto> out = new ArrayList<>();
        if (root == null) return out;
        for (JsonNode j : root.path("data")) {
            long created = j.path("created_at").asLong(0);
            if (created == 0) continue;
            String loc = j.path("location").asText("");
            if (j.path("remote").asBoolean(false)) loc = loc.isBlank() ? "Remote" : loc + " (Remote)";
            List<String> types = JobUtil.strings(j.path("job_types"));
            out.add(new JobDto(
                    "arbeitnow-" + j.path("slug").asText(),
                    j.path("title").asText(),
                    j.path("company_name").asText(),
                    loc,
                    types.isEmpty() ? "" : types.get(0),
                    name(),
                    j.path("url").asText(),
                    Instant.ofEpochSecond(created),
                    JobUtil.firstN(JobUtil.strings(j.path("tags")), 5),
                    ""));
        }
        return out;
    }
}
