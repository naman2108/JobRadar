package com.jobradar.jobs.providers;

import com.fasterxml.jackson.databind.JsonNode;
import com.jobradar.jobs.JobDto;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
public class RemoteOkProvider implements JobProvider {
    private final RestClient http;

    public RemoteOkProvider(RestClient jobHttpClient) { this.http = jobHttpClient; }

    @Override public String name() { return "RemoteOK"; }

    @Override
    public List<JobDto> fetch() {
        JsonNode root = http.get().uri("https://remoteok.com/api").retrieve().body(JsonNode.class);
        List<JobDto> out = new ArrayList<>();
        if (root == null || !root.isArray()) return out;
        for (JsonNode j : root) {
            // first element of the feed is a legal notice, not a job
            if (!j.has("position") || !j.has("epoch")) continue;
            int min = j.path("salary_min").asInt(0);
            int max = j.path("salary_max").asInt(0);
            String salary = min > 0 ? "$" + min / 1000 + "k" + (max > 0 ? " - $" + max / 1000 + "k" : "") : "";
            String loc = j.path("location").asText("");
            out.add(new JobDto(
                    "remoteok-" + j.path("id").asText(),
                    j.path("position").asText(),
                    j.path("company").asText(),
                    loc.isBlank() ? "Remote" : loc,
                    "",
                    name(),
                    j.path("url").asText(),
                    Instant.ofEpochSecond(j.path("epoch").asLong()),
                    JobUtil.firstN(JobUtil.strings(j.path("tags")), 5),
                    salary));
        }
        return out;
    }
}
