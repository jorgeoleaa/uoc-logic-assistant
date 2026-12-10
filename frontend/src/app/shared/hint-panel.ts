import { Component, inject, input, output, signal } from '@angular/core';
import { HintService } from '../api/services';
import { ApiError, HintRequest, HintResponse } from '../api/api.models';

/** Three hint buttons: approach, rule or law, and the concrete lines. */
@Component({
  selector: 'app-hint-panel',
  template: `
    <section class="hints" aria-label="Pistas">
      <span>Pista:</span>
      @for (level of levels; track level) {
        <button type="button" (click)="ask(level)" [disabled]="!request()">
          {{ labels[level - 1] }}
        </button>
      }
      <div aria-live="polite">
        @if (hint(); as h) {
          <p class="hint">{{ h.text }}</p>
          @if (h.line) {
            <button type="button" class="link" (click)="useLine.emit(h.line)">
              Añadir esta línea
            </button>
          }
        }
        @if (error(); as e) {
          <p class="error">{{ e.detail }}</p>
        }
      </div>
    </section>
  `,
})
export class HintPanel {
  private readonly hints = inject(HintService);

  /** What to ask for, without the level; null disables the buttons. */
  readonly request = input<Omit<HintRequest, 'level'> | null>(null);
  readonly useLine = output<string>();

  protected readonly levels = [1, 2, 3] as const;
  protected readonly labels = ['1 · enfoque', '2 · regla', '3 · líneas'];
  protected readonly hint = signal<HintResponse | null>(null);
  protected readonly error = signal<ApiError | null>(null);

  protected ask(level: 1 | 2 | 3): void {
    const r = this.request();
    if (!r) return;
    this.hints.hint({ ...r, level }).subscribe({
      next: (h) => {
        this.hint.set(h);
        this.error.set(null);
      },
      error: (e: ApiError) => this.error.set(e),
    });
  }
}
