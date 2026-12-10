import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { FormulasPage } from './formulas-page';
import { apiErrorInterceptor } from '../api/api-error.interceptor';
import { ParseResponse } from '../api/api.models';

const K_AND_L_OR_M: ParseResponse = {
  kind: 'formula',
  canonical: 'K ∧ L ∨ M',
  parenthesized: '(K ∧ L) ∨ M',
  atoms: ['K', 'L', 'M'],
  steps: [
    {
      rule: 'Prioridades',
      description:
        'Se lee (K ∧ L): ∧ y ∨ tienen la misma prioridad y se agrupan de izquierda a derecha',
    },
    {
      rule: 'Prioridades',
      description:
        'Se lee ((K ∧ L) ∨ M): ∧ y ∨ tienen la misma prioridad y se agrupan de izquierda a derecha',
    },
    {
      rule: 'Paréntesis innecesarios',
      description: 'Los paréntesis de las columnas 1 y 7 sobran: las prioridades ya agrupan así',
    },
  ],
};

describe('FormulasPage', () => {
  let fixture: ComponentFixture<FormulasPage>;
  let http: HttpTestingController;
  let el: HTMLElement;

  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([apiErrorInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    fixture = TestBed.createComponent(FormulasPage);
    http = TestBed.inject(HttpTestingController);
    el = fixture.nativeElement;
    fixture.detectChanges();
  });

  afterEach(() => vi.useRealTimers());

  function answer(body: object, status = 200): void {
    vi.advanceTimersByTime(400);
    const req = http.expectOne('/api/formulas/parse');
    if (status === 200) req.flush(body);
    else req.flush(body, { status, statusText: 'Error' });
    fixture.detectChanges();
  }

  it('says what the page is for', () => {
    expect(el.querySelector('.intro')!.textContent).toContain('bien escrito');
  });

  it('gives the verdict, the reading and the main connective', () => {
    answer(K_AND_L_OR_M);
    expect(el.querySelector('.verdict')!.textContent).toContain('Es un enunciado bien formado');
    expect(el.querySelector('.reading')!.textContent).toContain('(K ∧ L) ∨ M');
    expect(el.textContent).toContain('Es una disyunción');
  });

  it('lists the reading order and the redundant parentheses as in the module', () => {
    (fixture.componentInstance as unknown as { text: { set(t: string): void } }).text.set(
      '(K ∧ L) ∨ M',
    );
    fixture.detectChanges();
    answer(K_AND_L_OR_M);
    const order = [...el.querySelectorAll('.order li')].map((li) => li.textContent!.trim());
    expect(order).toHaveLength(2);
    expect(order[0]).toContain('(K ∧ L)');
    expect(el.querySelector('.redundant')!.textContent).toContain('columnas 1 y 7');
    const marks = [...el.querySelectorAll('.marked mark')].map((m) => m.textContent);
    expect(marks).toEqual(['(', ')']);
  });

  it('counts the atoms and the rows of the truth table', () => {
    answer(K_AND_L_OR_M);
    expect(el.querySelector('.atoms')!.textContent).toContain('K, L, M');
    expect(el.querySelector('.atoms')!.textContent).toContain('8 filas');
  });

  it('offers the next steps with the formula', () => {
    answer(K_AND_L_OR_M);
    const links = [...el.querySelectorAll('.next a')].map((a) => a.getAttribute('href'));
    expect(links.some((h) => h!.startsWith('/tablas?input='))).toBe(true);
    expect(links.some((h) => h!.startsWith('/formas-normales?input='))).toBe(true);
  });

  it('explains a syntax error', () => {
    answer(
      {
        code: 'UNEXPECTED_TOKEN',
        detail: 'Columna 5: se esperaba un enunciado',
        column: 5,
        explanation: 'Hay un símbolo donde no toca.',
      },
      400,
    );
    expect(el.querySelector('.verdict')!.textContent).toContain('No es un enunciado bien formado');
    expect(el.textContent).toContain('Hay un símbolo donde no toca.');
  });

  it('an example fills in the editor', () => {
    const example = [...el.querySelectorAll<HTMLButtonElement>('.try button')].find(
      (b) => b.textContent!.trim() === 'K ∨ L ∧ M',
    )!;
    example.click();
    fixture.detectChanges();
    expect((el.querySelector('#formula') as HTMLInputElement).value).toBe('K ∨ L ∧ M');
  });

  it('a server failure is not blamed on the formula', () => {
    answer({ title: 'Forbidden' }, 403);
    expect(el.querySelector('.verdict')).toBeNull();
    expect(el.querySelector('.service-error')!.textContent).toContain('403');
  });
});
