/** Reading helpers over the fully parenthesized text the API returns, e.g. "(K ∧ L) ∨ M". */

export interface Connective {
  symbol: '¬' | '∧' | '∨' | '→';
  name: string;
  /** The operands, without their outer parentheses. */
  parts: string[];
}

const NAMES: Record<string, string> = {
  '¬': 'negación',
  '∧': 'conjunción',
  '∨': 'disyunción',
  '→': 'implicación',
};

/** The main connective: the binary one outside every parenthesis, else a leading ¬. */
export function mainConnective(text: string): Connective | null {
  const t = text.trim();
  const top = topLevel(t, [' ∧ ', ' ∨ ', ' → ']);
  if (top) {
    const symbol = top.separator.trim() as Connective['symbol'];
    return { symbol, name: NAMES[symbol], parts: top.parts.map(unwrap) };
  }
  if (t.startsWith('¬')) {
    return { symbol: '¬', name: NAMES['¬'], parts: [unwrap(t.slice(1))] };
  }
  return null;
}

/** Premises and conclusion of a parenthesized argument "A, B ∴ C". */
export function splitArgument(text: string): { premises: string[]; conclusion: string } {
  const i = text.indexOf('∴');
  const before = text.slice(0, i).trim();
  const premises = before ? (topLevel(before, [', '])?.parts ?? [before]) : [];
  return { premises: premises.map((p) => p.trim()), conclusion: text.slice(i + 1).trim() };
}

function topLevel(
  text: string,
  separators: string[],
): { separator: string; parts: string[] } | null {
  for (const separator of separators) {
    const parts: string[] = [];
    let depth = 0;
    let start = 0;
    for (let i = 0; i < text.length; i++) {
      const c = text[i];
      if (c === '(') depth++;
      else if (c === ')') depth--;
      else if (depth === 0 && text.startsWith(separator, i)) {
        parts.push(text.slice(start, i));
        start = i + separator.length;
        i = start - 1;
      }
    }
    if (parts.length) {
      parts.push(text.slice(start));
      return { separator, parts };
    }
  }
  return null;
}

function unwrap(text: string): string {
  const t = text.trim();
  if (!t.startsWith('(') || !t.endsWith(')')) return t;
  let depth = 0;
  for (let i = 0; i < t.length; i++) {
    if (t[i] === '(') depth++;
    else if (t[i] === ')') depth--;
    if (depth === 0 && i < t.length - 1) return t;
  }
  return t.slice(1, -1);
}
