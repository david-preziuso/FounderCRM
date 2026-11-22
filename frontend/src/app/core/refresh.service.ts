import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class RefreshService {
  readonly tick = signal(0);
  bump() { this.tick.update(value => value + 1); }
}
