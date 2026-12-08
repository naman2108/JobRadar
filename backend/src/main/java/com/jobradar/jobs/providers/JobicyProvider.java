package com.jobradar.jobs.providers;

import com.fasterxml.jackson.databind.JsonNode;
import com.jobradar.jobs.JobDto;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
public class JobicyProvider implements JobProvider {
    private final RestClient http;

    public JobicyProvider(RestClient jobHttpClient) { this.http = jobHttpClient; }

    @Override public String name() { return "Jobicy"; }

    @Override
    public List<JobDto> fetch() {
        JsonNode root = http.get().uri("https://jobicy.com/api/v2/remote-jobs?count=50")
                .retrieve().body(JsonNode.class);
        List<JobDto> out = new ArrayList<>();
        if (root == null) return out;
        for (JsonNode j : root.path("jobs")) {
            Instant posted = JobUtil.parseDate(j.path("pubDate").asText(null));
            if (posted == null) continue;
            List<String> types = JobUtil.strings(j.path("jobType"));
            out.add(new JobDto(
                    "jobicy-" + j.path("id").asText(),
                    j.path("jobTitle").asText(),
                    j.path("companyName").asText(),
                    j.path("jobGeo").asText("Remote"),
                    types.isEmpty() ? "" : types.get(0),
                    name(),
                    j.path("url").asText(),
                    posted,
                    JobUtil.firstN(JobUtil.strings(j.path("jobIndustry")), 5),
                    ""));
        }
        return out;
    }
}
