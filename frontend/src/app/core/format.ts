import { HttpErrorResponse } from '@angular/common/http';

export function money(cents?: number | null): string {
  return new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD', maximumFractionDigits: 0 }).format((cents ?? 0) / 100);
}

export function when(value?: string | null): string {
  if (!value) return 'No date';
  return new Intl.DateTimeFormat('en-US', { month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' }).format(new Date(value));
}

export function day(value?: string | null): string {
  if (!value) return 'No date';
  return new Intl.DateTimeFormat('en-US', { weekday: 'short', month: 'short', day: 'numeric' }).format(new Date(value));
}

export function messageOf(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    return error.error?.error?.message || 'Something went wrong. Try again.';
  }
  return 'Something went wrong. Try again.';
}

export function blankToNull(value: string | null | undefined): string | null {
  const trimmed = value?.trim();
  return trimmed ? trimmed : null;
}

export function fullName(person: { firstName: string; lastName: string }): string {
  return `${person.firstName} ${person.lastName}`.trim();
}
