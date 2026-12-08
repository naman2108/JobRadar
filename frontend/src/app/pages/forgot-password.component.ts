import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService, errorText } from '../core/auth.service';
import { AuthShellComponent } from './auth-shell.component';

@Component({
  standalone: true,
  imports: [FormsModule, RouterLink, AuthShellComponent],
  template: `
    <app-auth-shell heading="Reset your password" sub="Enter your email and we will send a reset link.">
      @if (done) {
        <p class="msg ok" role="status">{{ done }}</p>
        <p class="alt"><a routerLink="/login">Back to sign in</a></p>
      } @else {
        <form (ngSubmit)="submit()" #f="ngForm">
          <label class="field">Email
            <input type="email" name="email" [(ngModel)]="email" required autocomplete="email" />
          </label>
          @if (error) { <p class="msg err" role="alert">{{ error }}</p> }
          <button class="btn primary block" [disabled]="busy || f.invalid">{{ busy ? 'Sending...' : 'Send reset link' }}</button>
          <p class="alt"><a routerLink="/login">Back to sign in</a></p>
        </form>
      }
    </app-auth-shell>
  `,
})
export class ForgotPasswordComponent {
  private auth = inject(AuthService);
  email = '';
  error = '';
  done = '';
  busy = false;

  submit() {
    this.busy = true;
    this.error = '';
    this.auth.forgotPassword(this.email).subscribe({
      next: (r) => { this.done = r.message; this.busy = false; },
      error: (e) => { this.error = errorText(e); this.busy = false; },
    });
  }
}
