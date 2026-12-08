package com.jobradar.jobs.providers;

import com.fasterxml.jackson.databind.JsonNode;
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
 * Jobs in India from Adzuna's official API (a job-search aggregator). Needs a free key from
 * https://developer.adzuna.com. Without a key this source stays silent.
 */
@Component
public class AdzunaProvider implements JobProvider {
    private static final Logger log = LoggerFactory.getLogger(AdzunaProvider.class);

    private final RestClient http;
    private final String appId;
    private final String appKey;
    private final List<String> queries;
    private final int pages;

    public AdzunaProvider(RestClient jobHttpClient,
                          @Value("${app.jobs.adzuna.app-id:}") String appId,
                          @Value("${app.jobs.adzuna.app-key:}") String appKey,
                          @Value("${app.jobs.adzuna.queries:software engineer}") String queries,
                          @Value("${app.jobs.adzuna.pages:2}") int pages) {
        this.http = jobHttpClient;
        this.appId = appId;
        this.appKey = appKey;
        this.queries = Arrays.stream(queries.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        this.pages = Math.max(1, Math.min(pages, 5));
    }

    @Override public String name() { return "Adzuna India"; }

    @Override
    public List<JobDto> fetch() {
        List<JobDto> out = new ArrayList<>();
        if (appId.isBlank() || appKey.isBlank()) {
            log.info("Adzuna India is off: set ADZUNA_APP_ID and ADZUNA_APP_KEY to get Indian jobs");
            return out;
        }
        for (String what : queries) {
            for (int page = 1; page <= pages; page++) {
                try {
                    JsonNode root = http.get().uri(
                            "https://api.adzuna.com/v1/api/jobs/in/search/{page}"
                          + "?app_id={id}&app_key={key}&results_per_page=50&what={what}&max_days_old=7&sort_by=date",
                            page, appId, appKey, what).retrieve().body(JsonNode.class);
                    if (root == null) break;
                    JsonNode results = root.path("results");
                    for (JsonNode j : results) {
                        Instant posted = JobUtil.parseDate(j.path("created").asText(null));
                        if (posted == null) continue;
                        out.add(new JobDto(
                                "adzuna-" + j.path("id").asText(),
                                strip(j.path("title").asText()),
                                strip(j.path("company").path("display_name").asText("Company not listed")),
                                j.path("location").path("display_name").asText("India"),
                                j.path("contract_time").asText("").replace('_', ' '),
                                name(),
                                j.path("redirect_url").asText(),
                                posted,
                                JobUtil.firstN(categoryTag(j), 5),
                                salary(j)));
                    }
                    if (results.size() < 50) break;     // no more pages for this query
                } catch (Exception e) {
                    log.warn("Adzuna query '{}' page {} failed: {}", what, page, e.getMessage());
                    break;
                }
            }
        }
        return out;
    }

    private static List<String> categoryTag(JsonNode j) {
        List<String> tags = new ArrayList<>();
        String label = j.path("category").path("label").asText("");
        if (!label.isBlank()) tags.add(label);
        return tags;
    }

    /** Adzuna gives yearly INR. Predicted salaries are guesses, so only real ones are shown. */
    private static String salary(JsonNode j) {
        if ("1".equals(j.path("salary_is_predicted").asText("0"))) return "";
        double min = j.path("salary_min").asDouble(0);
        double max = j.path("salary_max").asDouble(0);
        if (min <= 0) return "";
        String lo = String.format("%.1f", min / 100_000);
        return max > min ? "Rs " + lo + " - " + String.format("%.1f", max / 100_000) + " LPA" : "Rs " + lo + " LPA";
    }

    private static String strip(String s) { return s.replaceAll("<[^>]*>", "").trim(); }
}
