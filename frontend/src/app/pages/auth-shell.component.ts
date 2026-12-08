import { Component, Input } from '@angular/core';

/** Shared two-panel layout used by every auth page. The form is projected into the right panel. */
@Component({
  selector: 'app-auth-shell',
  standalone: true,
  template: `
    <main class="auth">
      <section class="auth-side" aria-hidden="true">
        <div class="week">
          @for (d of days; track d) { <span [style.height.%]="d * 13 + 9"></span> }
        </div>
        <p class="side-line">Seven days. Every board. One list.</p>
      </section>
      <section class="auth-main">
        <div class="auth-box">
          <h1>{{ heading }}</h1>
          <p class="sub">{{ sub }}</p>
          <ng-content />
        </div>
      </section>
    </main>
  `,
})
export class AuthShellComponent {
  @Input({ required: true }) heading = '';
  @Input() sub = '';
  days = [1, 2, 3, 4, 5, 6, 7];
}
