import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { FormulaInput } from './formula-input';
import { apiErrorInterceptor } from '../api/api-error.interceptor';

describe('FormulaInput', () => {
  let fixture: ComponentFixture<FormulaInput>;
  let http: HttpTestingController;

  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([apiErrorInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    fixture = TestBed.createComponent(FormulaInput);
    fixture.componentRef.setInput('id', 'f');
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => vi.useRealTimers());

  function type(text: string): void {
    fixture.componentRef.setInput('value', text);
    fixture.detectChanges();
    vi.advanceTimersByTime(400);
  }

  it('has a labelled button for each symbol', () => {
    fixture.detectChanges();
    const labels = [...fixture.nativeElement.querySelectorAll('button.symbol')].map((b: Element) =>
      b.getAttribute('aria-label'),
    );
    expect(labels).toEqual([
      'Insertar negación',
      'Insertar conjunción',
      'Insertar disyunción',
      'Insertar implicación',
      'Insertar por tanto',
    ]);
  });

  it('hides ∴ when only a formula is allowed', () => {
    fixture.componentRef.setInput('allowArgument', false);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).not.toContain('∴');
  });

  it('inserts a symbol at the caret', () => {
    fixture.componentRef.setInput('value', 'PQ');
    fixture.detectChanges();
    const input: HTMLInputElement = fixture.nativeElement.querySelector('input');
    input.setSelectionRange(1, 1);
    (fixture.nativeElement.querySelectorAll('button.symbol')[1] as HTMLButtonElement).click();
    expect(fixture.componentInstance.value()).toBe('P ∧ Q');
  });

  it('marks the column of a syntax error', () => {
    type('P ∧ ∧ Q');
    http
      .expectOne('/api/formulas/parse')
      .flush(
        { code: 'UNEXPECTED_TOKEN', detail: 'Se esperaba un enunciado', column: 5 },
        { status: 400, statusText: 'Bad Request' },
      );
    fixture.detectChanges();
    const error = fixture.nativeElement.querySelector('.error');
    expect(error.textContent).toContain('Se esperaba un enunciado');
    expect(error.querySelector('.code').textContent).toContain('P ∧ ∧ Q\n    ^');
    expect(fixture.nativeElement.querySelector('input').getAttribute('aria-invalid')).toBe('true');
  });

  it('shows the parenthesized form on demand', () => {
    type('P ∧ Q ∨ R');
    http.expectOne('/api/formulas/parse').flush({
      kind: 'formula',
      canonical: 'P ∧ Q ∨ R',
      parenthesized: '((P ∧ Q) ∨ R)',
      atoms: ['P', 'Q', 'R'],
      steps: [],
    });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).not.toContain('((P ∧ Q) ∨ R)');
    (fixture.nativeElement.querySelector('button.link') as HTMLButtonElement).click();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('((P ∧ Q) ∨ R)');
  });
});
