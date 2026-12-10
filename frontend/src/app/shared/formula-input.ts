import {
  Component,
  computed,
  effect,
  ElementRef,
  inject,
  input,
  model,
  signal,
  viewChild,
} from '@angular/core';
import { FormulaService } from '../api/services';
import { ApiError, ParseResponse } from '../api/api.models';

const SYMBOLS = [
  { symbol: '¬', name: 'negación', ascii: '~' },
  { symbol: '∧', name: 'conjunción', ascii: '&' },
  { symbol: '∨', name: 'disyunción', ascii: '|' },
  { symbol: '→', name: 'implicación', ascii: '->' },
  { symbol: '∴', name: 'por tanto', ascii: ':.' },
];

/**
 * A formula or argument editor: symbol buttons, ASCII input, live validation with the error
 * marked at its column, and the fully parenthesized form on demand.
 */
@Component({
  selector: 'app-formula-input',
  template: `
    <div class="formula-input">
      <label [for]="id()">{{ label() }}</label>
      <div class="toolbar" role="toolbar" [attr.aria-label]="'Símbolos para ' + label()">
        @for (s of symbols(); track s.symbol) {
          <button
            type="button"
            class="symbol"
            (click)="insert(s.symbol)"
            [attr.aria-label]="'Insertar ' + s.name"
            [title]="s.name + ' (también ' + s.ascii + ')'"
          >
            {{ s.symbol }}
          </button>
        }
      </div>
      <input
        #field
        [id]="id()"
        type="text"
        autocomplete="off"
        spellcheck="false"
        [value]="value()"
        (input)="onInput(field.value)"
        [attr.aria-invalid]="error() ? true : null"
        [attr.aria-describedby]="id() + '-status'"
      />
      <div [id]="id() + '-status'" class="status" aria-live="polite">
        @if (error(); as e) {
          <p class="error">
            <span class="code" aria-hidden="true">{{ marked() }}</span>
            {{ e.detail }}
          </p>
        } @else if (parsed(); as p) {
          <p class="ok">
            {{ p.kind === 'argument' ? 'Razonamiento' : 'Enunciado' }}: {{ p.canonical }}
            <button
              type="button"
              class="link"
              (click)="showParenthesized.set(!showParenthesized())"
              [attr.aria-expanded]="showParenthesized()"
            >
              {{ showParenthesized() ? 'ocultar parentizado' : 'ver parentizado' }}
            </button>
          </p>
          @if (showParenthesized()) {
            <p class="parenthesized">{{ p.parenthesized }}</p>
          }
        }
      </div>
    </div>
  `,
})
export class FormulaInput {
  private readonly formulas = inject(FormulaService);
  private readonly field = viewChild.required<ElementRef<HTMLInputElement>>('field');

  readonly id = input.required<string>();
  readonly label = input('Enunciado');
  readonly allowArgument = input(true);
  readonly value = model('');

  protected readonly parsed = signal<ParseResponse | null>(null);
  protected readonly error = signal<ApiError | null>(null);
  protected readonly showParenthesized = signal(false);
  protected readonly symbols = computed(() =>
    this.allowArgument() ? SYMBOLS : SYMBOLS.filter((s) => s.symbol !== '∴'),
  );

  /** The input with a caret under the column of the error. */
  protected readonly marked = computed(() => {
    const column = this.error()?.column;
    return column ? this.value() + '\n' + ' '.repeat(column - 1) + '^' : '';
  });

  private timer: ReturnType<typeof setTimeout> | undefined;

  constructor() {
    effect(() => {
      const text = this.value();
      clearTimeout(this.timer);
      if (!text.trim()) {
        this.parsed.set(null);
        this.error.set(null);
        return;
      }
      this.timer = setTimeout(() => this.validate(text), 300);
    });
  }

  protected onInput(text: string): void {
    this.value.set(text);
  }

  protected insert(symbol: string): void {
    const el = this.field().nativeElement;
    const start = el.selectionStart ?? el.value.length;
    const end = el.selectionEnd ?? start;
    const padded = symbol === '¬' ? symbol : ' ' + symbol + ' ';
    const text = el.value.slice(0, start) + padded + el.value.slice(end);
    this.value.set(text);
    queueMicrotask(() => {
      el.focus();
      el.setSelectionRange(start + padded.length, start + padded.length);
    });
  }

  private validate(text: string): void {
    this.formulas.parse(text).subscribe({
      next: (p) => {
        this.parsed.set(p);
        this.error.set(null);
      },
      error: (e: ApiError) => {
        this.parsed.set(null);
        this.error.set(e);
      },
    });
  }
}
