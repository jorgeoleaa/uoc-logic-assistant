import { Component, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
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
  template: `
    <h1>Ejemplos</h1>
    <p>
      Ejercicios originales para probar la herramienta sin teclear. Elige uno y se abrirá en su
      pantalla.
    </p>
    @for (group of groups(); track group.type) {
      <section>
        <h2>{{ group.label }}</h2>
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
