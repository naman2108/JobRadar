package com.jobradar.jobs.providers;

import com.jobradar.jobs.JobDto;
import java.util.List;

/**
 * A job source. To add a new website, implement this interface and annotate the class with
 * @Component. JobService discovers every provider automatically.
 */
public interface JobProvider {
    String name();
    List<JobDto> fetch();
}
