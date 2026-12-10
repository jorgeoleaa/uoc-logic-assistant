import { query } from '../shared/query';
import { Component, computed, inject, signal } from '@angular/core';
import { FormulaInput } from '../shared/formula-input';
import { ErrorMessage } from '../shared/error-message';
import { HintPanel } from '../shared/hint-panel';
import { NormalFormService } from '../api/services';
import { NormalFormResponse, NormalFormType } from '../api/api.models';
import { RequestState } from '../api/request-state';

@Component({
  selector: 'app-normal-form-page',
  imports: [FormulaInput, ErrorMessage, HintPanel],
  template: `
    <h1>Formas normales</h1>
    <form (submit)="$event.preventDefault(); compute()">
      <app-formula-input
        id="nf-input"
        label="Enunciado"
        [allowArgument]="false"
        [(value)]="input"
      />
      <fieldset class="inline">
        <legend>Forma</legend>
        <label
          ><input
            type="radio"
            name="form"
            value="CNF"
            [checked]="form() === 'CNF'"
            (change)="form.set('CNF')"
          />
          FNC (conjuntiva)</label
        >
        <label
          ><input
            type="radio"
            name="form"
            value="DNF"
            [checked]="form() === 'DNF'"
            (change)="form.set('DNF')"
          />
          FND (disyuntiva)</label
        >
      </fieldset>
      <button type="submit" [disabled]="state.loading()">Calcular</button>
    </form>
    <app-hint-panel [request]="hintRequest()" />
    <app-error-message [error]="state.error()" />
    @if (state.value(); as r) {
      <p aria-live="polite" class="verdict">
        Resultado: <strong>{{ r.result }}</strong>
      </p>
      <ol class="nf-steps">
        @for (s of r.steps; track $index) {
          <li [class.phase]="s.rule.startsWith('Paso')">
            <details [open]="s.rule.startsWith('Paso')">
              <summary>{{ s.rule }}</summary>
              @if (parts(s.description); as p) {
                <p>
                  <mark>{{ p[0] }}</mark> = <mark class="after">{{ p[1] }}</mark>
                </p>
              } @else {
                <p>{{ s.description }}</p>
              }
            </details>
          </li>
        }
      </ol>
    }
  `,
})
export class NormalFormPage {
  private readonly service = inject(NormalFormService);
  protected readonly input = signal(query('input', 'P → Q ∧ R'));
  protected readonly form = signal<NormalFormType>(query('form', 'CNF') === 'DNF' ? 'DNF' : 'CNF');
  protected readonly state = new RequestState<NormalFormResponse>();
  protected readonly hintRequest = computed(() =>
    this.input().trim()
      ? { type: 'normal-form' as const, input: this.input(), form: this.form() }
      : null,
  );

  protected compute(): void {
    this.state.run(this.service.normalForm(this.input(), this.form()));
  }

  /** "before = after" of a law step, to highlight the transformed part. */
  protected parts(description: string): [string, string] | null {
    const i = description.indexOf(' = ');
    return i > 0 && !description.includes(':')
      ? [description.slice(0, i), description.slice(i + 3)]
      : null;
  }
}
