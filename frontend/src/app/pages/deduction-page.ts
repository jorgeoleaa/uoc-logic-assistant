import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { query } from '../shared/query';
import { FormulaInput } from '../shared/formula-input';
import { ErrorMessage } from '../shared/error-message';
import { HintPanel } from '../shared/hint-panel';
import { ExampleChips } from '../shared/example-chips';
import { splitArgument } from '../shared/reading';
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

const EXAMPLES = [
  { text: 'P → Q, P ∴ Q', note: 'E→ (modus ponens)' },
  { text: 'P ∧ Q ∴ Q ∧ P', note: 'E∧ e I∧' },
  { text: 'P → Q, Q → R ∴ P → R', note: 'I→ con una subdeducción' },
  { text: 'P → Q, ¬Q ∴ ¬P', note: 'I¬ (reducción al absurdo)' },
  { text: 'P ∨ Q, P → R, Q → R ∴ R', note: 'E∨ (prueba por casos)' },
  { text: '∴ P → P', note: 'un teorema, sin premisas' },
];

const QUICK_RULES = [
  { rule: 'P', use: 'una premisa', refs: '—' },
  { rule: 'H', use: 'una hipótesis: abre una subdeducción (pulsa →)', refs: '—' },
  { rule: 'E→', use: 'de A → B y A, saca B', refs: '2 líneas' },
  { rule: 'I→', use: 'cierra la subdeducción de A que llega a B: A → B', refs: 'H y B' },
  { rule: 'I¬', use: 'cierra la subdeducción de A que llega a B y ¬B: ¬A', refs: 'H, B y ¬B' },
  {
    rule: 'E∨',
    use: 'de A ∨ B, si desde A y desde B llegas a C, saca C',
    refs: 'A ∨ B y los dos finales',
  },
  { rule: 'it', use: 'repite una línea accesible', refs: '1 línea' },
];

@Component({
  selector: 'app-deduction-page',
  imports: [FormulaInput, ErrorMessage, HintPanel, ExampleChips, RouterLink],
  template: `
    <h1>Deducción natural</h1>
    <p class="intro">
      Escribe tu demostración <strong>línea a línea</strong>, como en el módulo: en cada línea, el
      enunciado y la regla con los números de las líneas que usa. Al comprobarla, cada línea se
      marca en verde o en rojo, con el motivo del error. Si te atascas, pide una pista.
      <a routerLink="/como-funciona" fragment="deduccion">Todas las reglas</a>
    </p>

    <app-formula-input id="nd-input" label="Razonamiento" [(value)]="input" />
    <app-example-chips [examples]="examples" (pick)="pickExample($event)" />

    <fieldset class="stacked">
      <legend>Reglas permitidas</legend>
      <label>
        <input
          type="radio"
          name="mode"
          value="basic"
          [checked]="mode() === 'basic'"
          (change)="mode.set('basic')"
        />
        Solo las 9 reglas básicas
        <span class="strategy-help">Lo que piden los ejercicios de deducción del módulo.</span>
      </label>
      <label>
        <input
          type="radio"
          name="mode"
          value="full"
          [checked]="mode() === 'full'"
          (change)="mode.set('full')"
        />
        Todas
        <span class="strategy-help"
          >Además, las reglas derivadas (SH, QS, SD, MT, Res), las equivalencias deductivas (ED) y
          los teoremas (TE).</span
        >
      </label>
    </fieldset>

    <details class="method-box">
      <summary>Cómo se escribe una línea</summary>
      <ul>
        <li>
          En «Regla y líneas», la abreviatura y los números separados por comas:
          <code>E→ 3, 1</code>. Las premisas llevan <code>P</code> y las hipótesis <code>H</code>.
        </li>
        <li>
          Una hipótesis abre una subdeducción: pulsa → para meterla un nivel. Se cierra con I→, I¬ o
          E∨, en una línea un nivel más afuera (pulsa ←).
        </li>
        <li>Solo puedes usar líneas enteras de tu nivel o de niveles exteriores ya abiertos.</li>
      </ul>
      <table class="quick-rules">
        <caption>
          Las reglas más usadas
        </caption>
        <thead>
          <tr>
            <th scope="col">Regla</th>
            <th scope="col">Qué hace</th>
            <th scope="col">Líneas</th>
          </tr>
        </thead>
        <tbody>
          @for (r of quickRules; track r.rule) {
            <tr>
              <td>{{ r.rule }}</td>
              <td>{{ r.use }}</td>
              <td>{{ r.refs }}</td>
            </tr>
          }
        </tbody>
      </table>
    </details>

    <button type="button" (click)="startWithPremises()">Empezar con las premisas</button>

    <div class="table-wrap">
      <table class="proof" aria-describedby="proof-help">
        <caption>
          Tu demostración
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
                Aún no hay líneas. Pulsa «Empezar con las premisas» o «Añadir línea», o pide una
                pista de nivel 3.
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
      <div class="verdict" [class.ok]="v.valid" [class.bad]="!v.valid" aria-live="polite">
        <p>
          {{ v.valid ? '✓ La demostración es correcta.' : '✗ La demostración no es correcta.' }}
        </p>
        @for (e of v.errors; track e.code) {
          <p class="why">{{ e.message }}</p>
        }
      </div>
    }
  `,
})
export class DeductionPage {
  private readonly service = inject(DeductionService);
  protected readonly rules = RULES;
  protected readonly examples = EXAMPLES;
  protected readonly quickRules = QUICK_RULES;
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

  protected pickExample(text: string): void {
    this.input.set(text);
    this.rows.set([]);
    this.state.value.set(null);
  }

  /** One "P" line per premise of the argument. */
  protected startWithPremises(): void {
    const text = this.input().replace(':.', '∴');
    if (!text.includes('∴')) return;
    const { premises } = splitArgument(text);
    this.rows.set(premises.map((formula) => ({ level: 0, formula, rule: 'P' })));
    this.state.value.set(null);
  }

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
