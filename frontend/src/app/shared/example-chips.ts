import { Component, input, output } from '@angular/core';

export interface Example {
  text: string;
  note: string;
}

/** "Prueba con:" buttons that fill in the editor with an example. */
@Component({
  selector: 'app-example-chips',
  template: `
    <div class="try">
      <span>{{ label() }}</span>
      @for (e of examples(); track e.text) {
        <button
          type="button"
          class="chip"
          (click)="pick.emit(e.text)"
          [title]="e.note"
          [attr.aria-label]="e.text + ': ' + e.note"
        >
          {{ e.text }}
        </button>
      }
    </div>
  `,
})
export class ExampleChips {
  readonly examples = input.required<readonly Example[]>();
  readonly label = input('Prueba con:');
  readonly pick = output<string>();
}
