package com.jobradar.jobs.providers;

import com.fasterxml.jackson.databind.JsonNode;
import com.jobradar.jobs.JobDto;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
public class RemotiveProvider implements JobProvider {
    private final RestClient http;

    public RemotiveProvider(RestClient jobHttpClient) { this.http = jobHttpClient; }

    @Override public String name() { return "Remotive"; }

    @Override
    public List<JobDto> fetch() {
        JsonNode root = http.get().uri("https://remotive.com/api/remote-jobs?limit=200")
                .retrieve().body(JsonNode.class);
        List<JobDto> out = new ArrayList<>();
        if (root == null) return out;
        for (JsonNode j : root.path("jobs")) {
            Instant posted = JobUtil.parseDate(j.path("publication_date").asText(null));
            if (posted == null) continue;
            List<String> tags = JobUtil.strings(j.path("tags"));
            String category = j.path("category").asText("");
            if (!category.isBlank()) tags.add(0, category);
            out.add(new JobDto(
                    "remotive-" + j.path("id").asText(),
                    j.path("title").asText(),
                    j.path("company_name").asText(),
                    j.path("candidate_required_location").asText("Remote"),
                    j.path("job_type").asText("").replace('_', ' '),
                    name(),
                    j.path("url").asText(),
                    posted,
                    JobUtil.firstN(tags, 5),
                    j.path("salary").asText("")));
        }
        return out;
    }
}
