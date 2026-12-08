import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Job, JobPage, JobService } from '../core/job.service';
import { errorText } from '../core/auth.service';

@Component({
  selector: 'app-jobs',
  standalone: true,
  imports: [FormsModule],
  template: `
    <main class="jobs">
      <aside class="filters" aria-label="Filters">
        <form (ngSubmit)="load(true)">
          <label class="field">Role or keyword
            <input type="search" name="q" [(ngModel)]="q" placeholder="Java, backend, data" />
          </label>
          <label class="field">Location
            <input type="text" name="location" [(ngModel)]="location" placeholder="India, Bengaluru, Remote" />
          </label>
          <label class="field">Posted within
            <select name="days" [(ngModel)]="days" (ngModelChange)="load(true)">
              <option [ngValue]="1">Last 24 hours</option>
              <option [ngValue]="3">Last 3 days</option>
              <option [ngValue]="5">Last 5 days</option>
              <option [ngValue]="7">Last 7 days</option>
            </select>
          </label>
          <button class="btn primary block">Search jobs</button>
        </form>

        @if (data) {
          <fieldset class="sources">
            <legend>Job board</legend>
            <label><input type="radio" name="source" value="" [(ngModel)]="source" (ngModelChange)="load(true)" /> All boards</label>
            @for (s of data.sources; track s) {
              <label><input type="radio" name="source" [value]="s" [(ngModel)]="source" (ngModelChange)="load(true)" /> {{ s }}</label>
            }
          </fieldset>
        }
      </aside>

      <section class="results" aria-live="polite">
        <h1>
          @if (data) { {{ data.total }} {{ data.total === 1 ? 'job' : 'jobs' }} posted in the last {{ days === 1 ? '24 hours' : days + ' days' }} }
          @else { Finding this week's jobs }
        </h1>

        @if (error) {
          <div class="state">
            <p>Could not load jobs. {{ error }}</p>
            <button class="btn" type="button" (click)="load()">Try again</button>
          </div>
        } @else if (loading && !data) {
          @for (n of [1,2,3,4,5]; track n) { <div class="job skeleton"></div> }
        } @else if (data && data.items.length === 0) {
          <div class="state">
            <p>No jobs match these filters. Try a wider date range or clear the location.</p>
          </div>
        } @else if (data) {
          <ul class="list" [class.dim]="loading">
            @for (j of data.items; track j.id) {
              <li class="job">
                <div class="meter" [class.hot]="age(j) <= 1" role="img" [attr.aria-label]="'Posted ' + ago(j)">
                  @for (t of ticks; track t) { <i [class.on]="t <= filled(j)"></i> }
                  <span class="ago">{{ ago(j) }}</span>
                </div>
                <div class="main">
                  <h2>{{ j.title }}</h2>
                  <p class="company">{{ j.company }}</p>
                  <p class="facts">
                    <span>{{ j.location || 'Location not listed' }}</span>
                    @if (j.jobType) { <span>{{ j.jobType }}</span> }
                    @if (j.salary) { <span>{{ j.salary }}</span> }
                    <span class="src">{{ j.source }}</span>
                  </p>
                  @if (j.tags.length) {
                    <p class="tags">@for (t of j.tags; track t) { <span>{{ t }}</span> }</p>
                  }
                </div>
                <a class="btn apply" [href]="j.url" target="_blank" rel="noopener noreferrer">Apply now</a>
              </li>
            }
          </ul>

          @if (data.totalPages > 1) {
            <nav class="pager" aria-label="Pagination">
              <button class="btn" type="button" [disabled]="page === 0" (click)="go(page - 1)">Previous</button>
              <span>Page {{ page + 1 }} of {{ data.totalPages }}</span>
              <button class="btn" type="button" [disabled]="page + 1 >= data.totalPages" (click)="go(page + 1)">Next</button>
            </nav>
          }
        }
      </section>
    </main>
  `,
})
export class JobsComponent implements OnInit {
  private api = inject(JobService);

  q = '';
  location = 'India';
  source = '';
  days = 7;
  page = 0;
  data: JobPage | null = null;
  loading = true;
  error = '';
  ticks = [1, 2, 3, 4, 5, 6, 7];

  ngOnInit() { this.load(); }

  load(resetPage = false) {
    if (resetPage) this.page = 0;
    this.loading = true;
    this.error = '';
    this.api.search({ q: this.q, location: this.location, source: this.source, days: this.days, page: this.page }).subscribe({
      next: (d) => { this.data = d; this.loading = false; },
      error: (e) => { this.error = errorText(e); this.loading = false; },
    });
  }

  go(p: number) {
    this.page = p;
    this.load();
    window.scrollTo({ top: 0 });
  }

  /** Whole days since the job was posted. */
  age(j: Job): number { return Math.max(0, Math.floor((Date.now() - new Date(j.postedAt).getTime()) / 86_400_000)); }

  /** 7 ticks lit = posted today, 1 tick = posted six days ago. */
  filled(j: Job): number { return Math.max(1, 7 - this.age(j)); }

  ago(j: Job): string {
    const hours = Math.floor((Date.now() - new Date(j.postedAt).getTime()) / 3_600_000);
    if (hours < 1) return 'Just now';
    if (hours < 24) return `${hours}h ago`;
    const d = Math.floor(hours / 24);
    return d === 1 ? '1 day ago' : `${d} days ago`;
  }
}
