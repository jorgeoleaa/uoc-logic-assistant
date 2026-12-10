import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { query } from '../shared/query';
import { FormulaInput } from '../shared/formula-input';
import { StepsList } from '../shared/steps-list';
import { ErrorMessage } from '../shared/error-message';
import { HintPanel } from '../shared/hint-panel';
import { ExampleChips } from '../shared/example-chips';
import { ResolutionTree } from './resolution-tree';
import { ResolutionService } from '../api/services';
import { CheckResponse, ResolutionResponse, Strategy } from '../api/api.models';
import { RequestState } from '../api/request-state';

const EXAMPLES = [
  { text: 'K → L, L → M ∴ K → M', note: 'válido' },
  { text: 'K ∨ L, ¬K ∴ L', note: 'silogismo disyuntivo' },
  { text: 'K → L ∴ L → K', note: 'no válido' },
  { text: '¬K → L, (¬K ∧ ¬L) ∨ M, L → ¬M ∴ K ∧ M', note: 'para la lineal' },
  { text: 'K, ¬K ∴ L', note: 'premisas inconsistentes' },
];

const STRATEGIES: { value: Strategy; label: string; help: string }[] = [
  {
    value: 'general',
    label: 'General',
    help: 'Resuelve cualquier par de cláusulas hasta llegar a □ o hasta que no salga nada nuevo.',
  },
  {
    value: 'linear',
    label: 'Lineal',
    help:
      'Cada resolvente (troncal) se resuelve con una cláusula de S o una troncal anterior (lateral), ' +
      'eliminando siempre el literal de más a la derecha. Si se atasca, replantea la última decisión.',
  },
  {
    value: 'support-set',
    label: 'Lineal con conjunto de apoyo',
    help: 'Como la lineal, pero empezando por las cláusulas de la negación de la conclusión.',
  },
];

@Component({
  selector: 'app-resolution-page',
  imports: [
    FormulaInput,
    StepsList,
    ErrorMessage,
    HintPanel,
    ExampleChips,
    ResolutionTree,
    RouterLink,
  ],
  template: `
    <h1>Resolución</h1>
    <p class="intro">
      Comprueba si un razonamiento es válido por reducción al absurdo: se toman las premisas y la
      <strong>negación de la conclusión</strong>, se pasan a cláusulas (el conjunto S) y se
      resuelven. Si se llega a la cláusula vacía <strong>□</strong>, el razonamiento es válido.
      <a routerLink="/como-funciona" fragment="resolucion">Más sobre la resolución</a>
    </p>

    <app-formula-input
      id="res-input"
      label="Razonamiento"
      [(value)]="input"
      (checked)="onChecked($event.parsed?.canonical ?? null)"
    />
    <app-example-chips [examples]="examples" (pick)="input.set($event)" />

    <fieldset class="stacked">
      <legend>Estrategia</legend>
      @for (s of strategies; track s.value) {
        <label>
          <input
            type="radio"
            name="strategy"
            [value]="s.value"
            [checked]="strategy() === s.value"
            (change)="setStrategy(s.value)"
          />
          {{ s.label }}
          <span class="strategy-help">{{ s.help }}</span>
        </label>
      }
    </fieldset>
    <label class="inline">
      <input type="checkbox" [checked]="simplify()" (change)="toggleSimplify()" />
      Simplificar antes: quitar las cláusulas con un literal puro y las subsumidas
    </label>

    <app-error-message [error]="state.error()" />
    @if (state.loading()) {
      <p class="loading" role="status">Resolviendo…</p>
    }
    @if (state.value(); as r) {
      <section class="result" aria-live="polite">
        <div class="verdict" [class.ok]="r.valid" [class.bad]="!r.valid">
          @if (r.valid) {
            <p>✓ Se llega a □: el razonamiento es válido.</p>
          } @else {
            <p>✗ No se llega a □: el razonamiento no es válido.</p>
          }
        </div>
        @if (r.inconsistentPremises) {
          <p class="warning">
            Las premisas son inconsistentes: sus cláusulas solas ya llegan a □. Por eso es válido,
            sea cual sea la conclusión.
          </p>
        }

        <h2>El conjunto de cláusulas S</h2>
        <ul class="clause-set">
          @for (c of r.clauses; track $index; let i = $index) {
            <li [class.support]="fromConclusion(r, i)">
              {{ c }}
              <small>{{
                fromConclusion(r, i) ? 'de la negación de la conclusión' : 'de las premisas'
              }}</small>
            </li>
          }
        </ul>

        @if (r.valid) {
          <h2>La derivación</h2>
          <p class="legend-inline">
            Se lee de arriba abajo: cada cláusula sale de las dos que tiene encima, y □ queda al
            final.
            @if (r.strategy !== 'general') {
              Las troncales tienen el borde azul y las laterales, discontinuo.
            }
          </p>
          <app-resolution-tree [derivation]="r.derivation" [linear]="r.strategy !== 'general'" />
        }
        <details>
          <summary>Ver como lista numerada</summary>
          <pre class="derivation">{{ r.text }}</pre>
        </details>
        @if (r.revokedDecisions.length) {
          <app-steps-list
            [steps]="r.revokedDecisions"
            title="Decisiones replanteadas (backtracking)"
            [open]="true"
          />
        }
        <app-steps-list [steps]="r.steps" title="Todos los pasos" />
      </section>
    }

    <h2>Comprueba tu resolución</h2>
    <p class="help">
      Una línea por cláusula: el número, la cláusula y su origen: <code>S</code> si es de S, o
      <code>R i, j</code> si es la resolvente de las líneas i y j. Por ejemplo
      <code>4 L R 1, 2</code>. Se usa la estrategia elegida arriba.
    </p>
    <button type="button" (click)="startWithS()" [disabled]="!state.value()">
      Empezar con las cláusulas de S
    </button>
    <label for="res-text">Tu resolución</label>
    <textarea
      id="res-text"
      rows="8"
      spellcheck="false"
      [value]="text()"
      (input)="text.set($any($event.target).value)"
    ></textarea>
    <button type="button" (click)="check()" [disabled]="checked.loading() || !text().trim()">
      Comprobar
    </button>
    <app-hint-panel [request]="hintRequest()" (useLine)="append($event)" />
    <app-error-message [error]="checked.error()" />
    @if (checked.value(); as c) {
      <div class="verdict" [class.ok]="c.valid" [class.bad]="!c.valid" aria-live="polite">
        <p>{{ c.valid ? '✓ Tu resolución es correcta.' : '✗ Tu resolución tiene errores.' }}</p>
      </div>
      <ul class="line-verdicts">
        @for (l of c.lines; track l.number) {
          <li [class.ok]="l.correct" [class.bad]="!l.correct">
            Línea {{ l.number }}: {{ l.correct ? 'correcta' : l.errors[0].message }}
          </li>
        }
        @for (e of c.errors; track e.code) {
          <li class="bad">{{ e.message }}</li>
        }
      </ul>
    }
  `,
})
export class ResolutionPage {
  private readonly service = inject(ResolutionService);
  protected readonly examples = EXAMPLES;
  protected readonly strategies = STRATEGIES;
  protected readonly input = signal(query('input', 'K → L, L → M ∴ K → M'));
  protected readonly strategy = signal<Strategy>(query('strategy', 'general') as Strategy);
  protected readonly simplify = signal(false);
  protected readonly text = signal('');
  private readonly argument = signal<string | null>(null);
  protected readonly state = new RequestState<ResolutionResponse>();
  protected readonly checked = new RequestState<CheckResponse>();
  protected readonly hintRequest = computed(() =>
    this.input().trim()
      ? {
          type: 'resolution' as const,
          input: this.input(),
          state: this.text(),
          strategy: this.strategy(),
        }
      : null,
  );

  /** Solves as soon as the editor says the argument is well written. */
  protected onChecked(canonical: string | null): void {
    this.argument.set(canonical);
    this.solve();
  }

  protected setStrategy(s: Strategy): void {
    this.strategy.set(s);
    this.solve();
  }

  protected toggleSimplify(): void {
    this.simplify.set(!this.simplify());
    this.solve();
  }

  private solve(): void {
    const argument = this.argument();
    if (argument) this.state.run(this.service.resolve(argument, this.strategy(), this.simplify()));
  }

  /** The clauses of the negated conclusion are the support set. */
  protected fromConclusion(r: ResolutionResponse, i: number): boolean {
    return r.supportSet.includes(r.clauses[i]);
  }

  protected startWithS(): void {
    const r = this.state.value();
    if (!r) return;
    this.text.set(r.clauses.map((c, i) => `${i + 1}  ${c}  S`).join('\n'));
  }

  protected check(): void {
    this.checked.run(this.service.check(this.input(), this.text(), this.strategy() !== 'general'));
  }

  protected append(line: string): void {
    this.text.set(this.text().trim() ? this.text().trimEnd() + '\n' + line : line);
  }
}
