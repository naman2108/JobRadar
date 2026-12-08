package com.jobradar.jobs;

import java.time.Instant;
import java.util.List;

public record JobDto(
        String id,
        String title,
        String company,
        String location,
        String jobType,
        String source,
        String url,
        Instant postedAt,
        List<String> tags,
        String salary) {}
