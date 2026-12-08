package com.jobradar.jobs;

import java.time.Instant;
import java.util.List;

public record JobPage(
        List<JobDto> items,
        long total,
        int page,
        int size,
        int totalPages,
        List<String> sources,
        Instant refreshedAt) {}
