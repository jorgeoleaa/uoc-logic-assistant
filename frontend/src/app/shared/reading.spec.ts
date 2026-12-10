import { mainConnective, splitArgument } from './reading';

describe('mainConnective', () => {
  it('finds the connective outside every parenthesis', () => {
    expect(mainConnective('(K ∧ L) ∨ M')).toEqual({
      symbol: '∨',
      name: 'disyunción',
      parts: ['K ∧ L', 'M'],
    });
  });

  it('reads an implication grouped from the left', () => {
    expect(mainConnective('(K → L) → M')).toEqual({
      symbol: '→',
      name: 'implicación',
      parts: ['K → L', 'M'],
    });
  });

  it('a negation of a compound formula', () => {
    expect(mainConnective('¬(K ∧ L)')).toEqual({
      symbol: '¬',
      name: 'negación',
      parts: ['K ∧ L'],
    });
  });

  it('a binary connective wins over a leading negation', () => {
    expect(mainConnective('¬K ∧ L')?.symbol).toBe('∧');
  });

  it('an atom or a constant has no connective', () => {
    expect(mainConnective('K')).toBeNull();
    expect(mainConnective('■')).toBeNull();
  });
});

describe('splitArgument', () => {
  it('splits the premises and the conclusion at the top level only', () => {
    expect(splitArgument('K → L, (L ∨ M) ∧ N ∴ K → M')).toEqual({
      premises: ['K → L', '(L ∨ M) ∧ N'],
      conclusion: 'K → M',
    });
  });

  it('an argument without premises', () => {
    expect(splitArgument('∴ K ∨ ¬K')).toEqual({ premises: [], conclusion: 'K ∨ ¬K' });
  });
});
