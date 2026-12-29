import { Injectable, signal } from '@angular/core';

export const OPERATORS = [
  { key: 'vodafone', name: 'Vodafone' },
  { key: 'orange', name: 'Orange' },
  { key: 'etisalat', name: 'Etisalat' },
] as const;

export type OperatorKey = (typeof OPERATORS)[number]['key'];

const STORAGE_KEY = 'mnp.operator';

@Injectable({ providedIn: 'root' })
export class OperatorService {
  readonly all = OPERATORS;

  private readonly selected = signal<OperatorKey>(storedOperator());

  readonly current = this.selected.asReadonly();

  select(key: OperatorKey): void {
    this.selected.set(key);
    localStorage.setItem(STORAGE_KEY, key);
  }

  nameOf(key: string): string {
    return OPERATORS.find((operator) => operator.key === key)?.name ?? key;
  }
}

function storedOperator(): OperatorKey {
  const stored = localStorage.getItem(STORAGE_KEY);
  return OPERATORS.find((operator) => operator.key === stored)?.key ?? OPERATORS[0].key;
}
