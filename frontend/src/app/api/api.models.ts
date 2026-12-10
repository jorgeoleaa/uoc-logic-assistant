/** DTOs of logic-api (see the OpenAPI description at /v3/api-docs). */

export interface Step {
  rule: string;
  description: string;
}

export interface ExerciseError {
  code: string;
  message: string;
  explanation: string;
}

export interface ParseResponse {
  kind: 'formula' | 'argument';
  canonical: string;
  parenthesized: string;
  atoms: string[];
  steps: Step[];
}

export interface TruthTableRow {
  atoms: string[];
  values: string[];
}

export interface TruthTableResponse {
  atoms: string[];
  columns: string[];
  rows: TruthTableRow[];
  classification?: 'tautology' | 'antinomy' | 'contingent';
  valid?: boolean;
  premiseColumns?: number[];
  conclusionColumn?: number;
  counterexamples?: string[];
  counterexampleRows?: number[];
  inconsistentPremises?: boolean;
  steps?: Step[];
}

export interface EquivalenceResponse {
  equivalent: boolean;
  distinguishing?: string;
  table: TruthTableResponse;
  leftValues: string[];
  rightValues: string[];
  steps: Step[];
}

export type NormalFormType = 'CNF' | 'DNF';

export interface NormalFormResponse {
  form: NormalFormType;
  result: string;
  clauses: string[];
  steps: Step[];
}

export type Strategy = 'general' | 'linear' | 'support-set';

export interface DerivationLine {
  number: number;
  clause: string;
  origin: string;
  trunk?: number;
  lateral?: number;
}

export interface ResolutionResponse {
  strategy: Strategy;
  clauses: string[];
  supportSet: string[];
  valid: boolean;
  inconsistentPremises: boolean;
  derivation: DerivationLine[];
  text: string;
  revokedDecisions: Step[];
  steps: Step[];
}

export interface LineVerdict {
  number: number;
  level?: number;
  formula?: string;
  rule?: string;
  correct: boolean;
  errors: ExerciseError[];
}

export interface CheckResponse {
  valid: boolean;
  lines: LineVerdict[];
  errors: ExerciseError[];
  steps?: Step[];
}

export type Mode = 'basic' | 'full';

export type HintType = 'normal-form' | 'resolution' | 'natural-deduction';

export interface HintRequest {
  type: HintType;
  input: string;
  state?: string;
  level: 1 | 2 | 3;
  form?: NormalFormType;
  strategy?: Strategy;
  mode?: Mode;
}

export interface HintResponse {
  level: number;
  text: string;
  line?: string;
}

export interface Example {
  id: string;
  type: string;
  input?: string;
  left?: string;
  right?: string;
  mode?: Mode;
  form?: string;
  strategy?: Strategy;
}

/** An RFC 9457 problem detail from the API, or a network failure. */
export interface ApiError {
  status: number;
  code: string;
  detail: string;
  column?: number;
  /** What the error means, for the student. */
  explanation?: string;
}
