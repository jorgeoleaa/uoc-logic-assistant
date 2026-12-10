import { Component, input } from '@angular/core';
import { Step } from '../api/api.models';

/** The trace of an operation: one collapsible item per step, with its rule or law. */
@Component({
  selector: 'app-steps-list',
  template: `
    @if (steps().length) {
      <details class="steps" [open]="open()">
        <summary>{{ title() }} ({{ steps().length }})</summary>
        <ol>
          @for (s of steps(); track $index) {
            <li>
              <span class="rule">{{ s.rule }}</span> {{ s.description }}
            </li>
          }
        </ol>
      </details>
    }
  `,
})
export class StepsList {
  readonly steps = input.required<readonly Step[]>();
  readonly title = input('Pasos');
  readonly open = input(false);
}
