import { Component, computed, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { query } from '../shared/query';
import { FormulaInput } from '../shared/formula-input';
import { mainConnective, splitArgument } from '../shared/reading';
import { ApiError, ParseResponse } from '../api/api.models';

const EXAMPLES = [
  { text: 'K ∧ L ∨ M', note: '∧ y ∨ tienen la misma prioridad' },
  { text: 'K ∨ L ∧ M', note: 'se lee de izquierda a derecha' },
  { text: 'K → L → M', note: '→ también asocia por la izquierda' },
  { text: '(K ∧ L) ∨ M', note: '¿sobran los paréntesis?' },
  { text: '¬(K ∧ L) → M', note: 'negación de un paréntesis' },
  { text: 'K ∧ ∧ L', note: 'mal escrito' },
  { text: 'K → L, L → M ∴ K → M', note: 'un razonamiento' },
];

const ASCII = [
  { symbol: '¬', name: 'negación', keys: '~ o !' },
  { symbol: '∧', name: 'conjunción', keys: '&' },
  { symbol: '∨', name: 'disyunción', keys: '|' },
  { symbol: '→', name: 'implicación', keys: '->' },
  { symbol: '∴', name: 'por tanto', keys: ':.' },
];

/** One "Prioridades" step: the group formed and why. */
interface Grouping {
  group: string;
  reason: string;
}

@Component({
  selector: 'app-formulas-page',
  imports: [FormulaInput, RouterLink],
  template: `
    <h1>Leer un enunciado</h1>
    <p class="intro">
      Escribe un enunciado o un razonamiento y te diremos si está <strong>bien escrito</strong>,
      <strong>cómo lo agrupan las prioridades de la UOC</strong> y
      <strong>qué paréntesis sobran</strong>, como en los ejercicios 1 a 3 del módulo. Se comprueba
      mientras escribes.
      <a routerLink="/como-funciona" fragment="notacion">Cómo se escriben</a>
    </p>

    <app-formula-input
      id="formula"
      label="Enunciado o razonamiento"
      [summary]="false"
      [(value)]="text"
      (checked)="checkedText.set($event.text); parsed.set($event.parsed); error.set($event.error)"
    />

    <div class="try">
      <span>Prueba con:</span>
      @for (e of examples; track e.text) {
        <button
          type="button"
          class="chip"
          (click)="text.set(e.text)"
          [title]="e.note"
          [attr.aria-label]="e.text + ': ' + e.note"
        >
          {{ e.text }}
        </button>
      }
    </div>

    <section class="result" aria-live="polite">
      @if (syntaxError()) {
        <p class="verdict bad">✗ No es un enunciado bien formado.</p>
        <p class="help">
          Corrige lo que se señala arriba con <code>^</code>. Un enunciado bien formado alterna
          átomos y conectivas: cada ∧, ∨ o → tiene un enunciado a cada lado, ¬ va delante de un
          enunciado y cada paréntesis abierto se cierra.
        </p>
      } @else if (serviceError(); as e) {
        <p class="service-error" role="alert">
          No se ha podido comprobar el enunciado: {{ e.detail }}
        </p>
      } @else if (parsed(); as p) {
        <p class="verdict ok">
          ✓
          {{
            p.kind === 'argument'
              ? 'Es un razonamiento bien formado.'
              : 'Es un enunciado bien formado.'
          }}
        </p>

        <h2>Cómo se lee</h2>
        <p class="reading">{{ p.parenthesized }}</p>
        <p class="help">Es la misma expresión con todos sus paréntesis: así la entiende la UOC.</p>

        @if (p.kind === 'formula') {
          @if (connective(); as c) {
            <p>
              Es una <strong>{{ c.name }}</strong> (conectiva principal
              <strong>{{ c.symbol }}</strong>)
              @if (c.parts.length === 2) {
                de <code>{{ c.parts[0] }}</code> y <code>{{ c.parts[1] }}</code>.
              } @else {
                de <code>{{ c.parts[0] }}</code>.
              }
            </p>
          } @else {
            <p>Es un enunciado atómico: no tiene conectivas.</p>
          }
        } @else if (argument(); as a) {
          <ul class="argument">
            @for (premise of a.premises; track $index) {
              <li>
                Premisa {{ $index + 1 }}: <code>{{ premise }}</code>
              </li>
            }
            <li>
              Conclusión: <code>{{ a.conclusion }}</code>
            </li>
          </ul>
        }

        @if (order().length) {
          <h2>Orden de lectura</h2>
          <p class="help">
            Primero ¬; después ∧ y ∨, con la misma prioridad, de izquierda a derecha; al final →,
            también de izquierda a derecha.
          </p>
          <ol class="order">
            @for (g of order(); track $index) {
              <li>
                <code>{{ g.group }}</code> <span class="reason">— {{ g.reason }}</span>
              </li>
            }
          </ol>
        }

        <h2>Paréntesis que sobran</h2>
        @if (redundant().length) {
          <p class="marked" aria-hidden="true">
            @for (c of marked(); track $index) {
              @if (c.mark) {
                <mark>{{ c.char }}</mark>
              } @else {
                <span>{{ c.char }}</span>
              }
            }
          </p>
          <ul class="redundant">
            @for (r of redundant(); track $index) {
              <li>{{ r }}</li>
            }
          </ul>
          <p>
            Sin los paréntesis innecesarios: <code>{{ p.canonical }}</code>
          </p>
        } @else {
          <p class="redundant">No sobra ningún paréntesis.</p>
        }

        <h2>Átomos</h2>
        <p class="atoms">
          @if (p.atoms.length) {
            {{ p.atoms.join(', ') }}: {{ p.atoms.length }}
            {{ p.atoms.length === 1 ? 'átomo' : 'átomos' }}, así que su tabla de verdad tiene
            {{ rows(p) }} filas.
          } @else {
            No tiene átomos: solo constantes.
          }
        </p>

        <h2>¿Y ahora qué?</h2>
        <ul class="next">
          @if (p.kind === 'formula') {
            <li>
              <a routerLink="/tablas" [queryParams]="{ input: p.canonical }"
                >Hacer su tabla de verdad</a
              >
            </li>
            <li>
              <a routerLink="/formas-normales" [queryParams]="{ input: p.canonical }"
                >Pasarlo a forma normal (FNC o FND)</a
              >
            </li>
          } @else {
            <li>
              <a routerLink="/tablas" [queryParams]="{ input: p.canonical }"
                >Comprobar si es válido con una tabla de verdad</a
              >
            </li>
            <li>
              <a routerLink="/resolucion" [queryParams]="{ input: p.canonical }"
                >Comprobarlo por resolución</a
              >
            </li>
            <li>
              <a routerLink="/deduccion" [queryParams]="{ input: p.canonical }"
                >Demostrarlo por deducción natural</a
              >
            </li>
          }
        </ul>
      }
    </section>

    <details class="legend">
      <summary>Cómo escribir los símbolos con el teclado</summary>
      <table>
        <thead>
          <tr>
            <th scope="col">Símbolo</th>
            <th scope="col">Nombre</th>
            <th scope="col">Teclea</th>
          </tr>
        </thead>
        <tbody>
          @for (a of ascii; track a.symbol) {
            <tr>
              <td>{{ a.symbol }}</td>
              <td>{{ a.name }}</td>
              <td>
                <kbd>{{ a.keys }}</kbd>
              </td>
            </tr>
          }
        </tbody>
      </table>
      <p>
        Los átomos son letras mayúsculas (la <kbd>v</kbd> minúscula no es ∨). En un razonamiento,
        las premisas van separadas por comas y la conclusión después de ∴.
      </p>
    </details>
  `,
})
export class FormulasPage {
  protected readonly examples = EXAMPLES;
  protected readonly ascii = ASCII;
  protected readonly text = signal(query('input', 'K ∧ L ∨ M'));
  /** The text that {@link parsed} answers, to mark its parentheses. */
  protected readonly checkedText = signal('');
  protected readonly parsed = signal<ParseResponse | null>(null);
  protected readonly error = signal<ApiError | null>(null);

  /** Only a 400 means the formula is badly written; anything else is the service failing. */
  protected readonly syntaxError = computed(() =>
    this.error()?.status === 400 ? this.error() : null,
  );
  protected readonly serviceError = computed(() =>
    this.error() && this.error()!.status !== 400 ? this.error() : null,
  );

  protected readonly connective = computed(() => {
    const p = this.parsed();
    return p ? mainConnective(p.parenthesized) : null;
  });

  protected readonly argument = computed(() => {
    const p = this.parsed();
    return p?.kind === 'argument' ? splitArgument(p.parenthesized) : null;
  });

  protected readonly order = computed<Grouping[]>(() =>
    (this.parsed()?.steps ?? [])
      .filter((s) => s.rule === 'Prioridades')
      .map((s) => {
        const text = s.description.replace(/^Se lee /, '');
        const i = text.lastIndexOf('): ');
        return i < 0
          ? { group: text, reason: '' }
          : { group: text.slice(0, i + 1), reason: text.slice(i + 3) };
      }),
  );

  /** The checked text split into pieces, with the redundant parentheses marked. */
  protected readonly marked = computed(() => {
    const columns = new Set<number>();
    for (const r of this.redundant()) {
      const m = /columnas (\d+) y (\d+)/.exec(r);
      if (m) {
        columns.add(Number(m[1]));
        columns.add(Number(m[2]));
      }
    }
    return [...this.checkedText()].map((char, i) => ({ char, mark: columns.has(i + 1) }));
  });

  protected readonly redundant = computed(() =>
    (this.parsed()?.steps ?? [])
      .filter((s) => s.rule === 'Paréntesis innecesarios')
      .map((s) => s.description),
  );

  protected rows(p: ParseResponse): number {
    return 2 ** p.atoms.length;
  }
}
