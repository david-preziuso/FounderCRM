import { Component, effect, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { messageOf } from '../../core/format';
import { Draft } from '../../core/models';
import { ToastService } from '../../core/toast.service';

@Component({
  selector: 'app-draft-dialog',
  standalone: true,
  imports: [FormsModule],
  template: `
    <h2>Draft follow-up</h2>
    @if (loading()) { <p>Writing from the conversation on file…</p> }
    @else if (draft()) {
      <label class="field">Subject<input [(ngModel)]="subject"></label>
      <label class="field" style="margin-top:10px">Message<textarea [(ngModel)]="body" rows="10"></textarea></label>
      <p class="meta" style="margin-top:8px">
        @if (draft()!.sendingAvailable) { Sending uses the connected Gmail account after you confirm. }
        @else { Demo mode can copy or save this draft. It will not send email. }
      </p>
      <div class="modal-actions">
        <button type="button" class="btn btn-ghost" (click)="closed.emit()">Close</button>
        <button type="button" class="btn btn-ghost" (click)="copy()">Copy</button>
        <button type="button" class="btn btn-ghost" (click)="save()">Save draft</button>
        <button type="button" class="btn btn-primary" [disabled]="!draft()!.sendingAvailable" (click)="send()">Send</button>
      </div>
    }
  `
})
export class DraftDialogComponent {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  prospectId = input.required<string>();
  closed = output<void>();
  saved = output<void>();
  loading = signal(true);
  draft = signal<Draft | null>(null);
  subject = '';
  body = '';

  constructor() {
    effect(() => {
      const id = this.prospectId();
      this.loading.set(true);
      this.api.draftEmail(id).subscribe({
        next: draft => {
          this.draft.set(draft);
          this.subject = draft.subject;
          this.body = draft.body;
          this.loading.set(false);
        },
        error: err => { this.loading.set(false); this.toast.show(messageOf(err), 'err'); this.closed.emit(); }
      });
    });
  }

  copy() {
    navigator.clipboard?.writeText(`Subject: ${this.subject}\n\n${this.body}`).then(
      () => this.toast.show('Draft copied.'),
      () => this.toast.show('Could not copy from this browser.', 'err')
    );
  }

  save() {
    this.api.saveDraft({ prospectId: this.prospectId(), subject: this.subject, body: this.body, confirm: false }).subscribe({
      next: result => { this.toast.show(result.message); this.saved.emit(); this.closed.emit(); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }

  send() {
    if (!confirm('Send this email through the connected Gmail account?')) return;
    this.api.sendEmail({ prospectId: this.prospectId(), subject: this.subject, body: this.body, confirm: true }).subscribe({
      next: result => { this.toast.show(result.message); this.saved.emit(); this.closed.emit(); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
}
