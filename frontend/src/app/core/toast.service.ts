import { Injectable, signal } from '@angular/core';

export interface Toast { id: number; text: string; tone: 'ok' | 'err'; }

@Injectable({ providedIn: 'root' })
export class ToastService {
  readonly items = signal<Toast[]>([]);
  private next = 1;

  show(text: string, tone: 'ok' | 'err' = 'ok') {
    const toast = { id: this.next++, text, tone };
    this.items.update(items => [...items, toast]);
    setTimeout(() => this.dismiss(toast.id), 4200);
  }

  dismiss(id: number) {
    this.items.update(items => items.filter(item => item.id !== id));
  }
}
