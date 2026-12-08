import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService, errorText } from '../core/auth.service';
import { AuthShellComponent } from './auth-shell.component';

@Component({
  standalone: true,
  imports: [FormsModule, RouterLink, AuthShellComponent],
  template: `
    <app-auth-shell heading="Sign in" sub="See what was posted this week.">
      <form (ngSubmit)="submit()" #f="ngForm">
        <label class="field">Email
          <input type="email" name="email" [(ngModel)]="email" required autocomplete="email" />
        </label>
        <label class="field">Password
          <input type="password" name="password" [(ngModel)]="password" required autocomplete="current-password" />
        </label>
        @if (error) { <p class="msg err" role="alert">{{ error }}</p> }
        <button class="btn primary block" [disabled]="busy || f.invalid">{{ busy ? 'Signing in...' : 'Sign in' }}</button>
        <p class="alt"><a routerLink="/forgot-password">Forgot your password?</a></p>
        <p class="alt">No account yet? <a routerLink="/register">Create one</a></p>
      </form>
    </app-auth-shell>
  `,
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  email = '';
  password = '';
  error = '';
  busy = false;

  submit() {
    this.busy = true;
    this.error = '';
    this.auth.login(this.email, this.password).subscribe({
      next: () => this.router.navigateByUrl('/'),
      error: (e) => { this.error = errorText(e, 'Wrong email or password'); this.busy = false; },
    });
  }
}
