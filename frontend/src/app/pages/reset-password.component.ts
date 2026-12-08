import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService, errorText } from '../core/auth.service';
import { AuthShellComponent } from './auth-shell.component';

@Component({
  standalone: true,
  imports: [FormsModule, RouterLink, AuthShellComponent],
  template: `
    <app-auth-shell heading="Choose a new password" sub="Pick something you have not used before.">
      @if (done) {
        <p class="msg ok" role="status">{{ done }}</p>
        <a class="btn primary block" routerLink="/login">Sign in</a>
      } @else if (!token) {
        <p class="msg err" role="alert">This link is missing its token. Open the link from your email again, or request a new one.</p>
        <p class="alt"><a routerLink="/forgot-password">Request a new link</a></p>
      } @else {
        <form (ngSubmit)="submit()" #f="ngForm">
          <label class="field">New password
            <input type="password" name="password" [(ngModel)]="password" required minlength="8" maxlength="72" autocomplete="new-password" />
          </label>
          <label class="field">Repeat new password
            <input type="password" name="confirm" [(ngModel)]="confirm" required autocomplete="new-password" />
          </label>
          @if (error) { <p class="msg err" role="alert">{{ error }}</p> }
          <button class="btn primary block" [disabled]="busy || f.invalid">{{ busy ? 'Saving...' : 'Save new password' }}</button>
        </form>
      }
    </app-auth-shell>
  `,
})
export class ResetPasswordComponent {
  private auth = inject(AuthService);
  token = inject(ActivatedRoute).snapshot.queryParamMap.get('token') ?? '';
  password = '';
  confirm = '';
  error = '';
  done = '';
  busy = false;

  submit() {
    if (this.password !== this.confirm) {
      this.error = 'The two passwords do not match.';
      return;
    }
    this.busy = true;
    this.error = '';
    this.auth.resetPassword(this.token, this.password).subscribe({
      next: (r) => { this.done = r.message; this.busy = false; },
      error: (e) => { this.error = errorText(e); this.busy = false; },
    });
  }
}
