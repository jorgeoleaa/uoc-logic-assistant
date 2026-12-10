import { TruthTablePage } from './truth-table-page';
import { answerParse, button, setupPage } from '../shared/test-support';

describe('TruthTablePage', () => {
  afterEach(() => vi.useRealTimers());

  it('says what the page is for', () => {
    const { el } = setupPage(TruthTablePage);
    expect(el.querySelector('.intro')!.textContent).toContain('tautología');
  });

  it('computes the table as soon as the argument is well written', () => {
    const { fixture, http, el } = setupPage(TruthTablePage);
    answerParse(fixture, http, { kind: 'argument', canonical: 'K → L, L ∴ K' });
    http.expectOne('/api/truth-table').flush({
      atoms: ['K', 'L'],
      columns: ['K → L', 'L', 'K'],
      rows: [
        { atoms: ['V', 'V'], values: ['V', 'V', 'V'] },
        { atoms: ['V', 'F'], values: ['F', 'F', 'V'] },
        { atoms: ['F', 'V'], values: ['V', 'V', 'F'] },
        { atoms: ['F', 'F'], values: ['V', 'F', 'F'] },
      ],
      valid: false,
      premiseColumns: [0, 1],
      conclusionColumn: 2,
      counterexamples: ['K=F, L=V'],
      counterexampleRows: [2],
      inconsistentPremises: false,
      steps: [],
    });
    fixture.detectChanges();

    const verdict = el.querySelector('.verdict')!.textContent!;
    expect(verdict).toContain('no es válido');
    expect(verdict).toContain('1 contraejemplo');
    expect(el.querySelector('tr.counterexample')).not.toBeNull();
    expect(el.querySelector('.how-to-read')).not.toBeNull();
  });

  it('explains a contingent formula with its count of V and F', () => {
    const { fixture, http, el } = setupPage(TruthTablePage);
    answerParse(fixture, http, { kind: 'formula', canonical: 'K → L' });
    http.expectOne('/api/truth-table').flush({
      atoms: ['K', 'L'],
      columns: ['K → L'],
      rows: [
        { atoms: ['V', 'V'], values: ['V'] },
        { atoms: ['V', 'F'], values: ['F'] },
        { atoms: ['F', 'V'], values: ['V'] },
        { atoms: ['F', 'F'], values: ['V'] },
      ],
      classification: 'contingent',
      steps: [],
    });
    fixture.detectChanges();
    expect(el.querySelector('.verdict')!.textContent).toContain('V en 3 filas y F en 1');
  });

  it('compares two formulas row by row and marks where they differ', () => {
    const { fixture, http, el } = setupPage(TruthTablePage);
    answerParse(fixture, http);
    http.match('/api/truth-table');
    button(el, 'Comparar').click();
    http.expectOne('/api/equivalence').flush({
      equivalent: false,
      distinguishing: 'K=V, L=F',
      table: {
        atoms: ['K', 'L'],
        columns: [],
        rows: [
          { atoms: ['V', 'V'], values: [] },
          { atoms: ['V', 'F'], values: [] },
          { atoms: ['F', 'V'], values: [] },
          { atoms: ['F', 'F'], values: [] },
        ],
      },
      leftValues: ['V', 'F', 'V', 'V'],
      rightValues: ['V', 'V', 'V', 'V'],
      steps: [],
    });
    fixture.detectChanges();
    const rows = [...el.querySelectorAll('.comparison tbody tr')];
    expect(rows).toHaveLength(4);
    expect(rows.map((r) => r.classList.contains('differs'))).toEqual([false, true, false, false]);
    expect(el.querySelector('.equivalence-verdict')!.textContent).toContain('No son equivalentes');
  });
});
