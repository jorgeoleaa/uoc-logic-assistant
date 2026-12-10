import { TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { DeductionPage } from './deduction-page';
import { apiErrorInterceptor } from '../api/api-error.interceptor';

describe('DeductionPage', () => {
  function setup() {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([apiErrorInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    const fixture = TestBed.createComponent(DeductionPage);
    fixture.detectChanges();
    return { fixture, http: TestBed.inject(HttpTestingController) };
  }

  function click(el: HTMLElement, text: string): void {
    const button = [...el.querySelectorAll('button')].find((b) => b.textContent!.trim() === text);
    button!.click();
  }

  it('adds hint lines with their level and sends the proof in the API format', () => {
    const { fixture, http } = setup();
    const page = fixture.componentInstance as unknown as {
      addFromHint(line: string): void;
      proof(): string;
    };
    page.addFromHint('1  P → Q  P');
    page.addFromHint('2  | P  H');
    page.addFromHint('3  | Q  E→ 1, 2');
    fixture.detectChanges();

    expect(page.proof()).toBe('1  P → Q  P\n2  | P  H\n3  | Q  E→ 1, 2');
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelectorAll('table.proof tbody tr')).toHaveLength(3);

    click(el, 'Comprobar');
    const req = http.expectOne('/api/natural-deduction/check');
    expect(req.request.body).toEqual({
      input: 'P → Q, ¬Q ∴ ¬P',
      proof: '1  P → Q  P\n2  | P  H\n3  | Q  E→ 1, 2',
      mode: 'basic',
    });
  });

  it('shows the verdict of each line', () => {
    const { fixture, http } = setup();
    const el = fixture.nativeElement as HTMLElement;
    (fixture.componentInstance as unknown as { addFromHint(l: string): void }).addFromHint(
      '1  ¬Q  P',
    );
    fixture.detectChanges();
    click(el, 'Comprobar');
    http.expectOne('/api/natural-deduction/check').flush({
      valid: false,
      lines: [
        {
          number: 1,
          correct: false,
          errors: [{ code: 'RULE_NOT_APPLICABLE', message: 'No es una premisa', explanation: '' }],
        },
      ],
      errors: [{ code: 'CONCLUSION_NOT_REACHED', message: 'No se llega a ¬P', explanation: '' }],
    });
    fixture.detectChanges();

    expect(el.querySelector('table.proof tbody tr')!.classList).toContain('bad');
    expect(el.textContent).toContain('No es una premisa');
    expect(el.textContent).toContain('La demostración no es correcta.');
  });

  it('changes the subproof level with the arrow buttons', () => {
    const { fixture } = setup();
    const el = fixture.nativeElement as HTMLElement;
    click(el, 'Añadir línea');
    fixture.detectChanges();
    (el.querySelector('[aria-label="Añadir sangría a la línea 1"]') as HTMLButtonElement).click();
    fixture.detectChanges();
    expect(el.querySelector('.bars')!.textContent).toBe('|');
  });

  it('says what to do when the proof is empty', () => {
    const { fixture } = setup();
    expect((fixture.nativeElement as HTMLElement).querySelector('.empty')!.textContent).toContain(
      'Añadir línea',
    );
  });

  it('says what the page is for', () => {
    const { fixture } = setup();
    expect((fixture.nativeElement as HTMLElement).querySelector('.intro')!.textContent).toContain(
      'línea a línea',
    );
  });

  it('starts the proof with one line per premise', () => {
    const { fixture } = setup();
    const el = fixture.nativeElement as HTMLElement;
    click(el, 'Empezar con las premisas');
    fixture.detectChanges();
    const page = fixture.componentInstance as unknown as { proof(): string };
    expect(page.proof()).toBe('1  P → Q  P\n2  ¬Q  P');
  });
});
