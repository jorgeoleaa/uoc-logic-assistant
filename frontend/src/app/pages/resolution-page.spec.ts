import { ResolutionPage } from './resolution-page';
import { answerParse, button, setupPage } from '../shared/test-support';

const RESULT = {
  strategy: 'general',
  clauses: ['¬K ∨ L', 'K', '¬L'],
  supportSet: ['¬L'],
  valid: true,
  inconsistentPremises: false,
  derivation: [
    { number: 1, clause: '¬K ∨ L', origin: 'S' },
    { number: 2, clause: 'K', origin: 'S' },
    { number: 3, clause: '¬L', origin: 'S' },
    { number: 4, clause: 'L', origin: 'R 1, 2', trunk: 1, lateral: 2 },
    { number: 5, clause: '□', origin: 'R 4, 3', trunk: 4, lateral: 3 },
  ],
  text: '',
  revokedDecisions: [],
  steps: [],
};

describe('ResolutionPage', () => {
  afterEach(() => vi.useRealTimers());

  it('explains the method and each strategy', () => {
    const { el } = setupPage(ResolutionPage);
    expect(el.querySelector('.intro')!.textContent).toContain('□');
    expect(el.querySelectorAll('.strategy-help')).toHaveLength(3);
  });

  it('solves as soon as the argument is well written and tells where each clause comes from', () => {
    const { fixture, http, el } = setupPage(ResolutionPage);
    answerParse(fixture, http, { kind: 'argument', canonical: 'K → L, K ∴ L' });
    http.expectOne('/api/resolution').flush(RESULT);
    fixture.detectChanges();

    expect(el.querySelector('.verdict')!.textContent).toContain('es válido');
    const clauses = [...el.querySelectorAll('.clause-set li')];
    expect(clauses).toHaveLength(3);
    expect(clauses[2].textContent).toContain('negación de la conclusión');
    expect(clauses[0].textContent).toContain('premisas');
  });

  it('starts the student resolution with the clauses of S', () => {
    const { fixture, http, el } = setupPage(ResolutionPage);
    answerParse(fixture, http, { kind: 'argument', canonical: 'K → L, K ∴ L' });
    http.expectOne('/api/resolution').flush(RESULT);
    fixture.detectChanges();
    button(el, 'Empezar con las cláusulas de S').click();
    fixture.detectChanges();
    expect((el.querySelector('#res-text') as HTMLTextAreaElement).value).toBe(
      '1  ¬K ∨ L  S\n2  K  S\n3  ¬L  S',
    );
  });
});
