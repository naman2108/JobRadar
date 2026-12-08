import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';

export interface AuthResponse { token: string; name: string; email: string; }
export interface MessageResponse { message: string; }

const KEY = 'jobradar.session';

/** Turns an HTTP error into a sentence the user can act on. */
export function errorText(e: any, fallback = 'Something went wrong. Try again.'): string {
  if (e?.status === 0) return 'Cannot reach the server. Check that the backend is running.';
  return e?.error?.message ?? fallback;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);
  private session = signal<AuthResponse | null>(this.load());

  readonly user = this.session.asReadonly();

  get token(): string | null { return this.session()?.token ?? null; }
  get loggedIn(): boolean { return this.session() !== null; }

  login(email: string, password: string) {
    return this.http.post<AuthResponse>('/api/auth/login', { email, password }).pipe(tap((r) => this.save(r)));
  }

  register(name: string, email: string, password: string) {
    return this.http.post<AuthResponse>('/api/auth/register', { name, email, password }).pipe(tap((r) => this.save(r)));
  }

  forgotPassword(email: string) {
    return this.http.post<MessageResponse>('/api/auth/forgot-password', { email });
  }

  resetPassword(token: string, password: string) {
    return this.http.post<MessageResponse>('/api/auth/reset-password', { token, password });
  }

  logout() {
    localStorage.removeItem(KEY);
    this.session.set(null);
    this.router.navigateByUrl('/login');
  }

  private save(r: AuthResponse) {
    localStorage.setItem(KEY, JSON.stringify(r));
    this.session.set(r);
  }

  private load(): AuthResponse | null {
    try {
      return JSON.parse(localStorage.getItem(KEY) ?? 'null');
    } catch {
      return null;
    }
  }
}
