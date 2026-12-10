import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_BASE } from './api-base';
import {
  CheckResponse,
  EquivalenceResponse,
  Example,
  HintRequest,
  HintResponse,
  Mode,
  NormalFormResponse,
  NormalFormType,
  ParseResponse,
  ResolutionResponse,
  Strategy,
  TruthTableResponse,
} from './api.models';

abstract class ApiService {
  protected readonly http = inject(HttpClient);
  protected readonly base = inject(API_BASE);

  protected post<T>(path: string, body: unknown): Observable<T> {
    return this.http.post<T>(this.base + path, body);
  }
}

@Injectable({ providedIn: 'root' })
export class FormulaService extends ApiService {
  parse(input: string): Observable<ParseResponse> {
    return this.post('/api/formulas/parse', { input });
  }
}

@Injectable({ providedIn: 'root' })
export class TruthTableService extends ApiService {
  table(input: string): Observable<TruthTableResponse> {
    return this.post('/api/truth-table', { input });
  }

  equivalence(left: string, right: string): Observable<EquivalenceResponse> {
    return this.post('/api/equivalence', { left, right });
  }
}

@Injectable({ providedIn: 'root' })
export class NormalFormService extends ApiService {
  normalForm(input: string, form: NormalFormType): Observable<NormalFormResponse> {
    return this.post('/api/normal-form', { input, form });
  }
}

@Injectable({ providedIn: 'root' })
export class ResolutionService extends ApiService {
  resolve(input: string, strategy: Strategy, simplify: boolean): Observable<ResolutionResponse> {
    return this.post('/api/resolution', { input, strategy, simplify });
  }

  check(input: string, text: string, linear: boolean): Observable<CheckResponse> {
    return this.post('/api/resolution/check', { input, text, linear });
  }
}

@Injectable({ providedIn: 'root' })
export class DeductionService extends ApiService {
  check(input: string, proof: string, mode: Mode): Observable<CheckResponse> {
    return this.post('/api/natural-deduction/check', { input, proof, mode });
  }
}

@Injectable({ providedIn: 'root' })
export class HintService extends ApiService {
  hint(request: HintRequest): Observable<HintResponse> {
    return this.post('/api/hints', request);
  }
}

@Injectable({ providedIn: 'root' })
export class ExampleService {
  private readonly http = inject(HttpClient);

  /** The original exercises of bank/public (frontend/scripts/examples.py). */
  examples(): Observable<Example[]> {
    return this.http.get<Example[]>('examples.json');
  }
}
