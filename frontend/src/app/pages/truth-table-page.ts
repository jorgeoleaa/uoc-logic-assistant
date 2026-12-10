import { query } from '../shared/query';
import { Component, signal } from '@angular/core';
import { FormulaInput } from '../shared/formula-input';
import { StepsList } from '../shared/steps-list';
import { ErrorMessage } from '../shared/error-message';
import { TruthTableView } from './truth-table-view';
import { TruthTableService } from '../api/services';
import { EquivalenceResponse, TruthTableResponse } from '../api/api.models';
import { RequestState } from '../api/request-state';
import { inject } from '@angular/core';

const CLASSIFICATION: Record<string, string> = {
  tautology: 'una tautología (siempre V)',
  antinomy: 'una antinomia (siempre F)',
  contingent: 'contingente (a veces V, a veces F)',
};

@Component({
  selector: 'app-truth-table-page',
  imports: [FormulaInput, StepsList, ErrorMessage, TruthTableView],
  template: `
    <h1>Tablas de verdad</h1>
    <form (submit)="$event.preventDefault(); compute()">
      <app-formula-input id="tt-input" label="Enunciado o razonamiento" [(value)]="input" />
      <button type="submit" [disabled]="state.loading()">Calcular</button>
    </form>
    <app-error-message [error]="state.error()" />
    @if (state.value(); as t) {
      <div aria-live="polite" class="verdict">
        @if (t.classification) {
          <p>El enunciado es {{ classification(t) }}.</p>
        } @else {
          <p [class.ok]="t.valid" [class.bad]="!t.valid">
            El razonamiento {{ t.valid ? 'es correcto' : 'no es correcto' }}.
          </p>
          @if (t.inconsistentPremises) {
            <p class="warning">
              Las premisas son inconsistentes: ninguna fila las hace todas V, así que el
              razonamiento es correcto de forma trivial.
            </p>
          }
          @if (t.counterexamples?.length) {
            <p>Contraejemplos (resaltados): {{ t.counterexamples!.join('; ') }}.</p>
          }
        }
      </div>
      <app-truth-table-view [table]="t" />
      <app-steps-list [steps]="t.steps ?? []" />
    }

    <h2>Equivalencia de dos enunciados</h2>
    <form (submit)="$event.preventDefault(); compare()">
      <app-formula-input
        id="eq-left"
        label="Primer enunciado"
        [allowArgument]="false"
        [(value)]="left"
      />
      <app-formula-input
        id="eq-right"
        label="Segundo enunciado"
        [allowArgument]="false"
        [(value)]="right"
      />
      <button type="submit" [disabled]="equivalence.loading()">Comparar</button>
    </form>
    <app-error-message [error]="equivalence.error()" />
    @if (equivalence.value(); as e) {
      <p aria-live="polite" [class.ok]="e.equivalent" [class.bad]="!e.equivalent">
        @if (e.equivalent) {
          Son equivalentes: tienen el mismo valor en todas las filas.
        } @else {
          No son equivalentes: con {{ e.distinguishing }} tienen valores distintos.
        }
      </p>
    }
  `,
})
export class TruthTablePage {
  private readonly service = inject(TruthTableService);
  protected readonly input = signal(query('input', 'K → L, L → M ∴ K → M'));
  protected readonly left = signal(query('left', '¬(K ∧ L)'));
  protected readonly right = signal(query('right', '¬K ∨ ¬L'));
  protected readonly state = new RequestState<TruthTableResponse>();
  protected readonly equivalence = new RequestState<EquivalenceResponse>();

  protected compute(): void {
    this.state.run(this.service.table(this.input()));
  }

  protected compare(): void {
    this.equivalence.run(this.service.equivalence(this.left(), this.right()));
  }

  protected classification(t: TruthTableResponse): string {
    return CLASSIFICATION[t.classification!];
  }
}
