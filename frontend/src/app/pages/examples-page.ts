import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { ExampleService } from '../api/services';
import { Example } from '../api/api.models';

const TYPES: Record<string, { label: string; route: string }> = {
  parse: { label: 'Sintaxis', route: '/enunciados' },
  'truth-table': { label: 'Tabla de verdad', route: '/tablas' },
  validity: { label: 'Validez', route: '/tablas' },
  equivalence: { label: 'Equivalencia', route: '/tablas' },
  'normal-form': { label: 'Forma normal', route: '/formas-normales' },
  resolution: { label: 'Resolución', route: '/resolucion' },
  'natural-deduction': { label: 'Deducción natural', route: '/deduccion' },
};

@Component({
  selector: 'app-examples-page',
  imports: [RouterLink],
  template: `
    <section class="hero">
      <p class="eyebrow">Lógica de enunciados · UOC</p>
      <h1>Practica lógica paso a paso, con las reglas de los apuntes</h1>
      <p class="lead">
        Escribe un ejercicio y la herramienta lo resuelve o corrige tu solución, explicando cada
        paso con la regla aplicada. Con la notación y la precedencia de la UOC.
      </p>
      <div class="hero-actions">
        <a class="button" routerLink="/deduccion">Empezar a practicar</a>
        <a class="button secondary" routerLink="/como-funciona">Cómo funciona</a>
      </div>
    </section>

    <h2 class="section-title">Herramientas</h2>
    <ul class="tools">
      @for (t of tools; track t.path) {
        <li>
          <a class="tool" [routerLink]="t.path">
            <span class="tool-icon" aria-hidden="true">{{ t.icon }}</span>
            <span class="tool-name">{{ t.name }}</span>
            <span class="tool-text">{{ t.text }}</span>
          </a>
        </li>
      }
    </ul>

    <h2 class="section-title">Ejemplos</h2>
    <p class="help">
      Ejercicios originales para probar la herramienta sin teclear. Elige uno y se abrirá en su
      pantalla.
    </p>
    @for (group of groups(); track group.type) {
      <section class="example-group">
        <h3>{{ group.label }}</h3>
        <ul class="examples">
          @for (e of group.items; track e.id) {
            <li>
              <button type="button" class="link" (click)="open(e)">{{ text(e) }}</button>
            </li>
          }
        </ul>
      </section>
    }
  `,
})
export class ExamplesPage {
  private readonly router = inject(Router);
  protected readonly tools = [
    {
      path: '/enunciados',
      icon: '( )',
      name: 'Enunciados',
      text: 'Comprueba si está bien escrito y cómo se lee con la precedencia de la UOC.',
    },
    {
      path: '/tablas',
      icon: 'V F',
      name: 'Tablas de verdad',
      text: 'Tautologías, validez con contraejemplos y equivalencias.',
    },
    {
      path: '/formas-normales',
      icon: '∧∨',
      name: 'Formas normales',
      text: 'FNC y FND paso a paso, con el nombre de cada ley.',
    },
    {
      path: '/resolucion',
      icon: '□',
      name: 'Resolución',
      text: 'General, lineal y con conjunto de apoyo, con su árbol. Corrige la tuya.',
    },
    {
      path: '/deduccion',
      icon: '⊢',
      name: 'Deducción natural',
      text: 'Escribe tu demostración y se corrige línea a línea, con pistas.',
    },
    {
      path: '/como-funciona',
      icon: '?',
      name: 'Cómo funciona',
      text: 'La notación, los métodos y todas las reglas en una página.',
    },
  ];
  private readonly all = signal<Example[]>([]);

  protected readonly groups = computed(() =>
    Object.entries(TYPES)
      .map(([type, t]) => ({
        type,
        label: t.label,
        items: this.all().filter((e) => e.type === type),
      }))
      .filter((g) => g.items.length),
  );

  constructor() {
    inject(ExampleService)
      .examples()
      .subscribe((e) => this.all.set(e));
  }

  protected text(e: Example): string {
    return e.input ?? `${e.left}  ≡?  ${e.right}`;
  }

  protected open(e: Example): void {
    const queryParams: Record<string, string> = {};
    for (const key of ['input', 'left', 'right', 'mode', 'form', 'strategy'] as const) {
      if (e[key]) queryParams[key] = e[key]!;
    }
    this.router.navigate([TYPES[e.type].route], { queryParams });
  }
}
