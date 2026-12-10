import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { Type } from '@angular/core';
import { apiErrorInterceptor } from '../api/api-error.interceptor';
import { ParseResponse } from '../api/api.models';

/** A page with a fake HTTP backend and fake timers (the editors validate after 300 ms). */
export function setupPage<T>(component: Type<T>): {
  fixture: ComponentFixture<T>;
  http: HttpTestingController;
  el: HTMLElement;
} {
  vi.useFakeTimers();
  TestBed.configureTestingModule({
    providers: [
      provideRouter([]),
      provideHttpClient(withInterceptors([apiErrorInterceptor])),
      provideHttpClientTesting(),
    ],
  });
  const fixture = TestBed.createComponent(component);
  fixture.detectChanges();
  return { fixture, http: TestBed.inject(HttpTestingController), el: fixture.nativeElement };
}

/** Lets the editors validate and answers the main editor's parse request. */
export function answerParse(
  fixture: ComponentFixture<unknown>,
  http: HttpTestingController,
  response: Partial<ParseResponse> = {},
): void {
  vi.advanceTimersByTime(400);
  // The first editor of the page is the main one (some pages have more).
  const [main] = http.match('/api/formulas/parse');
  if (!main) throw new Error('No parse request');
  main.flush({
    kind: 'formula',
    canonical: '',
    parenthesized: '',
    atoms: [],
    steps: [],
    ...response,
  });
  fixture.detectChanges();
}

export function button(el: HTMLElement, text: string): HTMLButtonElement {
  const b = [...el.querySelectorAll('button')].find((x) => x.textContent!.trim() === text);
  if (!b) throw new Error('No button "' + text + '"');
  return b;
}
