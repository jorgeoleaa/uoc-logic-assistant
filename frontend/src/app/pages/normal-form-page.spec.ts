import { NormalFormPage } from './normal-form-page';
import { answerParse, setupPage } from '../shared/test-support';

describe('NormalFormPage', () => {
  afterEach(() => vi.useRealTimers());

  it('says what the page is for and lists the method', () => {
    const { el } = setupPage(NormalFormPage);
    expect(el.querySelector('.intro')!.textContent).toContain('FNC');
    expect(el.querySelectorAll('.method li')).toHaveLength(5);
  });

  it('computes as soon as the formula is well written and shows each law in its step', () => {
    const { fixture, http, el } = setupPage(NormalFormPage);
    answerParse(fixture, http, { canonical: 'P → Q ∧ R' });
    const req = http.expectOne('/api/normal-form');
    expect(req.request.body).toEqual({ input: 'P → Q ∧ R', form: 'CNF' });
    req.flush({
      form: 'CNF',
      result: '(¬P ∨ Q) ∧ (¬P ∨ R)',
      clauses: ['¬P ∨ Q', '¬P ∨ R'],
      steps: [
        { rule: 'Implicación', description: 'P → Q ∧ R = ¬P ∨ Q ∧ R' },
        { rule: 'Paso 1', description: 'Eliminar las implicaciones: ¬P ∨ Q ∧ R' },
        { rule: 'Paso 2', description: 'Interiorizar las negaciones con De Morgan: ¬P ∨ Q ∧ R' },
      ],
    });
    fixture.detectChanges();

    expect(el.querySelector('.verdict')!.textContent).toContain('(¬P ∨ Q) ∧ (¬P ∨ R)');
    expect(el.querySelector('.clauses')!.textContent).toContain('¬P ∨ R');
    const groups = el.querySelectorAll('.nf-group');
    expect(groups).toHaveLength(2);
    expect(groups[0].querySelector('.law')!.textContent).toContain('Implicación');
    expect(groups[1].textContent).toContain('No cambia nada');
  });
});
