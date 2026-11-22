import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { messageOf, when } from '../../core/format';
import { Connection, EmailMessage, EmailThread, Insight, ProspectDetail, SyncResult } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { DraftDialogComponent } from './draft-dialog.component';

@Component({
  standalone: true,
  imports: [DraftDialogComponent, RouterLink],
  template: `
    <header class="page-head">
      <div><h1>Inbox</h1><p class="lede">{{ connection()?.provider === 'MOCK' ? 'Demo mailbox. Nothing here is delivered outside FounderCRM.' : (connection()?.status || 'Mailbox') }}</p></div>
      <div class="row-actions"><button class="btn btn-ghost context-toggle" (click)="contextOpen.set(!contextOpen())">Relationship</button><button class="btn btn-ghost" (click)="sync()">Sync</button></div>
    </header>
    @if (syncMessage()) { <p class="meta" style="margin-bottom:8px">{{ syncMessage() }}</p> }
    <div class="inbox-3">
      <div class="thread-list">
        @for (thread of threads(); track thread.id) {
          <button class="thread" [class.active]="selectedId() === thread.id" (click)="open(thread.id)">
            <strong>{{ thread.prospectName || 'Unmatched' }}</strong>@if (thread.unanswered) { <span class="badge waiting">Waiting</span> }
            <div>{{ thread.subject }}</div>
            <div class="meta">{{ thread.companyName || 'No company' }} · {{ when(thread.lastMessageAt) }}</div>
            @if (thread.snippet) { <div class="meta">{{ thread.snippet }}</div> }
          </button>
        } @empty { <div class="empty"><strong>No conversations yet.</strong> Threads appear when a message is linked to a contact.</div> }
      </div>
      <section>
        @if (messages().length) {
          <div class="section-title" style="padding:10px 12px 0"><h2>{{ current()?.subject }}</h2>@if (current()?.prospectId) { <button class="btn btn-primary btn-small" (click)="draft.set(current()!.prospectId!)">Draft reply</button> }</div>
          @for (message of messages(); track message.id) {
            <article class="message" [class.inbound]="message.direction === 'INBOUND'">
              <div class="who">{{ message.fromName || message.fromEmail }}</div>
              <div class="meta">{{ message.direction }} · {{ message.deliveryState }} · {{ when(message.sentAt) }}</div>
              <p class="pre">{{ message.body }}</p>
            </article>
          }
        } @else { <div class="empty">Select a conversation. These are stored records, not a live personal inbox.</div> }
      </section>
      <aside class="context" [class.show]="contextOpen()">
        @if (current()?.prospectId) {
          <div style="padding:12px">
            @if (person(); as profile) {
              <h2>{{ profile.prospect.firstName }} {{ profile.prospect.lastName }}</h2>
              <p class="meta">{{ profile.prospect.jobTitle }} · {{ profile.prospect.companyName }}</p>
            } @else { <p class="meta">Loading the contact…</p> }
            <p><a [routerLink]="['/app/contacts', current()!.prospectId]">Open contact</a></p>
            @for (deal of person()?.opportunities ?? []; track deal.id) {
              <p><a [routerLink]="['/app/deals']" [queryParams]="{q: deal.name}">{{ deal.name }}</a> <span class="meta">{{ deal.stageName }}</span></p>
            }
            @if (insight(); as note) {
              <h3 style="margin-top:12px">Thread context</h3>
              <p>{{ note.summary }}</p>
              <p class="meta">Next: {{ note.nextAction }}</p>
            }
          </div>
        } @else { <div class="empty">This thread is not linked to a contact.</div> }
      </aside>
    </div>
    @if (draft(); as id) {
      <div class="modal-root" (click)="draft.set(null)"><div class="modal" role="dialog" aria-modal="true" (click)="$event.stopPropagation()">
        <app-draft-dialog [prospectId]="id" (closed)="draft.set(null)" (saved)="selectedId() && open(selectedId()!)"></app-draft-dialog>
      </div></div>
    }
  `
})
export class InboxComponent {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);
  private toast = inject(ToastService);
  threads = signal<EmailThread[]>([]);
  messages = signal<EmailMessage[]>([]);
  selectedId = signal<string | null>(null);
  connection = signal<Connection | null>(null);
  syncMessage = signal<string | null>(null);
  draft = signal<string | null>(null);
  contextOpen = signal(false);
  person = signal<ProspectDetail | null>(null);
  insight = signal<Insight | null>(null);
  when = when;
  current = () => this.threads().find(thread => thread.id === this.selectedId()) ?? null;

  constructor() {
    this.api.emailConnection().subscribe({ next: value => this.connection.set(value), error: () => undefined });
    this.api.threads().subscribe({
      next: rows => {
        this.threads.set(rows);
        const requested = this.route.snapshot.queryParamMap.get('thread');
        const id = requested || rows[0]?.id;
        if (id) this.open(id);
      },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }

  open(id: string) {
    this.selectedId.set(id);
    this.person.set(null);
    this.insight.set(null);
    this.api.thread(id).subscribe({
      next: detail => this.messages.set(detail.messages),
      error: err => this.toast.show(messageOf(err), 'err')
    });
    const thread = this.threads().find(item => item.id === id);
    if (thread?.prospectId) {
      this.api.prospect(thread.prospectId).subscribe({ next: detail => this.person.set(detail), error: () => undefined });
      this.api.insight(thread.prospectId).subscribe({ next: note => this.insight.set(note), error: () => undefined });
    }
  }

  sync() {
    this.api.syncEmail().subscribe({
      next: (result: SyncResult) => this.syncMessage.set(result.message),
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
}
