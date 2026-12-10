import { query } from '../shared/query';
import { Component, signal } from '@angular/core';
import { FormulaInput } from '../shared/formula-input';

@Component({
  selector: 'app-formulas-page',
  imports: [FormulaInput],
  template: `
    <h1>Editor de enunciados</h1>
    <p>
      Escribe un enunciado o un razonamiento con los botones o en ASCII (<kbd>~</kbd> ¬,
      <kbd>&amp;</kbd> ∧, <kbd>|</kbd> ∨, <kbd>-&gt;</kbd> →, <kbd>:.</kbd> ∴). La precedencia es la
      de la UOC: ¬, después ∧ y ∨ con la misma prioridad (de izquierda a derecha), y por último →,
      que también asocia por la izquierda.
    </p>
    <app-formula-input id="formula" label="Enunciado o razonamiento" [(value)]="text" />
  `,
})
export class FormulasPage {
  protected readonly text = signal(query('input', 'P ∧ Q ∨ R → S'));
}
