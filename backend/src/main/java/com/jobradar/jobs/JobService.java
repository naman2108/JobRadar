package com.jobradar.jobs;

import com.jobradar.jobs.providers.JobProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Service
public class JobService {
    private static final Logger log = LoggerFactory.getLogger(JobService.class);
    private final List<JobProvider> providers;
    private final Duration cacheTtl;
    private List<JobDto> cache = List.of();
    private Instant cachedAt = Instant.EPOCH;

    public JobService(List<JobProvider> providers, @Value("${app.jobs.cache-minutes:60}") long cacheMinutes) {
        this.providers = providers;
        this.cacheTtl = Duration.ofMinutes(Math.max(1, cacheMinutes));
    }

    public JobPage search(String q, String source, String location, int days, int page, int size) {
        List<JobDto> all = loadAll(false);
        Instant cutoff = Instant.now().minus(days, ChronoUnit.DAYS);

        Predicate<JobDto> filter = j -> j.postedAt().isAfter(cutoff);
        if (hasText(q)) {
            String needle = q.toLowerCase().trim();
            filter = filter.and(j -> contains(j.title(), needle) || contains(j.company(), needle)
                    || j.tags().stream().anyMatch(t -> contains(t, needle)));
        }
        if (hasText(source)) filter = filter.and(j -> j.source().equalsIgnoreCase(source.trim()));
        if (hasText(location)) {
            String loc = location.toLowerCase().trim();
            boolean wantsIndia = loc.equals("india");   // "India" also matches Bengaluru, Pune, etc.
            filter = filter.and(j -> contains(j.location(), loc) || (wantsIndia && IndiaLocations.matches(j.location())));
        }

        List<JobDto> matches = all.stream().filter(filter)
                .sorted(Comparator.comparing(JobDto::postedAt).reversed())
                .toList();

        int from = Math.min(page * size, matches.size());
        int to = Math.min(from + size, matches.size());
        int totalPages = (int) Math.ceil(matches.size() / (double) size);
        return new JobPage(matches.subList(from, to), matches.size(), page, size, totalPages,
                providers.stream().map(JobProvider::name).toList(), cachedAt);
    }

    public void refresh() { loadAll(true); }

    /** Fetches every provider in parallel; one failing site never breaks the others. */
    private synchronized List<JobDto> loadAll(boolean force) {
        if (!force && Instant.now().isBefore(cachedAt.plus(cacheTtl)) && !cache.isEmpty()) return cache;

        List<CompletableFuture<List<JobDto>>> futures = providers.stream()
                .map(p -> CompletableFuture.supplyAsync(p::fetch).exceptionally(ex -> {
                    log.warn("Source {} failed: {}", p.name(), ex.getMessage());
                    return List.<JobDto>of();
                })).toList();

        Map<String, JobDto> byUrl = new LinkedHashMap<>();
        futures.forEach(f -> f.join().forEach(j -> {
            if (hasText(j.url()) && hasText(j.title())) byUrl.putIfAbsent(j.url(), j);
        }));

        if (!byUrl.isEmpty()) {          // keep the old cache if everything failed
            cache = List.copyOf(byUrl.values());
            cachedAt = Instant.now();
        }
        log.info("Loaded {} jobs from {} sources", cache.size(), providers.size());
        return cache;
    }

    private static boolean hasText(String s) { return s != null && !s.isBlank(); }
    private static boolean contains(String s, String needle) { return s != null && s.toLowerCase().contains(needle); }
}
