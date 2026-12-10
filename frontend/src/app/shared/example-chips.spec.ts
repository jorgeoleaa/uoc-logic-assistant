import { TestBed } from '@angular/core/testing';
import { ExampleChips } from './example-chips';

describe('ExampleChips', () => {
  it('shows each example and emits the one picked', () => {
    const fixture = TestBed.createComponent(ExampleChips);
    fixture.componentRef.setInput('examples', [
      { text: 'K ∨ ¬K', note: 'tautología' },
      { text: 'K ∧ ¬K', note: 'antinomia' },
    ]);
    fixture.detectChanges();
    const picked: string[] = [];
    fixture.componentInstance.pick.subscribe((t) => picked.push(t));

    const buttons = fixture.nativeElement.querySelectorAll('.try button');
    expect(buttons).toHaveLength(2);
    expect(buttons[1].getAttribute('aria-label')).toBe('K ∧ ¬K: antinomia');
    (buttons[1] as HTMLButtonElement).click();
    expect(picked).toEqual(['K ∧ ¬K']);
  });
});
