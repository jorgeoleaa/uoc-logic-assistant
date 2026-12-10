import { groupNormalFormSteps } from './normal-form-steps';

describe('groupNormalFormSteps', () => {
  it('puts each law under the step of the method it belongs to', () => {
    const groups = groupNormalFormSteps([
      { rule: 'Implicación', description: 'P → Q = ¬P ∨ Q' },
      { rule: 'Paso 1', description: 'Eliminar las implicaciones: ¬P ∨ Q' },
      { rule: 'Paso 2', description: 'Interiorizar las negaciones con De Morgan: ¬P ∨ Q' },
    ]);
    expect(groups).toEqual([
      {
        number: 1,
        title: 'Eliminar las implicaciones',
        result: '¬P ∨ Q',
        laws: [{ law: 'Implicación', before: 'P → Q', after: '¬P ∨ Q' }],
      },
      {
        number: 2,
        title: 'Interiorizar las negaciones con De Morgan',
        result: '¬P ∨ Q',
        laws: [],
      },
    ]);
  });
});
