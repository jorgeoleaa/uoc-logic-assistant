import { inject } from '@angular/core';
import { ActivatedRoute } from '@angular/router';

/** A query parameter of the current route (the examples page opens screens with them). */
export function query(name: string, fallback: string): string {
  return inject(ActivatedRoute).snapshot.queryParamMap.get(name) ?? fallback;
}
