import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService, errorText } from '../core/auth.service';
import { AuthShellComponent } from './auth-shell.component';

@Component({
  standalone: true,
  imports: [FormsModule, RouterLink, AuthShellComponent],
  template: `
    <app-auth-shell heading="Create your account" sub="Free. Takes ten seconds.">
      <form (ngSubmit)="submit()" #f="ngForm">
        <label class="field">Name
          <input type="text" name="name" [(ngModel)]="name" required maxlength="80" autocomplete="name" />
        </label>
        <label class="field">Email
          <input type="email" name="email" [(ngModel)]="email" required autocomplete="email" />
        </label>
        <label class="field">Password
          <input type="password" name="password" [(ngModel)]="password" required minlength="8" maxlength="72" autocomplete="new-password" />
          <small>At least 8 characters.</small>
        </label>
        @if (error) { <p class="msg err" role="alert">{{ error }}</p> }
        <button class="btn primary block" [disabled]="busy || f.invalid">{{ busy ? 'Creating account...' : 'Create account' }}</button>
        <p class="alt">Already registered? <a routerLink="/login">Sign in</a></p>
      </form>
    </app-auth-shell>
  `,
})
export class RegisterComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  name = '';
  email = '';
  password = '';
  error = '';
  busy = false;

  submit() {
    this.busy = true;
    this.error = '';
    this.auth.register(this.name, this.email, this.password).subscribe({
      next: () => this.router.navigateByUrl('/'),
      error: (e) => { this.error = errorText(e); this.busy = false; },
    });
  }
}
