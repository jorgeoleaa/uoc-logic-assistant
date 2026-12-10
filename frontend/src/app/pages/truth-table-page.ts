import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { query } from '../shared/query';
import { FormulaInput } from '../shared/formula-input';
import { StepsList } from '../shared/steps-list';
import { ErrorMessage } from '../shared/error-message';
import { ExampleChips } from '../shared/example-chips';
import { TruthTableView } from './truth-table-view';
import { TruthTableService } from '../api/services';
import { EquivalenceResponse, ParseResponse, TruthTableResponse } from '../api/api.models';
import { RequestState } from '../api/request-state';

const EXAMPLES = [
  { text: 'K ∨ ¬K', note: 'una tautología' },
  { text: 'K ∧ ¬K', note: 'una antinomia' },
  { text: 'K → L ∧ M', note: 'contingente' },
  { text: 'K → L, L → M ∴ K → M', note: 'un razonamiento válido' },
  { text: 'K → L, L ∴ K', note: 'un razonamiento no válido' },
  { text: 'K, ¬K ∴ L', note: 'premisas inconsistentes' },
];

const PAIRS = [
  { left: '¬(K ∧ L)', right: '¬K ∨ ¬L', note: 'De Morgan' },
  { left: 'K → L', right: '¬L → ¬K', note: 'contrarrecíproco' },
  { left: 'K → L', right: 'L → K', note: 'no equivalentes' },
  { left: 'K ∧ L ∨ M', right: 'K ∧ (L ∨ M)', note: 'la precedencia importa' },
];

@Component({
  selector: 'app-truth-table-page',
  imports: [FormulaInput, StepsList, ErrorMessage, ExampleChips, TruthTableView, RouterLink],
  template: `
    <h1>Tablas de verdad</h1>
    <p class="intro">
      Escribe un <strong>enunciado</strong> para saber si es una tautología, una antinomia o
      contingente, o un <strong>razonamiento</strong> (premisas, ∴ conclusión) para saber si es
      válido. La tabla se calcula sola en cuanto está bien escrito, con el formato del módulo.
      <a routerLink="/como-funciona" fragment="tablas">Más sobre las tablas</a>
    </p>

    <app-formula-input
      id="tt-input"
      label="Enunciado o razonamiento"
      [(value)]="input"
      (checked)="onChecked($event.parsed)"
    />
    <app-example-chips [examples]="examples" (pick)="input.set($event)" />

    <app-error-message [error]="state.error()" />
    @if (state.loading()) {
      <p class="loading" role="status">Calculando la tabla…</p>
    }
    @if (state.value(); as t) {
      <section class="result" aria-live="polite">
        <div class="verdict" [class.ok]="good(t)" [class.bad]="!good(t)">
          @if (t.classification) {
            <p>{{ classification(t) }}</p>
          } @else if (t.valid) {
            <p>✓ El razonamiento es válido.</p>
            <p class="why">
              En todas las filas en que las premisas son V, la conclusión también es V.
            </p>
          } @else {
            <p>
              ✗ El razonamiento no es válido: hay {{ t.counterexamples!.length }}
              {{ t.counterexamples!.length === 1 ? 'contraejemplo' : 'contraejemplos' }}.
            </p>
            <p class="why">
              Un contraejemplo es una fila con todas las premisas V y la conclusión F:
              {{ t.counterexamples!.join('; ') }}. Está en rojo en la tabla.
            </p>
          }
        </div>
        @if (t.inconsistentPremises) {
          <p class="warning">
            Las premisas son inconsistentes: ninguna fila las hace V todas a la vez. Por eso el
            razonamiento es válido, sea cual sea la conclusión.
          </p>
        }

        <details class="how-to-read">
          <summary>Cómo leer la tabla</summary>
          <ul>
            <li>Las columnas grises son los átomos, en el orden en que aparecen.</li>
            <li>La primera fila es toda V, y el primer átomo es el que cambia más despacio.</li>
            <li>
              En negrita, {{ t.classification ? 'el enunciado' : 'las premisas y la conclusión' }}.
              Marca «Ver las columnas intermedias» para ver cada subenunciado.
            </li>
            @if (!t.classification) {
              <li>Las filas en rojo son contraejemplos.</li>
            }
          </ul>
        </details>
        <app-truth-table-view [table]="t" />
        <app-steps-list [steps]="t.steps ?? []" title="Cómo se ha calculado" />

        <h2>¿Y ahora qué?</h2>
        <ul class="next">
          @if (t.classification) {
            <li>
              <a routerLink="/formas-normales" [queryParams]="{ input: checkedText() }"
                >Pasarlo a forma normal</a
              >
            </li>
          } @else {
            <li>
              <a routerLink="/resolucion" [queryParams]="{ input: checkedText() }"
                >Comprobarlo por resolución</a
              >
            </li>
            <li>
              <a routerLink="/deduccion" [queryParams]="{ input: checkedText() }"
                >Demostrarlo por deducción natural</a
              >
            </li>
          }
        </ul>
      </section>
    }

    <h2>¿Son equivalentes dos enunciados?</h2>
    <p class="help">
      Dos enunciados son equivalentes si tienen el mismo valor en todas las filas de la tabla.
    </p>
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
      <div class="try">
        <span>Prueba con:</span>
        @for (p of pairs; track p.left + p.right) {
          <button
            type="button"
            class="chip"
            (click)="left.set(p.left); right.set(p.right); compare()"
            [attr.aria-label]="p.left + ' y ' + p.right + ': ' + p.note"
          >
            {{ p.left }} · {{ p.right }}
          </button>
        }
      </div>
      <button type="submit" [disabled]="equivalence.loading()">Comparar</button>
    </form>
    <app-error-message [error]="equivalence.error()" />
    @if (equivalence.value(); as e) {
      <p
        class="equivalence-verdict verdict"
        aria-live="polite"
        [class.ok]="e.equivalent"
        [class.bad]="!e.equivalent"
      >
        @if (e.equivalent) {
          ✓ Son equivalentes: tienen el mismo valor en todas las filas.
        } @else {
          ✗ No son equivalentes: con {{ e.distinguishing }} tienen valores distintos (en rojo).
        }
      </p>
      <div class="table-wrap">
        <table class="comparison truth-table">
          <caption>
            Los dos enunciados fila a fila
          </caption>
          <thead>
            <tr>
              @for (a of e.table.atoms; track a) {
                <th scope="col" class="atom">{{ a }}</th>
              }
              <th scope="col" class="key">{{ comparedLeft() }}</th>
              <th scope="col" class="key">{{ comparedRight() }}</th>
            </tr>
          </thead>
          <tbody>
            @for (row of e.table.rows; track $index; let i = $index) {
              <tr [class.differs]="e.leftValues[i] !== e.rightValues[i]">
                @for (v of row.atoms; track $index) {
                  <td class="atom">{{ v }}</td>
                }
                <td class="key">{{ e.leftValues[i] }}</td>
                <td class="key">{{ e.rightValues[i] }}</td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    }
  `,
})
export class TruthTablePage {
  private readonly service = inject(TruthTableService);
  protected readonly examples = EXAMPLES;
  protected readonly pairs = PAIRS;
  protected readonly input = signal(query('input', 'K → L, L → M ∴ K → M'));
  protected readonly left = signal(query('left', '¬(K ∧ L)'));
  protected readonly right = signal(query('right', '¬K ∨ ¬L'));
  /** The text of the last table, for the links to other screens. */
  protected readonly checkedText = signal('');
  protected readonly comparedLeft = signal('');
  protected readonly comparedRight = signal('');
  protected readonly state = new RequestState<TruthTableResponse>();
  protected readonly equivalence = new RequestState<EquivalenceResponse>();

  /** The table is computed as soon as the editor says the input is well written. */
  protected onChecked(parsed: ParseResponse | null): void {
    if (!parsed) return;
    this.checkedText.set(parsed.canonical);
    this.state.run(this.service.table(parsed.canonical || this.input()));
  }

  protected compare(): void {
    this.comparedLeft.set(this.left());
    this.comparedRight.set(this.right());
    this.equivalence.run(this.service.equivalence(this.left(), this.right()));
  }

  protected good(t: TruthTableResponse): boolean {
    return t.classification ? t.classification !== 'antinomy' : !!t.valid;
  }

  protected classification(t: TruthTableResponse): string {
    const last = t.columns.length - 1;
    const trues = t.rows.filter((r) => r.values[last] === 'V').length;
    const falses = t.rows.length - trues;
    switch (t.classification) {
      case 'tautology':
        return '✓ Es una tautología: es V en todas las filas, así que es un teorema.';
      case 'antinomy':
        return 'Es una antinomia: es F en todas las filas, así que es una contradicción.';
      default:
        return `Es contingente: es V en ${trues} ${trues === 1 ? 'fila' : 'filas'} y F en ${falses}.`;
    }
  }
}
