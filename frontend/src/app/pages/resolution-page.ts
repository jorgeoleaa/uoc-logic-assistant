import { query } from '../shared/query';
import { Component, computed, inject, signal } from '@angular/core';
import { FormulaInput } from '../shared/formula-input';
import { StepsList } from '../shared/steps-list';
import { ErrorMessage } from '../shared/error-message';
import { HintPanel } from '../shared/hint-panel';
import { ResolutionTree } from './resolution-tree';
import { ResolutionService } from '../api/services';
import { CheckResponse, ResolutionResponse, Strategy } from '../api/api.models';
import { RequestState } from '../api/request-state';

@Component({
  selector: 'app-resolution-page',
  imports: [FormulaInput, StepsList, ErrorMessage, HintPanel, ResolutionTree],
  template: `
    <h1>Resolución</h1>
    <form (submit)="$event.preventDefault(); solve()">
      <app-formula-input id="res-input" label="Razonamiento" [(value)]="input" />
      <fieldset class="inline">
        <legend>Estrategia</legend>
        @for (s of strategies; track s.value) {
          <label
            ><input
              type="radio"
              name="strategy"
              [value]="s.value"
              [checked]="strategy() === s.value"
              (change)="strategy.set(s.value)"
            />
            {{ s.label }}</label
          >
        }
      </fieldset>
      <label class="inline"
        ><input type="checkbox" [checked]="simplify()" (change)="simplify.set(!simplify())" />
        Simplificar antes (literal puro y subsunción)</label
      >
      <button type="submit" [disabled]="state.loading()">Resolver</button>
    </form>
    <app-error-message [error]="state.error()" />
    @if (state.value(); as r) {
      <div aria-live="polite" class="verdict">
        <p [class.ok]="r.valid" [class.bad]="!r.valid">
          {{
            r.valid
              ? 'Se llega a □: el razonamiento es correcto.'
              : 'No se llega a □: el razonamiento no es correcto.'
          }}
        </p>
        @if (r.inconsistentPremises) {
          <p class="warning">Las premisas son inconsistentes: sus cláusulas solas ya llegan a □.</p>
        }
      </div>
      <p>
        S = {{ '{' }} {{ r.clauses.join(', ') }} {{ '}' }}
        @if (r.strategy === 'support-set') {
          · conjunto de apoyo: {{ r.supportSet.join(', ') }}
        }
      </p>
      <app-resolution-tree [derivation]="r.derivation" [linear]="r.strategy !== 'general'" />
      <pre class="derivation">{{ r.text }}</pre>
      @if (r.revokedDecisions.length) {
        <app-steps-list [steps]="r.revokedDecisions" title="Decisiones revocadas" [open]="true" />
      }
      <app-steps-list [steps]="r.steps" />
    }

    <h2>Comprueba tu resolución</h2>
    <p>
      Una línea por cláusula: <code>número cláusula S</code>, <code>R i, j</code> o
      <code>↓ i</code>.
    </p>
    <label for="res-text">Tu resolución</label>
    <textarea
      id="res-text"
      rows="8"
      spellcheck="false"
      [value]="text()"
      (input)="text.set($any($event.target).value)"
    ></textarea>
    <button type="button" (click)="check()" [disabled]="checked.loading()">Comprobar</button>
    <app-hint-panel [request]="hintRequest()" (useLine)="append($event)" />
    <app-error-message [error]="checked.error()" />
    @if (checked.value(); as c) {
      <ul class="line-verdicts" aria-live="polite">
        @for (l of c.lines; track l.number) {
          <li [class.ok]="l.correct" [class.bad]="!l.correct">
            Línea {{ l.number }}: {{ l.correct ? 'correcta' : l.errors[0].message }}
          </li>
        }
        @for (e of c.errors; track e.code) {
          <li class="bad">{{ e.message }}</li>
        }
        @if (c.valid) {
          <li class="ok">La resolución es correcta.</li>
        }
      </ul>
    }
  `,
})
export class ResolutionPage {
  private readonly service = inject(ResolutionService);
  protected readonly strategies: { value: Strategy; label: string }[] = [
    { value: 'general', label: 'General' },
    { value: 'linear', label: 'Lineal' },
    { value: 'support-set', label: 'Lineal con conjunto de apoyo' },
  ];
  protected readonly input = signal(query('input', 'K → L, L → M ∴ K → M'));
  protected readonly strategy = signal<Strategy>(query('strategy', 'general') as Strategy);
  protected readonly simplify = signal(false);
  protected readonly text = signal('');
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

  protected solve(): void {
    this.state.run(this.service.resolve(this.input(), this.strategy(), this.simplify()));
  }

  protected check(): void {
    this.checked.run(this.service.check(this.input(), this.text(), this.strategy() !== 'general'));
  }

  protected append(line: string): void {
    this.text.set(this.text().trim() ? this.text().trimEnd() + '\n' + line : line);
  }
}
