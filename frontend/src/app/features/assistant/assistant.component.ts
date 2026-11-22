import { Component, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { messageOf } from '../../core/format';
import { ChatResponse } from '../../core/models';
import { ToastService } from '../../core/toast.service';

@Component({
  selector: 'app-assistant',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    @if (!embedded()) {
      <header class="page-head">
        <div><h1>Ask FounderCRM</h1><p class="lede">Answers use the records loaded for the question. Suggestions are not actions until you confirm them.</p></div>
      </header>
    }
    <section class="chat">
      <div class="suggestions">
        @for (prompt of prompts; track prompt) { <button class="btn btn-ghost btn-small" (click)="ask(prompt)">{{ prompt }}</button> }
      </div>
      <div class="bubbles">
        @for (message of messages(); track message.id) {
          <div class="bubble" [class.user]="message.role === 'user'">{{ message.content }}</div>
        }
        @if (loading()) { <div class="bubble">Looking through the relevant records…</div> }
        @if (error()) { <div class="error-box">{{ error() }}</div> }
        @if (actions().length) {
          <div class="row-actions">
            @for (action of actions(); track action.label) {
              @if (action.prospectId) { <a class="btn btn-ghost btn-small" [routerLink]="['/app/contacts', action.prospectId]">{{ action.label }}</a> }
              @else { <span class="btn btn-ghost btn-small">{{ action.label }}</span> }
            }
          </div>
        }
      </div>
      <form class="composer" (ngSubmit)="ask(question)">
        <input [(ngModel)]="question" name="question" placeholder="What should I focus on today?" aria-label="Ask the assistant">
        <button class="btn btn-primary" [disabled]="loading() || !question.trim()">Ask</button>
      </form>
      <p class="meta">Provider: {{ provider() || 'local rules until you ask' }}</p>
    </section>
  `
})
export class AssistantComponent {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  prompts = [
    'What should I focus on today?',
    'Which prospects haven\'t responded?',
    'Summarize my conversation with Sarah.',
    'Which opportunities are most likely to close?',
    'Which deals have stalled?',
    'Prepare me for upcoming meetings.'
  ];
  question = '';
  messages = signal<{ id: string; role: string; content: string }[]>([]);
  actions = signal<ChatResponse['actions']>([]);
  provider = signal('');
  loading = signal(false);
  error = signal<string | null>(null);
  embedded = input(false);
  hint = input<string | null>(null);
  private conversationId: string | null = null;

  constructor() {
    effect(() => {
      const hint = this.hint();
      if (hint && !this.question) this.question = hint;
    });
  }

  ask(prompt: string) {
    const message = prompt.trim();
    if (!message) return;
    this.question = '';
    this.loading.set(true);
    this.error.set(null);
    this.messages.update(rows => [...rows, { id: crypto.randomUUID(), role: 'user', content: message }]);
    this.api.chat(message, this.conversationId).subscribe({
      next: response => {
        this.conversationId = response.conversationId;
        this.provider.set(response.provider);
        this.messages.set(response.messages);
        this.actions.set(response.actions ?? []);
        this.loading.set(false);
      },
      error: err => { this.loading.set(false); this.error.set(messageOf(err)); this.toast.show(messageOf(err), 'err'); }
    });
  }
}
