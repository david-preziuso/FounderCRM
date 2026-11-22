import { Component, HostListener, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { ApiService, Hit } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { RefreshService } from '../../core/refresh.service';
import { IconComponent } from '../../shared/icon.component';
import { AssistantComponent } from '../assistant/assistant.component';
import { ProspectFormComponent } from '../prospects/prospect-form.component';

@Component({
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, IconComponent, ProspectFormComponent, AssistantComponent],
  template: `
    <a class="skip-link" href="#main">Skip to content</a>
    <div class="app-shell">
      <aside class="sidebar" [class.open]="navOpen()" [class.collapsed]="collapsed()">
        <a class="brand" routerLink="/app/home"><span class="brand-mark">F</span><span class="brand-name">FounderCRM</span></a>
        <label class="workspace-switch">
          <span>Workspace</span>
          <select [value]="auth.workspaceId()" (change)="switchWorkspace($event)" aria-label="Workspace">
            @for (workspace of auth.user()?.workspaces ?? []; track workspace.id) {
              <option [value]="workspace.id">{{ workspace.name }}</option>
            }
          </select>
        </label>
        <p class="nav-label">Workspace</p>
        <nav class="nav-group" aria-label="Primary">
          <a class="nav-link" routerLink="/app/home" routerLinkActive="active"><app-icon name="dashboard"></app-icon><span>Home</span></a>
          <a class="nav-link" routerLink="/app/contacts" routerLinkActive="active"><app-icon name="people"></app-icon><span>Contacts</span></a>
          <a class="nav-link" routerLink="/app/deals" routerLinkActive="active"><app-icon name="pipeline"></app-icon><span>Deals</span></a>
          <a class="nav-link" routerLink="/app/inbox" routerLinkActive="active"><app-icon name="inbox"></app-icon><span>Inbox</span></a>
          <a class="nav-link" routerLink="/app/calendar" routerLinkActive="active" [class.active]="onCalendar()"><app-icon name="calendar"></app-icon><span>Calendar</span></a>
        </nav>
        <p class="nav-label">More</p>
        <button class="nav-btn" type="button" (click)="askOpen.set(true)"><app-icon name="spark"></app-icon><span>Ask FounderCRM</span></button>
        <a class="nav-link" routerLink="/app/settings" routerLinkActive="active"><app-icon name="settings"></app-icon><span>Settings</span></a>
        <div class="sidebar-foot">
          <div class="user-chip"><strong>{{ auth.user()?.fullName }}</strong>{{ auth.user()?.email }}</div>
          <button class="nav-btn" type="button" (click)="collapsed.set(!collapsed())"><span>{{ collapsed() ? 'Expand' : 'Collapse' }}</span></button>
          <button class="nav-btn" type="button" (click)="logout()"><app-icon name="logout"></app-icon><span>Sign out</span></button>
        </div>
      </aside>
      <div class="main">
        <header class="topbar">
          <button class="icon-btn mobile-only" type="button" (click)="navOpen.set(!navOpen())" aria-label="Open navigation"><app-icon name="menu"></app-icon></button>
          <div class="search">
            <app-icon name="search"></app-icon>
            <input placeholder="Search people, companies, deals" [value]="query()" (input)="onSearch($event)" (keydown.escape)="hits.set(null)" aria-label="Search">
            @if (hits(); as result) {
              <div class="search-results">
                @for (hit of result.prospects; track hit.id) { <a [routerLink]="['/app/contacts', hit.id]" (click)="hits.set(null)">{{ hit.title }}<small>{{ hit.subtitle }}</small></a> }
                @for (hit of result.companies; track hit.id) { <a routerLink="/app/contacts" [queryParams]="{tab: 'companies', q: hit.title}" (click)="hits.set(null)">{{ hit.title }}<small>Company</small></a> }
                @for (hit of result.opportunities; track hit.id) { <a routerLink="/app/deals" [queryParams]="{q: hit.title}" (click)="hits.set(null)">{{ hit.title }}<small>{{ hit.subtitle }}</small></a> }
                @if (!result.prospects.length && !result.companies.length && !result.opportunities.length) { <p class="meta" style="padding:8px">No matches.</p> }
              </div>
            }
            @if (searchError()) { <div class="search-results"><p class="meta" style="padding:8px">{{ searchError() }}</p></div> }
          </div>
          <div class="top-actions">
            <div class="menu-wrap">
              <button class="btn btn-primary" type="button" (click)="menuOpen.set(!menuOpen())" aria-haspopup="menu">Create</button>
              @if (menuOpen()) {
                <div class="menu" role="menu">
                  <button type="button" (click)="openProspect()">New contact</button>
                  <a routerLink="/app/contacts" [queryParams]="{tab: 'companies', create: 1}" (click)="menuOpen.set(false)">New company</a>
                  <a routerLink="/app/deals" [queryParams]="{create: 1}" (click)="menuOpen.set(false)">New opportunity</a>
                  <a routerLink="/app/calendar" [queryParams]="{task: 1}" (click)="menuOpen.set(false)">New task</a>
                  <a routerLink="/app/calendar" [queryParams]="{meeting: 1}" (click)="menuOpen.set(false)">New meeting</a>
                </div>
              }
            </div>
            <button class="btn btn-ghost" type="button" (click)="askOpen.set(true)">Ask</button>
            <div class="bell-wrap">
              <button class="icon-btn" type="button" aria-label="Notifications" (click)="toggleNotes()"><app-icon name="bell"></app-icon>@if (unread()) { <span class="dot"></span> }</button>
              @if (notesOpen()) {
                <div class="menu">
                  @for (note of notes(); track note.id) {
                    <button type="button" (click)="read(note.id)">{{ note.title }}</button>
                  } @empty { <p class="meta" style="padding:8px">No notifications yet.</p> }
                </div>
              }
            </div>
          </div>
        </header>
        <main id="main" class="page"><router-outlet></router-outlet></main>
      </div>
    </div>
    @if (askOpen()) {
      <aside class="copilot" role="dialog" aria-label="Ask FounderCRM">
        <div class="section-title"><h2>Ask FounderCRM</h2><button class="btn btn-ghost btn-small" (click)="askOpen.set(false)">Close</button></div>
        <app-assistant [embedded]="true" [hint]="hint()"></app-assistant>
        <p class="meta"><a routerLink="/app/assistant" (click)="askOpen.set(false)">Open the full assistant</a></p>
      </aside>
    }
    @if (prospectOpen()) {
      <div class="modal-root" (click)="prospectOpen.set(false)">
        <div class="modal" role="dialog" aria-modal="true" aria-labelledby="add-prospect" (click)="$event.stopPropagation()">
          <app-prospect-form (cancel)="prospectOpen.set(false)" (saved)="created($event)"></app-prospect-form>
        </div>
      </div>
    }
  `
})
export class ShellComponent {
  auth = inject(AuthService);
  private api = inject(ApiService);
  private router = inject(Router);
  private refresh = inject(RefreshService);
  navOpen = signal(false);
  collapsed = signal(false);
  menuOpen = signal(false);
  askOpen = signal(false);
  prospectOpen = signal(false);
  notesOpen = signal(false);
  notes = signal<{ id: string; title: string }[]>([]);
  unread = signal(0);
  query = signal('');
  hits = signal<{ prospects: Hit[]; companies: Hit[]; opportunities: Hit[] } | null>(null);
  searchError = signal<string | null>(null);
  private searchTimer = 0;

  constructor() {
    this.api.unread().subscribe({ next: result => this.unread.set(result.count), error: () => undefined });
  }

  onCalendar() {
    const url = this.router.url;
    return url.includes('/calendar') || url.includes('/activities');
  }

  hint() {
    const url = this.router.url;
    if (url.includes('/inbox')) return 'Draft a response to this conversation.';
    if (url.includes('/deals') || url.includes('/pipeline')) return 'What is blocking this opportunity?';
    if (url.includes('/activities') || url.includes('/calendar')) return 'What should I prioritize today?';
    if (url.includes('/contacts') || url.includes('/prospects')) return 'Summarize this relationship.';
    return 'What should I focus on today?';
  }

  switchWorkspace(event: Event) {
    const id = (event.target as HTMLSelectElement).value;
    this.auth.selectWorkspace(id);
    this.refresh.bump();
    this.router.navigateByUrl('/app/home');
  }

  onSearch(event: Event) {
    const value = (event.target as HTMLInputElement).value;
    this.query.set(value);
    window.clearTimeout(this.searchTimer);
    if (value.trim().length < 2) { this.hits.set(null); this.searchError.set(null); return; }
    this.searchTimer = window.setTimeout(() => {
      this.api.search(value.trim()).subscribe({
        next: result => { this.searchError.set(null); this.hits.set(result); },
        error: () => { this.hits.set(null); this.searchError.set('Search is unavailable right now.'); }
      });
    }, 200);
  }

  openProspect() { this.menuOpen.set(false); this.prospectOpen.set(true); }
  created(prospect: { id: string }) {
    this.prospectOpen.set(false);
    this.refresh.bump();
    this.router.navigate(['/app/contacts', prospect.id]);
  }
  toggleNotes() {
    this.notesOpen.update(open => !open);
    if (this.notesOpen()) this.api.notifications().subscribe(rows => this.notes.set(rows));
  }
  read(id: string) {
    this.api.readNotification(id).subscribe(() => {
      this.notes.update(rows => rows.filter(row => row.id !== id));
      this.unread.update(count => Math.max(0, count - 1));
    });
  }
  logout() { this.auth.logout().subscribe(() => this.router.navigateByUrl('/login')); }

  @HostListener('document:keydown', ['$event'])
  slash(event: KeyboardEvent) {
    if (event.key === '/' && !(event.target instanceof HTMLInputElement) && !(event.target instanceof HTMLTextAreaElement)) {
      event.preventDefault();
      document.querySelector<HTMLInputElement>('.search input')?.focus();
    }
  }
}
