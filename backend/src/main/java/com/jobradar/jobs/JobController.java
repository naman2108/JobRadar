package com.jobradar.jobs;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/jobs")
public class JobController {
    private final JobService jobs;

    public JobController(JobService jobs) { this.jobs = jobs; }

    @GetMapping
    public JobPage list(@RequestParam(required = false) String q,
                        @RequestParam(required = false) String source,
                        @RequestParam(required = false) String location,
                        @RequestParam(defaultValue = "7") int days,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "12") int size) {
        int d = Math.max(1, Math.min(days, 7));          // "posted within a week"
        int s = Math.max(1, Math.min(size, 50));
        return jobs.search(q, source, location, d, Math.max(0, page), s);
    }

    @PostMapping("/refresh")
    public void refresh() { jobs.refresh(); }
}
