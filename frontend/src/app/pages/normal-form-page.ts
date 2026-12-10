import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { query } from '../shared/query';
import { FormulaInput } from '../shared/formula-input';
import { ErrorMessage } from '../shared/error-message';
import { HintPanel } from '../shared/hint-panel';
import { ExampleChips } from '../shared/example-chips';
import { groupNormalFormSteps } from '../shared/normal-form-steps';
import { NormalFormService } from '../api/services';
import { NormalFormResponse, NormalFormType } from '../api/api.models';
import { RequestState } from '../api/request-state';

const EXAMPLES = [
  { text: 'P → Q ∧ R', note: 'elimina la implicación y distribuye' },
  { text: '¬(P ∧ Q) → R', note: 'De Morgan' },
  { text: '(P ∨ Q) ∧ ¬P', note: 'ya está en FNC' },
  { text: 'P ∧ Q ∨ ¬P ∧ R', note: 'la precedencia importa' },
  { text: '¬(P → Q) ∨ (P ∧ ¬P)', note: 'simplifica con complementariedad' },
];

@Component({
  selector: 'app-normal-form-page',
  imports: [FormulaInput, ErrorMessage, HintPanel, ExampleChips, RouterLink],
  template: `
    <h1>Formas normales</h1>
    <p class="intro">
      Transforma un enunciado en <strong>FNC</strong> (forma normal conjuntiva: una conjunción de
      disyunciones de literales, la que usa la resolución) o en <strong>FND</strong> (forma normal
      disyuntiva: una disyunción de conjunciones). Se hace paso a paso, como en el módulo, con el
      nombre de cada ley.
      <a routerLink="/como-funciona" fragment="formas-normales">Las leyes</a>
    </p>

    <details class="method-box">
      <summary>Los pasos del método</summary>
      <ol class="method">
        <li>Eliminar las implicaciones: A → B pasa a ¬A ∨ B.</li>
        <li>Interiorizar las negaciones con De Morgan, hasta que solo afecten a átomos.</li>
        <li>Simplificar las dobles negaciones: ¬¬A pasa a A.</li>
        <li>
          Distribuir: en la FNC, ∨ sobre ∧ (5b), para dejar las conjunciones fuera; en la FND, ∧
          sobre ∨ (5a).
        </li>
        <li>Simplificar con idempotencia, complementariedad, ínfimo y supremo.</li>
      </ol>
    </details>

    <app-formula-input
      id="nf-input"
      label="Enunciado"
      [allowArgument]="false"
      [(value)]="input"
      (checked)="onChecked($event.parsed?.canonical ?? null)"
    />
    <app-example-chips [examples]="examples" (pick)="input.set($event)" />
    <fieldset class="inline">
      <legend>Forma</legend>
      <label
        ><input
          type="radio"
          name="form"
          value="CNF"
          [checked]="form() === 'CNF'"
          (change)="setForm('CNF')"
        />
        FNC (conjuntiva)</label
      >
      <label
        ><input
          type="radio"
          name="form"
          value="DNF"
          [checked]="form() === 'DNF'"
          (change)="setForm('DNF')"
        />
        FND (disyuntiva)</label
      >
    </fieldset>

    <app-error-message [error]="state.error()" />
    @if (state.loading()) {
      <p class="loading" role="status">Calculando…</p>
    }
    @if (state.value(); as r) {
      <section class="result" aria-live="polite">
        <div class="verdict ok">
          <p>{{ r.form === 'CNF' ? 'FNC' : 'FND' }}: {{ r.result }}</p>
        </div>
        @if (r.form === 'CNF' && r.clauses.length) {
          <p class="clauses">
            Sus cláusulas (la forma clausular, que es lo que usa la resolución):
            <code>{{ '{' }} {{ r.clauses.join(', ') }} {{ '}' }}</code>
          </p>
        }

        <h2>Paso a paso</h2>
        <ol class="nf-groups">
          @for (g of groups(); track g.number) {
            <li class="nf-group">
              <h3>Paso {{ g.number }}: {{ g.title }}</h3>
              @if (g.laws.length) {
                <ul>
                  @for (l of g.laws; track $index) {
                    <li>
                      <span class="law">{{ l.law }}</span>
                      <mark>{{ l.before }}</mark> ⟶ <mark class="after">{{ l.after }}</mark>
                    </li>
                  }
                </ul>
              } @else {
                <p class="help">No cambia nada en este paso.</p>
              }
              <p class="step-result">
                Queda: <code>{{ g.result }}</code>
              </p>
            </li>
          }
        </ol>

        <h2>¿Y ahora qué?</h2>
        <ul class="next">
          <li>
            <a routerLink="/tablas" [queryParams]="{ left: input(), right: r.result }"
              >Comprobar con una tabla que es equivalente al original</a
            >
          </li>
        </ul>
      </section>
    }

    <h2>¿Lo haces tú?</h2>
    <p class="help">
      Si quieres practicar, pide una pista: primero el enfoque, después la ley y, por último, el
      resultado del siguiente paso.
    </p>
    <app-hint-panel [request]="hintRequest()" />
  `,
})
export class NormalFormPage {
  private readonly service = inject(NormalFormService);
  protected readonly examples = EXAMPLES;
  protected readonly input = signal(query('input', 'P → Q ∧ R'));
  protected readonly form = signal<NormalFormType>(query('form', 'CNF') === 'DNF' ? 'DNF' : 'CNF');
  private readonly checked = signal<string | null>(null);
  protected readonly state = new RequestState<NormalFormResponse>();
  protected readonly groups = computed(() => groupNormalFormSteps(this.state.value()?.steps ?? []));
  protected readonly hintRequest = computed(() =>
    this.input().trim()
      ? { type: 'normal-form' as const, input: this.input(), form: this.form() }
      : null,
  );

  /** Computes as soon as the editor says the formula is well written. */
  protected onChecked(canonical: string | null): void {
    this.checked.set(canonical);
    this.compute();
  }

  protected setForm(form: NormalFormType): void {
    this.form.set(form);
    this.compute();
  }

  private compute(): void {
    const formula = this.checked();
    if (formula) this.state.run(this.service.normalForm(formula, this.form()));
  }
}
