import { Component, inject } from '@angular/core';
import { ToastService } from '../core/toast.service';

@Component({
  selector: 'app-toasts',
  standalone: true,
  template: `
    <div class="toasts" aria-live="polite">
      @for (toast of toasts.items(); track toast.id) {
        <div class="toast" [class.err]="toast.tone === 'err'" role="status">{{ toast.text }}</div>
      }
    </div>
  `
})
export class ToastHostComponent {
  toasts = inject(ToastService);
}
