import { signal } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiError } from './api.models';

/** Loading, result and error of one request, as signals. */
export class RequestState<T> {
  readonly loading = signal(false);
  readonly value = signal<T | null>(null);
  readonly error = signal<ApiError | null>(null);

  run(request: Observable<T>): void {
    this.loading.set(true);
    this.error.set(null);
    request.subscribe({
      next: (v) => {
        this.value.set(v);
        this.loading.set(false);
      },
      error: (e: ApiError) => {
        this.value.set(null);
        this.error.set(e);
        this.loading.set(false);
      },
    });
  }
}
