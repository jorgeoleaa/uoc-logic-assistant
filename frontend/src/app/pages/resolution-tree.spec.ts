import { TestBed } from '@angular/core/testing';
import { ResolutionTree } from './resolution-tree';
import { DerivationLine } from '../api/api.models';

const DERIVATION: DerivationLine[] = [
  { number: 1, clause: '¬P ∨ Q', origin: 'S' },
  { number: 2, clause: 'P', origin: 'S' },
  { number: 3, clause: '¬Q', origin: 'S' },
  { number: 4, clause: 'Q', origin: 'R 1, 2', trunk: 1, lateral: 2 },
  { number: 5, clause: '□', origin: 'R 4, 3', trunk: 4, lateral: 3 },
];

describe('ResolutionTree', () => {
  function render(derivation: DerivationLine[], linear = false) {
    const fixture = TestBed.createComponent(ResolutionTree);
    fixture.componentRef.setInput('derivation', derivation);
    fixture.componentRef.setInput('linear', linear);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('puts □ at the bottom, below its parents', () => {
    const el = render(DERIVATION);
    const root = el.querySelector('[role=tree] > [role=treeitem]')!;
    expect(root.getAttribute('aria-label')).toBe('Línea 5, □, resultado');
    expect(root.lastElementChild!.textContent).toContain('□');
    expect(root.querySelectorAll('[role=treeitem]')).toHaveLength(4);
  });

  it('marks trunk and lateral clauses in linear resolution', () => {
    const el = render(DERIVATION, true);
    expect(el.querySelectorAll('.clause.lateral')).toHaveLength(2);
    expect(el.querySelector('.clause.trunk')!.textContent).toContain('Q');
  });

  it('draws nothing when □ was not reached', () => {
    expect(render(DERIVATION.slice(0, 4)).querySelector('[role=tree]')).toBeNull();
  });
});
