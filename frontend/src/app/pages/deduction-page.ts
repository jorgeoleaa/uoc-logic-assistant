import { query } from '../shared/query';
import { Component, computed, inject, signal } from '@angular/core';
import { FormulaInput } from '../shared/formula-input';
import { ErrorMessage } from '../shared/error-message';
import { HintPanel } from '../shared/hint-panel';
import { DeductionService } from '../api/services';
import { CheckResponse, Mode } from '../api/api.models';
import { RequestState } from '../api/request-state';

/** One editable line of a proof. */
interface Row {
  level: number;
  formula: string;
  rule: string;
}

const RULES = [
  'P',
  'H',
  'I∧',
  'E∧',
  'I∨',
  'E∨',
  'I→',
  'E→',
  'I¬',
  'E¬',
  'it',
  'SH',
  'QS',
  'SD',
  'MT',
  'Res',
  'ED',
  'TE',
];

@Component({
  selector: 'app-deduction-page',
  imports: [FormulaInput, ErrorMessage, HintPanel],
  template: `
    <h1>Deducción natural</h1>
    <app-formula-input id="nd-input" label="Razonamiento" [(value)]="input" />
    <fieldset class="inline">
      <legend>Modo</legend>
      <label
        ><input
          type="radio"
          name="mode"
          value="basic"
          [checked]="mode() === 'basic'"
          (change)="mode.set('basic')"
        />
        Solo las 9 reglas básicas</label
      >
      <label
        ><input
          type="radio"
          name="mode"
          value="full"
          [checked]="mode() === 'full'"
          (change)="mode.set('full')"
        />
        Completo (derivadas, ED y TE)</label
      >
    </fieldset>

    <div class="table-wrap">
      <table class="proof" aria-describedby="proof-help">
        <caption>
          Demostración
        </caption>
        <thead>
          <tr>
            <th scope="col">Nº</th>
            <th scope="col">Nivel</th>
            <th scope="col">Enunciado</th>
            <th scope="col">Regla y líneas</th>
            <th scope="col">Veredicto</th>
            <th scope="col"><span class="visually-hidden">Acciones</span></th>
          </tr>
        </thead>
        <tbody>
          @for (row of rows(); track $index; let i = $index) {
            <tr [class.bad]="verdict(i) === false" [class.ok]="verdict(i) === true">
              <td>{{ i + 1 }}</td>
              <td class="level">
                <button
                  type="button"
                  (click)="indent(i, -1)"
                  [disabled]="row.level === 0"
                  [attr.aria-label]="'Quitar sangría de la línea ' + (i + 1)"
                >
                  ←
                </button>
                <span class="bars" [attr.aria-label]="'nivel ' + row.level">{{
                  '|'.repeat(row.level)
                }}</span>
                <button
                  type="button"
                  (click)="indent(i, 1)"
                  [attr.aria-label]="'Añadir sangría a la línea ' + (i + 1)"
                >
                  →
                </button>
              </td>
              <td>
                <input
                  type="text"
                  [value]="row.formula"
                  (input)="update(i, 'formula', $any($event.target).value)"
                  [attr.aria-label]="'Enunciado de la línea ' + (i + 1)"
                  spellcheck="false"
                />
              </td>
              <td>
                <input
                  type="text"
                  list="rules"
                  [value]="row.rule"
                  (input)="update(i, 'rule', $any($event.target).value)"
                  [attr.aria-label]="'Regla de la línea ' + (i + 1)"
                  spellcheck="false"
                />
              </td>
              <td class="line-verdict">{{ message(i) }}</td>
              <td>
                <button
                  type="button"
                  (click)="remove(i)"
                  [attr.aria-label]="'Borrar la línea ' + (i + 1)"
                >
                  ✕
                </button>
              </td>
            </tr>
          } @empty {
            <tr>
              <td colspan="6" class="empty">
                Aún no hay líneas. Pulsa «Añadir línea» o pide una pista de nivel 3.
              </td>
            </tr>
          }
        </tbody>
      </table>
    </div>
    <datalist id="rules">
      @for (r of rules; track r) {
        <option [value]="r"></option>
      }
    </datalist>
    <p id="proof-help" class="help">
      Regla y líneas como en el módulo: <code>E→ 3, 1</code>. Las flechas cambian el nivel de
      subdeducción.
    </p>
    <button type="button" (click)="addRow()">Añadir línea</button>
    <button type="button" (click)="check()" [disabled]="state.loading()">Comprobar</button>
    <app-hint-panel [request]="hintRequest()" (useLine)="addFromHint($event)" />
    <app-error-message [error]="state.error()" />
    @if (state.value(); as v) {
      <div aria-live="polite" class="verdict">
        <p [class.ok]="v.valid" [class.bad]="!v.valid">
          {{ v.valid ? 'La demostración es correcta.' : 'La demostración no es correcta.' }}
        </p>
        @for (e of v.errors; track e.code) {
          <p class="bad">{{ e.message }}</p>
        }
      </div>
    }
  `,
})
export class DeductionPage {
  private readonly service = inject(DeductionService);
  protected readonly rules = RULES;
  protected readonly input = signal(query('input', 'P → Q, ¬Q ∴ ¬P'));
  protected readonly mode = signal<Mode>(query('mode', 'basic') === 'full' ? 'full' : 'basic');
  protected readonly rows = signal<Row[]>([]);
  protected readonly state = new RequestState<CheckResponse>();

  /** The proof in the text format of the API. */
  protected readonly proof = computed(() =>
    this.rows()
      .filter((r) => r.formula.trim() || r.rule.trim())
      .map((r, i) => `${i + 1}  ${'| '.repeat(r.level)}${r.formula.trim()}  ${r.rule.trim()}`)
      .join('\n'),
  );

  protected readonly hintRequest = computed(() =>
    this.input().trim()
      ? {
          type: 'natural-deduction' as const,
          input: this.input(),
          state: this.proof(),
          mode: this.mode(),
        }
      : null,
  );

  protected addRow(): void {
    const last = this.rows().at(-1);
    this.rows.update((r) => [...r, { level: last?.level ?? 0, formula: '', rule: '' }]);
  }

  protected update(i: number, field: 'formula' | 'rule', value: string): void {
    this.rows.update((rows) => rows.map((r, j) => (j === i ? { ...r, [field]: value } : r)));
  }

  protected indent(i: number, delta: number): void {
    this.rows.update((rows) =>
      rows.map((r, j) => (j === i ? { ...r, level: Math.max(0, r.level + delta) } : r)),
    );
  }

  protected remove(i: number): void {
    this.rows.update((rows) => rows.filter((_, j) => j !== i));
  }

  /** Adds a hint line, written as "7  | | P ∧ Q  I∧ 1, 2". */
  protected addFromHint(line: string): void {
    const m = /^\s*\d+\s+((?:\|\s*)*)(.*?)\s{2,}(\S+(?:\s+\d+(?:,\s*\d+)*)?)\s*$/.exec(line);
    if (!m) return;
    const level = (m[1].match(/\|/g) ?? []).length;
    this.rows.update((r) => [...r, { level, formula: m[2], rule: m[3] }]);
  }

  protected check(): void {
    this.state.run(this.service.check(this.input(), this.proof(), this.mode()));
  }

  protected verdict(i: number): boolean | null {
    return this.state.value()?.lines[i]?.correct ?? null;
  }

  protected message(i: number): string {
    const line = this.state.value()?.lines[i];
    if (!line) return '';
    return line.correct ? 'correcta' : line.errors.map((e) => e.message).join('; ');
  }
}
