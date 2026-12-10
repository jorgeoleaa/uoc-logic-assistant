import { Component, input } from '@angular/core';
import { ApiError } from '../api/api.models';

@Component({
  selector: 'app-error-message',
  template: `
    @if (error(); as e) {
      <p class="error" role="alert">{{ e.detail }}</p>
    }
  `,
})
export class ErrorMessage {
  readonly error = input<ApiError | null>(null);
}
