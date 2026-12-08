import { Component, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink],
  template: `
    <header class="bar">
      <a routerLink="/" class="brand" aria-label="JobRadar home">
        <span class="mark" aria-hidden="true"><i></i><i></i><i></i><i></i><i></i><i></i><i></i></span>
        JobRadar
      </a>
      @if (auth.user(); as u) {
        <div class="who">
          <span>{{ u.name }}</span>
          <button type="button" class="link" (click)="auth.logout()">Log out</button>
        </div>
      }
    </header>
    <router-outlet />
  `,
})
export class AppComponent {
  auth = inject(AuthService);
}
