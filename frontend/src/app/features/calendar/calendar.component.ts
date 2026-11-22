import { Component, effect, inject, signal, untracked } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { blankToNull, messageOf, when } from '../../core/format';
import { CalendarEvent, Prospect, Task } from '../../core/models';
import { RefreshService } from '../../core/refresh.service';
import { ToastService } from '../../core/toast.service';
import { IconComponent } from '../../shared/icon.component';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule, IconComponent],
  template: `
    <header class="page-head">
      <div><h1>Calendar</h1><p class="lede">{{ calendar()?.provider === 'MOCK' ? 'Saved in FounderCRM. Not written to Google unless Calendar is connected.' : calendar()?.status }}</p></div>
      <div class="row-actions"><button class="btn btn-ghost" (click)="sync()">Sync</button><button class="btn btn-primary" (click)="taskOpen.set(true)">New task</button><button class="btn btn-ghost" (click)="meetingOpen.set(true)">New meeting</button></div>
    </header>
    @if (syncMessage()) { <p class="meta">{{ syncMessage() }}</p> }
    <div class="tabs">
      <button type="button" [class.on]="view() === 'calendar'" (click)="view.set('calendar')">Calendar</button>
      <button type="button" [class.on]="view() === 'tasks'" (click)="view.set('tasks')">Tasks</button>
    </div>
    @if (view() === 'tasks') {
      <div class="roadmap">
        <section class="column lane-overdue" aria-label="Overdue tasks">
          <header><span class="lane-title"><app-icon name="alert"></app-icon> Overdue</span><span class="count">{{ overdue().length }}</span></header>
          @for (task of overdue(); track task.id) {
            <article class="road-card">
              <div>
                <strong>{{ task.title }}</strong>
                <p class="meta">{{ task.prospectName || task.opportunityName || 'No contact' }}</p>
                <p class="meta due">Overdue · {{ when(task.dueAt) }}</p>
              </div>
              <button class="complete" type="button" aria-label="Mark task complete" [disabled]="completing() === task.id" (click)="complete(task)"><app-icon name="check-circle"></app-icon></button>
            </article>
          } @empty { <p class="meta">No overdue tasks.</p> }
        </section>
        <section class="column lane-open" aria-label="Open tasks">
          <header><span class="lane-title"><app-icon name="check-circle"></app-icon> Open</span><span class="count">{{ openTasks().length }}</span></header>
          @for (task of openTasks(); track task.id) {
            <article class="road-card">
              <div>
                <strong>{{ task.title }}</strong>
                <p class="meta">{{ task.prospectName || task.opportunityName || 'No contact' }}</p>
                @if (dueToday(task)) { <p class="meta soon"><app-icon name="clock"></app-icon> Due today · {{ when(task.dueAt) }}</p> }
                @else if (task.dueAt) { <p class="meta">{{ when(task.dueAt) }}</p> }
              </div>
              <button class="complete" type="button" aria-label="Mark task complete" [disabled]="completing() === task.id" (click)="complete(task)"><app-icon name="check-circle"></app-icon></button>
            </article>
          } @empty { <p class="meta">No open tasks.</p> }
        </section>
        <section class="column lane-meetings" aria-label="Upcoming meetings">
          <header><span class="lane-title"><app-icon name="calendar"></app-icon> Upcoming meetings</span><span class="count">{{ upcomingMeetings().length }}</span></header>
          @for (event of upcomingMeetings(); track event.id) {
            <article class="road-card">
              <div>
                <strong>{{ event.title }}</strong>
                <p class="meta">{{ event.prospectName || 'No contact' }} · {{ when(event.startsAt) }}</p>
                <p class="meta">{{ event.externalSync ? 'Google' : 'FounderCRM only' }}</p>
              </div>
            </article>
          } @empty { <p class="meta">No upcoming meetings.</p> }
        </section>
      </div>
      <div class="section-title" style="margin-top:16px"><h2>Completed</h2><button class="btn btn-ghost btn-small" type="button" (click)="showDone.set(!showDone())" [attr.aria-expanded]="showDone()">{{ showDone() ? 'Hide' : 'Show' }} {{ completed().length }}</button></div>
      @if (showDone()) {
        @for (task of completed(); track task.id) { <div class="list-row"><div><strong>{{ task.title }}</strong><div class="meta">{{ task.prospectName || '' }}</div></div><span class="done-mark" aria-label="Completed"><app-icon name="check-circle"></app-icon></span></div> }
        @if (!completed().length) { <div class="empty">Completed tasks will show up here.</div> }
      }
    }
    @if (view() === 'calendar') {
      <div class="cal-toolbar">
        <button class="btn btn-ghost btn-small" type="button" (click)="shift(-1)" [attr.aria-label]="'Previous ' + span()">‹</button>
        <button class="btn btn-ghost btn-small" type="button" (click)="goToday()">Today</button>
        <button class="btn btn-ghost btn-small" type="button" (click)="shift(1)" [attr.aria-label]="'Next ' + span()">›</button>
        <h2>{{ rangeLabel() }}</h2>
        <div class="span-toggle" role="group" aria-label="Calendar range">
          <button type="button" [class.on]="span() === 'day'" (click)="setSpan('day')">Daily</button>
          <button type="button" [class.on]="span() === 'week'" (click)="setSpan('week')">Weekly</button>
          <button type="button" [class.on]="span() === 'month'" (click)="setSpan('month')">Monthly</button>
        </div>
      </div>
      @if (span() === 'day') {
        <section class="agenda">
          @for (item of cells()[0].items; track item.id) {
            <div class="agenda-row">
              <span class="meta">{{ item.time }}</span>
              <div><strong>{{ item.title }}</strong><div class="meta">{{ item.kind === 'meeting' ? 'Meeting' : 'Task' }}{{ item.who ? ' · ' + item.who : '' }}</div></div>
            </div>
          } @empty { <div class="empty">Nothing scheduled this day.</div> }
        </section>
      } @else if (span() === 'week') {
        <div class="week">
          @for (cell of cells(); track cell.key) {
            <section class="day-col" [class.today]="cell.today">
              <strong>{{ cell.short }}</strong>
              @for (item of cell.items; track item.id) { <span class="chip" [class.task]="item.kind === 'task'" [class.overdue]="item.tone === 'overdue'" [class.today]="item.tone === 'today'">{{ item.time }} {{ item.title }}</span> }
            </section>
          }
        </div>
      } @else {
        <div class="month">
          @for (name of weekdays; track name) { <div class="month-head">{{ name }}</div> }
          @for (cell of cells(); track cell.key) {
            <button type="button" class="month-day" [class.today]="cell.today" [class.outside]="!cell.inMonth" [attr.aria-label]="cell.label" (click)="openDay(cell.date)">
              <strong>{{ cell.number }}</strong>
              @for (item of cell.items.slice(0, 3); track item.id) { <span class="chip" [class.task]="item.kind === 'task'" [class.overdue]="item.tone === 'overdue'" [class.today]="item.tone === 'today'">{{ item.title }}</span> }
              @if (cell.items.length > 3) { <span class="meta">+{{ cell.items.length - 3 }} more</span> }
            </button>
          }
        </div>
      }
    }
    @if (taskOpen()) { <div class="modal-root" (click)="taskOpen.set(false)"><div class="modal" role="dialog" aria-modal="true" (click)="$event.stopPropagation()">
      <form [formGroup]="taskForm" (ngSubmit)="createTask()">
        <h2>Add task</h2>
        <label class="field">Title<input formControlName="title" required></label>
        <label class="field" style="margin-top:8px">Due<input formControlName="due" type="datetime-local"></label>
        <label class="field" style="margin-top:8px">Prospect<select formControlName="prospectId"><option value="">None</option>@for (person of people(); track person.id) { <option [value]="person.id">{{ person.firstName }} {{ person.lastName }}</option> }</select></label>
        <label class="field" style="margin-top:8px">Notes<textarea formControlName="notes"></textarea></label>
        <div class="modal-actions"><button type="button" class="btn btn-ghost" (click)="taskOpen.set(false)">Cancel</button><button class="btn btn-primary" [disabled]="taskForm.invalid">Save task</button></div>
      </form>
    </div></div> }
    @if (meetingOpen()) { <div class="modal-root" (click)="meetingOpen.set(false)"><div class="modal" role="dialog" aria-modal="true" (click)="$event.stopPropagation()">
      <form [formGroup]="meetingForm" (ngSubmit)="createMeeting()">
        <h2>Schedule meeting</h2>
        <p class="meta">This saves in FounderCRM. It is sent to Google only when Calendar is connected, and only after you confirm.</p>
        <label class="field">Title<input formControlName="title" required></label>
        <label class="field" style="margin-top:8px">Starts<input formControlName="starts" type="datetime-local" required></label>
        <label class="field" style="margin-top:8px">Ends<input formControlName="ends" type="datetime-local" required></label>
        <label class="field" style="margin-top:8px">Prospect<select formControlName="prospectId"><option value="">None</option>@for (person of people(); track person.id) { <option [value]="person.id">{{ person.firstName }} {{ person.lastName }}</option> }</select></label>
        <div class="modal-actions"><button type="button" class="btn btn-ghost" (click)="meetingOpen.set(false)">Cancel</button><button class="btn btn-primary">Confirm and save</button></div>
      </form>
    </div></div> }
  `
})
export class CalendarComponent {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  private refresh = inject(RefreshService);
  private route = inject(ActivatedRoute);
  private fb = inject(FormBuilder);
  tasks = signal<Task[]>([]);
  events = signal<CalendarEvent[]>([]);
  people = signal<Prospect[]>([]);
  calendar = signal<{ provider: string; status: string } | null>(null);
  taskOpen = signal(false);
  meetingOpen = signal(false);
  view = signal<'calendar' | 'tasks'>('calendar');
  showDone = signal(false);
  completing = signal<string | null>(null);
  span = signal<'day' | 'week' | 'month'>('week');
  cursor = signal(this.startOfDay(new Date()));
  weekdays = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  syncMessage = signal<string | null>(null);
  when = when;
  overdue = () => this.tasks().filter(task => task.status === 'OPEN' && task.overdue);
  openTasks = () => this.tasks().filter(task => task.status === 'OPEN' && !task.overdue);
  upcomingMeetings = () => this.events()
    .filter(event => new Date(event.endsAt || event.startsAt).getTime() >= Date.now())
    .sort((a, b) => a.startsAt.localeCompare(b.startsAt));
  completed = () => this.tasks().filter(task => task.status !== 'OPEN');
  cells = () => {
    const anchor = this.startOfDay(this.cursor());
    const span = this.span();
    const start = new Date(anchor);
    const end = new Date(anchor);
    if (span === 'week') {
      start.setDate(anchor.getDate() - anchor.getDay());
      end.setTime(start.getTime());
      end.setDate(start.getDate() + 6);
    } else if (span === 'month') {
      start.setDate(1);
      start.setDate(start.getDate() - start.getDay());
      end.setMonth(anchor.getMonth() + 1, 0);
      end.setDate(end.getDate() + (6 - end.getDay()));
    }
    const todayKey = this.dateKey(new Date());
    const days = [];
    for (const date = new Date(start); date.getTime() <= end.getTime(); date.setDate(date.getDate() + 1)) {
      const key = this.dateKey(date);
      days.push({
        key,
        date: new Date(date),
        short: date.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric' }),
        label: date.toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric' }),
        number: date.getDate(),
        inMonth: date.getMonth() === anchor.getMonth(),
        today: key === todayKey,
        items: this.itemsOn(key)
      });
    }
    return days;
  };
  rangeLabel = () => {
    const days = this.cells();
    const first = days[0].date;
    const last = days[days.length - 1].date;
    if (this.span() === 'day') return first.toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric' });
    if (this.span() === 'month') return this.cursor().toLocaleDateString('en-US', { month: 'long', year: 'numeric' });
    const monthName = (date: Date) => date.toLocaleDateString('en-US', { month: 'short' });
    const sameMonth = first.getMonth() === last.getMonth() && first.getFullYear() === last.getFullYear();
    if (sameMonth) return `${monthName(first)} ${first.getDate()} – ${last.getDate()}, ${last.getFullYear()}`;
    const sameYear = first.getFullYear() === last.getFullYear();
    const startText = `${monthName(first)} ${first.getDate()}`;
    const endText = `${monthName(last)} ${last.getDate()}, ${last.getFullYear()}`;
    return sameYear ? `${startText} – ${endText}` : `${startText}, ${first.getFullYear()} – ${endText}`;
  };
  taskForm = this.fb.nonNullable.group({ title: ['', Validators.required], due: [''], prospectId: [''], notes: [''] });
  meetingForm = this.fb.nonNullable.group({ title: ['', Validators.required], starts: ['', Validators.required], ends: ['', Validators.required], prospectId: [''] });

  constructor() {
    effect(() => { this.refresh.tick(); untracked(() => this.load()); });
    this.api.prospects({ size: 100 }).subscribe({ next: page => this.people.set(page.items), error: () => undefined });
    this.api.calendarConnection().subscribe({ next: value => this.calendar.set(value), error: () => undefined });
    if (this.route.snapshot.queryParamMap.get('task') === '1') { this.view.set('tasks'); this.taskOpen.set(true); }
    if (this.route.snapshot.queryParamMap.get('meeting') === '1') this.meetingOpen.set(true);
  }

  load() {
    this.api.tasks().subscribe({ next: rows => this.tasks.set(rows), error: err => this.toast.show(messageOf(err), 'err') });
    this.loadEvents();
  }
  setSpan(span: 'day' | 'week' | 'month') {
    this.span.set(span);
    this.loadEvents();
  }
  shift(direction: -1 | 1) {
    const date = new Date(this.cursor());
    if (this.span() === 'day') date.setDate(date.getDate() + direction);
    else if (this.span() === 'week') date.setDate(date.getDate() + direction * 7);
    else date.setMonth(date.getMonth() + direction);
    this.cursor.set(this.startOfDay(date));
    this.loadEvents();
  }
  goToday() {
    this.cursor.set(this.startOfDay(new Date()));
    this.loadEvents();
  }
  openDay(date: Date) {
    this.cursor.set(this.startOfDay(date));
    this.span.set('day');
    this.loadEvents();
  }
  private loadEvents() {
    const days = this.cells();
    const from = new Date(days[0].date);
    const upcoming = new Date();
    upcoming.setDate(upcoming.getDate() - 1);
    if (from > upcoming) from.setTime(upcoming.getTime());
    const to = new Date(days[days.length - 1].date);
    to.setDate(to.getDate() + 1);
    const horizon = new Date();
    horizon.setDate(horizon.getDate() + 31);
    if (to < horizon) to.setTime(horizon.getTime());
    this.api.events({ from: from.toISOString(), to: to.toISOString() }).subscribe({
      next: rows => this.events.set(rows),
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
  private startOfDay(date: Date) {
    const copy = new Date(date);
    copy.setHours(0, 0, 0, 0);
    return copy;
  }
  private dateKey(date: Date) {
    return `${date.getFullYear()}-${date.getMonth()}-${date.getDate()}`;
  }
  private itemsOn(key: string) {
    const meetings = this.events()
      .filter(event => this.dateKey(new Date(event.startsAt)) === key)
      .map(event => ({ id: event.id, title: event.title, kind: 'meeting' as const, tone: 'meeting' as const, time: this.clock(event.startsAt), at: event.startsAt, who: event.prospectName }));
    const tasks = this.tasks()
      .filter(task => task.status === 'OPEN' && !!task.dueAt && this.dateKey(new Date(task.dueAt)) === key)
      .map(task => ({ id: task.id, title: task.title, kind: 'task' as const, tone: this.taskTone(task), time: this.clock(task.dueAt!), at: task.dueAt!, who: task.prospectName }));
    return [...meetings, ...tasks].sort((a, b) => a.at.localeCompare(b.at));
  }
  private clock(iso: string) {
    return new Date(iso).toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit' });
  }
  dueToday(task: Task) {
    if (!task.dueAt || task.overdue || task.status !== 'OPEN') return false;
    return this.dateKey(new Date(task.dueAt)) === this.dateKey(new Date());
  }
  complete(task: Task) {
    if (this.completing()) return;
    this.completing.set(task.id);
    this.api.completeTask(task.id).subscribe({
      next: () => { this.completing.set(null); this.toast.show('Task completed.'); this.refresh.bump(); },
      error: err => { this.completing.set(null); this.toast.show(messageOf(err), 'err'); }
    });
  }
  private taskTone(task: Task) {
    if (task.overdue) return 'overdue' as const;
    if (this.dueToday(task)) return 'today' as const;
    return 'open' as const;
  }
  createTask() {
    const value = this.taskForm.getRawValue();
    this.api.createTask({ title: value.title, notes: blankToNull(value.notes), dueAt: value.due ? new Date(value.due).toISOString() : null, prospectId: blankToNull(value.prospectId) }).subscribe({
      next: () => { this.taskOpen.set(false); this.taskForm.reset(); this.toast.show('Task created.'); this.refresh.bump(); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
  createMeeting() {
    const value = this.meetingForm.getRawValue();
    this.api.createEvent({
      title: value.title, startsAt: new Date(value.starts).toISOString(), endsAt: new Date(value.ends).toISOString(),
      prospectId: blankToNull(value.prospectId), confirm: true
    }).subscribe({
      next: event => { this.meetingOpen.set(false); this.toast.show(event.externalSync ? 'Meeting added to Google Calendar.' : 'Meeting saved in FounderCRM. It was not sent to Google.'); this.refresh.bump(); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
  sync() {
    this.api.syncCalendar().subscribe({
      next: result => { this.syncMessage.set(result.message); this.load(); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
}
