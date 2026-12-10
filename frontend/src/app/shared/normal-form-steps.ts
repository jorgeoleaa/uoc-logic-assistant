import { Step } from '../api/api.models';

export interface LawStep {
  law: string;
  before: string;
  after: string;
}

export interface MethodStep {
  number: number;
  title: string;
  result: string;
  laws: LawStep[];
}

/**
 * Groups the trace of a normal form by the steps of the method. The engine lists the laws of a
 * step first and then the step ("Paso N") with its result.
 */
export function groupNormalFormSteps(steps: readonly Step[]): MethodStep[] {
  const groups: MethodStep[] = [];
  let laws: LawStep[] = [];
  for (const s of steps) {
    const phase = /^Paso (\d+)$/.exec(s.rule);
    if (phase) {
      const i = s.description.indexOf(': ');
      groups.push({
        number: Number(phase[1]),
        title: i < 0 ? s.description : s.description.slice(0, i),
        result: i < 0 ? '' : s.description.slice(i + 2),
        laws,
      });
      laws = [];
    } else {
      const i = s.description.indexOf(' = ');
      laws.push({
        law: s.rule,
        before: i < 0 ? s.description : s.description.slice(0, i),
        after: i < 0 ? '' : s.description.slice(i + 3),
      });
    }
  }
  return groups;
}
