import { Component, effect, inject, signal, untracked } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { day, messageOf, money, when } from '../../core/format';
import { Dashboard, Recommendation } from '../../core/models';
import { RefreshService } from '../../core/refresh.service';
import { ToastService } from '../../core/toast.service';
import { DraftDialogComponent } from '../inbox/draft-dialog.component';

@Component({
  standalone: true,
  imports: [RouterLink, DraftDialogComponent],
  template: `
    @if (loading()) { <div class="loading-box">Preparing today's briefing…</div> }
    @else if (error()) { <div class="error-box">{{ error() }} <button class="btn btn-ghost" (click)="load()">Retry</button></div> }
    @else if (data()) {
      <header class="page-head">
        <div>
          <h1>{{ greeting }}, {{ data()!.greetingName }}</h1>
          <p class="lede">Your relationships and sales at a glance. {{ today }}</p>
        </div>
        <button class="btn btn-ghost" (click)="refreshBriefing()">Refresh</button>
      </header>
      <section class="grid-kpis">
        <article class="kpi"><span>Open pipeline</span><strong>{{ money(data()!.kpis.pipelineValueCents) }}</strong><em>Won {{ money(data()!.kpis.wonRevenueCents) }}</em></article>
        <article class="kpi"><span>Active deals</span><strong>{{ data()!.kpis.openOpportunities }}</strong><em>{{ data()!.kpis.activeProspects }} people</em></article>
        <article class="kpi" [class.danger]="data()!.kpis.overdueFollowUps > 0"><span>Needs attention</span><strong>{{ data()!.kpis.overdueFollowUps }}</strong><em>Overdue follow-ups</em></article>
        <article class="kpi"><span>Meetings</span><strong>{{ data()!.kpis.upcomingMeetings }}</strong><em>Next 7 days</em></article>
      </section>
      <div class="layout-2">
        <section class="region">
          <div class="section-title"><h2>Priority actions</h2><p>Pending until you accept them.</p></div>
          @if (!data()!.briefing.length) {
            <div class="empty"><strong>Nothing needs a decision yet.</strong> Add a contact, or open the demo workspace.</div>
          } @else {
            @for (item of data()!.briefing.slice(0, 6); track item.id) {
              <article class="action-row">
                <div>
                  <h3>{{ item.title }}</h3>
                  <p>{{ item.companyName || item.prospectName || 'Workspace' }} · {{ item.explanation }}</p>
                  @if (item.evidence) { <p class="quote">“{{ item.evidence }}”</p> }
                </div>
                <div class="more">
                  @if (item.type === 'STAGE_UPDATE') { <button class="btn btn-primary btn-small" (click)="accept(item)">Move</button> }
                  @else if (item.type === 'CLARIFY_DATE') { <button class="btn btn-primary btn-small" (click)="clarify.set(item)">Date</button> }
                  @else { <button class="btn btn-primary btn-small" (click)="accept(item)">Do it</button> }
                  <button class="btn btn-ghost btn-small" (click)="menu.set(menu() === item.id ? null : item.id)" aria-label="More actions">···</button>
                  @if (menu() === item.id) {
                    <div class="more-menu">
                      @if (item.prospectId) { <a [routerLink]="['/app/contacts', item.prospectId]">Open contact</a> }
                      @if (item.prospectId && item.type !== 'STAGE_UPDATE') { <button type="button" (click)="draftProspect.set(item.prospectId!)">Draft email</button> }
                      <button type="button" (click)="dismiss(item)">Dismiss</button>
                    </div>
                  }
                </div>
              </article>
            }
          }
          <div class="section-title" style="margin-top:18px"><h2>Recent activity</h2></div>
          @for (item of data()!.recentActivity.slice(0, 6); track item.id) {
            <div class="list-row"><div><strong>{{ item.title }}</strong><div class="meta">{{ item.type }}{{ item.body ? ' · ' + item.body : '' }}</div></div><span class="meta">{{ when(item.occurredAt) }}</span></div>
          } @empty { <div class="empty">Activity appears when you add notes, move deals, or complete tasks.</div> }
        </section>
        <section class="region">
          <div class="section-title"><h2>Pipeline</h2><a routerLink="/app/deals">Open deals</a></div>
          <p class="meta" style="margin-bottom:8px">{{ money(data()!.kpis.pipelineValueCents) }} open</p>
          <div class="bars">
            @for (stage of data()!.pipeline; track stage.name) {
              <div class="bar-row">
                <span>{{ stage.name }}</span>
                <div class="bar"><span [style.width.%]="width(stage.count)"></span></div>
                <span>{{ stage.count }}</span>
              </div>
            }
          </div>
          <div class="section-title" style="margin-top:18px"><h2>Coming up</h2><a routerLink="/app/calendar">Calendar</a></div>
          @for (item of data()!.schedule.slice(0, 6); track item.id) {
            <div class="list-row" [class.overdue]="item.overdue"><div><strong>{{ item.title }}</strong><div class="meta">{{ item.kind === 'TASK' ? 'Task' : 'Meeting' }}{{ item.overdue ? ' · Overdue' : '' }}</div></div><span class="meta">{{ when(item.at) }}</span></div>
          } @empty { <div class="empty">No tasks or meetings in the next week.</div> }
        </section>
      </div>
    }
    @if (clarify(); as item) {
      <div class="modal-root" (click)="clarify.set(null)"><div class="modal" role="dialog" aria-modal="true" (click)="$event.stopPropagation()">
        <h2>Choose a follow-up date</h2>
        <p>{{ item.explanation }}</p>
        <label class="field">Due<input type="datetime-local" #due></label>
        <div class="modal-actions"><button class="btn btn-ghost" (click)="clarify.set(null)">Cancel</button><button class="btn btn-primary" (click)="accept(item, due.value)">Create reminder</button></div>
      </div></div>
    }
    @if (draftProspect(); as id) {
      <div class="modal-root" (click)="draftProspect.set(null)"><div class="modal" role="dialog" aria-modal="true" (click)="$event.stopPropagation()">
        <app-draft-dialog [prospectId]="id" (closed)="draftProspect.set(null)" (saved)="load()"></app-draft-dialog>
      </div></div>
    }
  `
})
export class DashboardComponent {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  private refresh = inject(RefreshService);
  data = signal<Dashboard | null>(null);
  loading = signal(true);
  error = signal<string | null>(null);
  clarify = signal<Recommendation | null>(null);
  menu = signal<string | null>(null);
  draftProspect = signal<string | null>(null);
  today = day(new Date().toISOString());
  greeting = new Date().getHours() < 12 ? 'Good morning' : new Date().getHours() < 17 ? 'Good afternoon' : 'Good evening';
  money = money;
  when = when;

  constructor() {
    effect(() => { this.refresh.tick(); untracked(() => this.load()); });
  }

  load() {
    this.api.dashboard().subscribe({
      next: data => { this.data.set(data); this.loading.set(false); this.error.set(null); },
      error: err => { this.loading.set(false); this.error.set(messageOf(err)); }
    });
  }

  refreshBriefing() {
    this.api.generateRecommendations().subscribe({
      next: () => this.load(),
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }

  width(count: number) {
    const max = Math.max(...(this.data()?.pipeline.map(stage => stage.count) ?? [1]), 1);
    return Math.max(4, (count / max) * 100);
  }

  accept(item: Recommendation, localDate?: string) {
    const dueAt = localDate ? new Date(localDate).toISOString() : null;
    if (item.type === 'CLARIFY_DATE' && !dueAt) {
      this.toast.show('Pick a date before creating this reminder.', 'err');
      return;
    }
    this.api.acceptRecommendation(item.id, dueAt).subscribe({
      next: () => { this.toast.show('Recommendation applied.'); this.clarify.set(null); this.refresh.bump(); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }

  dismiss(item: Recommendation) {
    this.api.dismissRecommendation(item.id).subscribe({
      next: () => { this.toast.show('Dismissed.'); this.refresh.bump(); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
}
