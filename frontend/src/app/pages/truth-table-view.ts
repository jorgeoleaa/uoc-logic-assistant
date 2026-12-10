import { Component, computed, input, signal } from '@angular/core';
import { TruthTableResponse } from '../api/api.models';

/** A truth table in the UOC format, with the intermediate columns on demand. */
@Component({
  selector: 'app-truth-table-view',
  template: `
    @if (hasIntermediate()) {
      <label class="inline">
        <input type="checkbox" [checked]="showAll()" (change)="showAll.set(!showAll())" />
        Ver las columnas intermedias
      </label>
    }
    <div class="table-wrap">
      <table class="truth-table">
        <caption>
          {{
            caption()
          }}
        </caption>
        <thead>
          <tr>
            @for (a of table().atoms; track a) {
              <th scope="col" class="atom">{{ a }}</th>
            }
            @for (c of shown(); track c.index) {
              <th scope="col" [class.key]="c.key">{{ c.label }}</th>
            }
          </tr>
        </thead>
        <tbody>
          @for (row of table().rows; track $index; let i = $index) {
            <tr [class.counterexample]="isCounterexample(i)">
              @for (v of row.atoms; track $index) {
                <td class="atom">{{ v }}</td>
              }
              @for (c of shown(); track c.index) {
                <td [class.key]="c.key" [class.false]="row.values[c.index] === 'F'">
                  {{ row.values[c.index] }}
                </td>
              }
            </tr>
          }
        </tbody>
      </table>
    </div>
  `,
})
export class TruthTableView {
  readonly table = input.required<TruthTableResponse>();
  readonly caption = input('Tabla de verdad');
  protected readonly showAll = signal(false);

  private readonly keyColumns = computed(() => {
    const t = this.table();
    if (t.premiseColumns) {
      return new Set([...t.premiseColumns, t.conclusionColumn!]);
    }
    return new Set([t.columns.length - 1]);
  });

  protected readonly hasIntermediate = computed(
    () => this.table().columns.length > this.keyColumns().size,
  );

  protected readonly shown = computed(() =>
    this.table()
      .columns.map((label, index) => ({ label, index, key: this.keyColumns().has(index) }))
      .filter((c) => this.showAll() || c.key),
  );

  protected isCounterexample(row: number): boolean {
    return this.table().counterexampleRows?.includes(row) ?? false;
  }
}
