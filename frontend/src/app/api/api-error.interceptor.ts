import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';
import { ApiError } from './api.models';

/** Turns every HTTP failure into an {@link ApiError} with a Spanish message. */
export const apiErrorInterceptor: HttpInterceptorFn = (req, next) =>
  next(req).pipe(catchError((e: unknown) => throwError(() => toApiError(e))));

export function toApiError(e: unknown): ApiError {
  if (e instanceof HttpErrorResponse) {
    if (e.status === 0) {
      return {
        status: 0,
        code: 'NETWORK',
        detail: 'No se puede conectar con el servidor. Comprueba que la API está en marcha.',
      };
    }
    const body = (typeof e.error === 'object' && e.error ? e.error : {}) as Partial<ApiError> & {
      title?: string;
    };
    if (e.status >= 500 && !body.code) {
      return {
        status: e.status,
        code: 'HTTP_' + e.status,
        detail: `El servidor no ha podido responder (error ${e.status}). Inténtalo de nuevo en un momento.`,
      };
    }
    return {
      status: e.status,
      code: body.code ?? 'HTTP_' + e.status,
      detail: body.code
        ? (body.detail ?? 'Error ' + e.status)
        : `El servidor ha rechazado la petición (error ${e.status}).`,
      column: body.column,
      explanation: body.explanation,
    };
  }
  return { status: -1, code: 'UNKNOWN', detail: String(e) };
}
