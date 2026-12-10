import { TestBed } from '@angular/core/testing';
import { TruthTableView } from './truth-table-view';
import { TruthTableResponse } from '../api/api.models';

const ARGUMENT: TruthTableResponse = {
  atoms: ['P', 'Q'],
  columns: ['P → Q', '¬P', 'Q'],
  rows: [
    { atoms: ['V', 'V'], values: ['V', 'F', 'V'] },
    { atoms: ['V', 'F'], values: ['F', 'F', 'F'] },
    { atoms: ['F', 'V'], values: ['V', 'V', 'V'] },
    { atoms: ['F', 'F'], values: ['V', 'V', 'F'] },
  ],
  valid: false,
  premiseColumns: [0],
  conclusionColumn: 2,
  counterexamples: ['P=F, Q=F'],
  counterexampleRows: [3],
};

describe('TruthTableView', () => {
  function render(table: TruthTableResponse) {
    const fixture = TestBed.createComponent(TruthTableView);
    fixture.componentRef.setInput('table', table);
    fixture.detectChanges();
    return fixture;
  }

  function headers(el: HTMLElement): string[] {
    return [...el.querySelectorAll('th')].map((th) => th.textContent!.trim());
  }

  it('shows the atoms and the premise and conclusion columns, hiding the intermediate ones', () => {
    const el = render(ARGUMENT).nativeElement as HTMLElement;
    expect(headers(el)).toEqual(['P', 'Q', 'P → Q', 'Q']);
  });

  it('expands the intermediate columns on demand', () => {
    const fixture = render(ARGUMENT);
    (fixture.nativeElement.querySelector('input[type=checkbox]') as HTMLInputElement).click();
    fixture.detectChanges();
    expect(headers(fixture.nativeElement)).toEqual(['P', 'Q', 'P → Q', '¬P', 'Q']);
  });

  it('highlights the counterexample rows', () => {
    const rows = render(ARGUMENT).nativeElement.querySelectorAll('tbody tr');
    expect([...rows].map((r) => (r as Element).classList.contains('counterexample'))).toEqual([
      false,
      false,
      false,
      true,
    ]);
  });

  it('for a single formula, the key column is the whole formula', () => {
    const el = render({
      atoms: ['P'],
      columns: ['¬P', 'P ∨ ¬P'],
      rows: [
        { atoms: ['V'], values: ['F', 'V'] },
        { atoms: ['F'], values: ['V', 'V'] },
      ],
      classification: 'tautology',
    }).nativeElement as HTMLElement;
    expect(headers(el)).toEqual(['P', 'P ∨ ¬P']);
  });
});
