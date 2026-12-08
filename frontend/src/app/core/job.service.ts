import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';

export interface Job {
  id: string;
  title: string;
  company: string;
  location: string;
  jobType: string;
  source: string;
  url: string;
  postedAt: string;
  tags: string[];
  salary: string;
}

export interface JobPage {
  items: Job[];
  total: number;
  page: number;
  size: number;
  totalPages: number;
  sources: string[];
  refreshedAt: string;
}

export interface JobQuery { q: string; location: string; source: string; days: number; page: number; }

@Injectable({ providedIn: 'root' })
export class JobService {
  private http = inject(HttpClient);

  search(f: JobQuery) {
    let params = new HttpParams().set('days', f.days).set('page', f.page).set('size', 12);
    if (f.q.trim()) params = params.set('q', f.q.trim());
    if (f.location.trim()) params = params.set('location', f.location.trim());
    if (f.source) params = params.set('source', f.source);
    return this.http.get<JobPage>('/api/jobs', { params });
  }
}
