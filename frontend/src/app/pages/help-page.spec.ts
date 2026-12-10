import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { HelpPage } from './help-page';

describe('HelpPage', () => {
  function render(): HTMLElement {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    const fixture = TestBed.createComponent(HelpPage);
    fixture.detectChanges();
    return fixture.nativeElement;
  }

  it('has a section for each part of the tool, reachable from the index', () => {
    const el = render();
    const ids = [
      'notacion',
      'enunciados',
      'tablas',
      'formas-normales',
      'resolucion',
      'deduccion',
      'pistas',
      'limites',
    ];
    for (const id of ids) {
      expect(el.querySelector('#' + id), id).not.toBeNull();
      expect(el.querySelector(`.toc a[href="/como-funciona#${id}"]`), id).not.toBeNull();
    }
  });

  it('teaches the UOC precedence with examples', () => {
    const el = render();
    expect(el.querySelector('#notacion')!.textContent).toContain('(P ∨ Q) ∧ R');
  });

  it('lists the nine basic rules, the derived rules and the seven deductive equivalences', () => {
    const el = render();
    expect(el.querySelectorAll('.basic-rules tbody tr')).toHaveLength(9);
    expect(el.querySelectorAll('.derived-rules tbody tr')).toHaveLength(5);
    expect(el.querySelectorAll('.equivalences li')).toHaveLength(7);
  });

  it('lists the laws of the normal forms', () => {
    expect(render().querySelectorAll('.laws tbody tr')).toHaveLength(11);
  });
});
