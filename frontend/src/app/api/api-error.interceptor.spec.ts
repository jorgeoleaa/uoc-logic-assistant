import { HttpErrorResponse } from '@angular/common/http';
import { toApiError } from './api-error.interceptor';

describe('toApiError', () => {
  it('keeps the code, detail and column of a problem detail', () => {
    const e = new HttpErrorResponse({
      status: 400,
      error: { code: 'UNEXPECTED_TOKEN', detail: 'Se esperaba un enunciado', column: 4 },
    });
    expect(toApiError(e)).toEqual({
      status: 400,
      code: 'UNEXPECTED_TOKEN',
      detail: 'Se esperaba un enunciado',
      column: 4,
    });
  });

  it('explains a network failure in Spanish', () => {
    const e = new HttpErrorResponse({ status: 0 });
    expect(toApiError(e).code).toBe('NETWORK');
    expect(toApiError(e).detail).toContain('servidor');
  });

  it('falls back to the status when the body is not a problem detail', () => {
    const e = new HttpErrorResponse({ status: 503, error: 'down' });
    expect(toApiError(e)).toMatchObject({ status: 503, code: 'HTTP_503' });
  });

  it('a rejection without a problem detail is explained in Spanish', () => {
    const e = new HttpErrorResponse({ status: 403, error: { title: 'Forbidden' } });
    expect(toApiError(e).detail).toBe('El servidor ha rechazado la petición (error 403).');
  });

  it('explains a server failure without a problem detail in Spanish', () => {
    const e = new HttpErrorResponse({ status: 500, error: 'Error occurred while trying to proxy' });
    expect(toApiError(e).detail).toBe(
      'El servidor no ha podido responder (error 500). Inténtalo de nuevo en un momento.',
    );
  });
});
