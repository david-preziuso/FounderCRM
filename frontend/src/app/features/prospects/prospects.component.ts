import { Component, effect, inject, signal, untracked } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { fullName, messageOf, money, when } from '../../core/format';
import { Company, Insight, Page, Prospect, ProspectDetail, Recommendation } from '../../core/models';
import { RefreshService } from '../../core/refresh.service';
import { ToastService } from '../../core/toast.service';
import { ProspectFormComponent } from './prospect-form.component';

@Component({
  standalone: true,
  imports: [FormsModule, RouterLink, ProspectFormComponent],
  template: `
    <header class="page-head">
      <div><h1>Contacts</h1><p class="lede">Every person is a relationship. History stays on the record.</p></div>
      @if (tab() === 'people') { <button class="btn btn-primary" (click)="creating.set(true)">New contact</button> }
      @else { <button class="btn btn-primary" (click)="companyOpen.set(true)">New company</button> }
    </header>
    <div class="tabs" role="tablist">
      <button type="button" [class.on]="tab() === 'people'" (click)="tab.set('people')">People</button>
      <button type="button" [class.on]="tab() === 'companies'" (click)="showCompanies()">Companies</button>
    </div>
    @if (tab() === 'companies') {
      <div class="filters"><label class="field grow">Search<input [(ngModel)]="companyQuery" placeholder="Company name"></label></div>
      @if (!companies().length) { <div class="empty">No companies yet. They are created when you add a contact, or from New company.</div> }
      @else {
        <div class="table-wrap"><table>
          <thead><tr><th>Company</th><th>Industry</th><th>Location</th><th>Website</th></tr></thead>
          <tbody>
            @for (company of filteredCompanies(); track company.id) {
              <tr>
                <td><strong>{{ company.name }}</strong></td>
                <td>{{ company.industry || '—' }}</td>
                <td>{{ company.location || '—' }}</td>
                <td>{{ company.website || '—' }}</td>
              </tr>
            }
          </tbody>
        </table></div>
      }
    } @else {
      <div class="workspace">
        <div>
          <div class="filters">
            <label class="field grow">Search<input [(ngModel)]="q" (ngModelChange)="reload(0)" placeholder="Name, email, company"></label>
            <label class="field">Status<select [(ngModel)]="status" (ngModelChange)="reload(0)"><option value="">Any</option><option>NEW</option><option>ACTIVE</option><option>NURTURING</option><option>CUSTOMER</option></select></label>
            <label class="field">Sort<select [(ngModel)]="sort" (ngModelChange)="reload(0)"><option value="activity">Recent activity</option><option value="name">Name</option></select></label>
            <label class="field">CSV<input type="file" accept=".csv,text/csv" (change)="importCsv($event)" aria-label="Import CSV"></label>
          </div>
          @if (duplicates().length) { <p class="meta" style="margin-bottom:8px">Possible duplicates: {{ duplicates()[0].reason }}</p> }
          @if (loading()) { <div class="loading-box">Loading contacts…</div> }
          @else if (error()) { <div class="error-box">{{ error() }} <button class="btn btn-ghost" (click)="reload(page())">Retry</button></div> }
          @else if (!pageData()?.items?.length) { <div class="empty">No contacts match. Add one, or import a CSV.</div> }
          @else {
            <div class="table-wrap"><table>
              <thead><tr><th>Name</th><th>Company</th><th>Status</th><th>Last interaction</th><th>Owner</th><th></th></tr></thead>
              <tbody>
                @for (person of pageData()!.items; track person.id) {
                  <tr [class.selected]="selectedId() === person.id" (click)="inspect(person)">
                    <td><a class="name-link" [routerLink]="['/app/contacts', person.id]" (click)="$event.stopPropagation()">{{ fullName(person) }}</a><div class="meta">{{ person.jobTitle || person.email || '' }}</div></td>
                    <td>{{ person.companyName || '—' }}</td>
                    <td><span class="badge {{ person.relationshipStatus }}">{{ person.relationshipStatus }}</span></td>
                    <td>{{ when(person.lastActivityAt) }}</td>
                    <td>{{ person.ownerName || '—' }}</td>
                    <td (click)="$event.stopPropagation()">
                      <div class="more">
                        <button class="btn btn-ghost btn-small" (click)="menu.set(menu() === person.id ? null : person.id)" aria-label="Contact actions">···</button>
                        @if (menu() === person.id) {
                          <div class="more-menu">
                            <a [routerLink]="['/app/contacts', person.id]">Open profile</a>
                            <button type="button" (click)="archive(person)">Archive</button>
                            <button type="button" class="danger" (click)="remove(person)">Delete</button>
                          </div>
                        }
                      </div>
                    </td>
                  </tr>
                }
              </tbody>
            </table></div>
            <div class="pager"><span>{{ pageData()!.total }} people</span><span><button class="btn btn-ghost btn-small" [disabled]="page() === 0" (click)="reload(page() - 1)">Previous</button> <button class="btn btn-ghost btn-small" [disabled]="(page() + 1) * pageData()!.size >= pageData()!.total" (click)="reload(page() + 1)">Next</button></span></div>
          }
        </div>
        @if (detail(); as record) {
          <aside class="drawer" aria-label="Contact">
            <div class="section-title"><h2>{{ fullName(record.prospect) }}</h2><a [routerLink]="['/app/contacts', record.prospect.id]">Full profile</a></div>
            <p class="meta">{{ record.prospect.jobTitle || 'Contact' }}{{ record.prospect.companyName ? ' · ' + record.prospect.companyName : '' }}</p>
            <p>{{ record.prospect.email || 'No email' }} · {{ record.prospect.phone || 'No phone' }}</p>
            <p class="meta">Status {{ record.prospect.relationshipStatus }} · Last interaction {{ when(record.prospect.lastActivityAt) }}</p>
            @if (record.opportunities.length) {
              <h3 style="margin-top:12px">Opportunities</h3>
              @for (deal of record.opportunities; track deal.id) {
                <div class="list-row"><div><a [routerLink]="['/app/deals']" [queryParams]="{q: deal.name}">{{ deal.name }}</a><div class="meta">{{ deal.stageName }}</div></div><span>{{ money(deal.valueCents) }}</span></div>
              }
            }
            @if (insight(); as note) {
              <h3 style="margin-top:12px">Relationship summary</h3>
              <p>{{ note.summary }}</p>
              <p class="meta">Suggested next: {{ note.nextAction }} · {{ note.provider }}</p>
            }
            @for (item of recs(); track item.id) {
              <div class="list-row"><div><strong>{{ item.title }}</strong><div class="meta">{{ item.explanation }}</div></div></div>
            }
            <h3 style="margin-top:12px">History</h3>
            <div class="timeline">
              @for (item of record.timeline.slice(0, 8); track item.occurredAt + item.title) {
                <article><strong>{{ item.kind }} · {{ item.title }}</strong><div class="meta">{{ when(item.occurredAt) }} {{ item.direction || '' }}</div>@if (item.body) { <p class="pre">{{ item.body }}</p> }</article>
              } @empty { <p class="meta">No stored interactions yet.</p> }
            </div>
          </aside>
        }
      </div>
    }
    @if (creating()) {
      <div class="modal-root" (click)="creating.set(false)"><div class="modal" role="dialog" aria-modal="true" (click)="$event.stopPropagation()">
        <app-prospect-form (cancel)="creating.set(false)" (saved)="created()"></app-prospect-form>
      </div></div>
    }
    @if (companyOpen()) {
      <div class="modal-root" (click)="companyOpen.set(false)"><div class="modal" role="dialog" aria-modal="true" (click)="$event.stopPropagation()">
        <h2>New company</h2>
        <label class="field">Name<input [(ngModel)]="companyName"></label>
        <label class="field" style="margin-top:8px">Industry<input [(ngModel)]="companyIndustry"></label>
        <div class="modal-actions"><button class="btn btn-ghost" (click)="companyOpen.set(false)">Cancel</button><button class="btn btn-primary" (click)="saveCompany()">Save</button></div>
      </div></div>
    }
  `
})
export class ProspectsComponent {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  private refresh = inject(RefreshService);
  private route = inject(ActivatedRoute);
  q = '';
  status = '';
  sort = 'activity';
  companyQuery = '';
  companyName = '';
  companyIndustry = '';
  tab = signal<'people' | 'companies'>('people');
  page = signal(0);
  pageData = signal<Page<Prospect> | null>(null);
  companies = signal<Company[]>([]);
  loading = signal(true);
  error = signal<string | null>(null);
  creating = signal(false);
  companyOpen = signal(false);
  menu = signal<string | null>(null);
  selectedId = signal<string | null>(null);
  detail = signal<ProspectDetail | null>(null);
  insight = signal<Insight | null>(null);
  recs = signal<Recommendation[]>([]);
  duplicates = signal<{ reason: string; prospects: Prospect[] }[]>([]);
  fullName = fullName;
  when = when;
  money = money;
  filteredCompanies = () => this.companies().filter(company => company.name.toLowerCase().includes(this.companyQuery.trim().toLowerCase()));

  constructor() {
    this.route.queryParamMap.subscribe(params => {
      const query = params.get('q');
      if (query && params.get('tab') !== 'companies') { this.q = query; this.reload(0); }
      if (params.get('tab') === 'companies') this.showCompanies();
      if (params.get('create') === '1') this.companyOpen.set(true);
    });
    effect(() => { this.refresh.tick(); untracked(() => this.reload(this.page())); });
    this.api.duplicates().subscribe({ next: rows => this.duplicates.set(rows), error: () => undefined });
  }

  reload(page: number) {
    this.page.set(page);
    this.loading.set(this.pageData() === null);
    this.api.prospects({ q: this.q, status: this.status, sort: this.sort, page, size: 25 }).subscribe({
      next: data => { this.pageData.set(data); this.loading.set(false); this.error.set(null); },
      error: err => { this.loading.set(false); this.error.set(messageOf(err)); }
    });
  }

  showCompanies() {
    this.tab.set('companies');
    this.api.companies().subscribe({ next: rows => this.companies.set(rows), error: err => this.toast.show(messageOf(err), 'err') });
  }

  inspect(person: Prospect) {
    this.selectedId.set(person.id);
    this.menu.set(null);
    this.api.prospect(person.id).subscribe({ next: detail => this.detail.set(detail), error: err => this.toast.show(messageOf(err), 'err') });
    this.api.insight(person.id).subscribe({ next: insight => this.insight.set(insight), error: () => this.insight.set(null) });
    this.api.prospectRecommendations(person.id).subscribe({ next: rows => this.recs.set(rows), error: () => this.recs.set([]) });
  }

  created() { this.creating.set(false); this.toast.show('Contact saved.'); this.refresh.bump(); }
  archive(person: Prospect) {
    this.menu.set(null);
    this.api.archiveProspect(person.id).subscribe({
      next: () => { this.toast.show(`${fullName(person)} archived.`); this.refresh.bump(); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
  remove(person: Prospect) {
    this.menu.set(null);
    if (!confirm(`Delete ${fullName(person)}?`)) return;
    this.api.deleteProspect(person.id).subscribe({
      next: () => { this.toast.show('Contact deleted.'); if (this.selectedId() === person.id) this.detail.set(null); this.refresh.bump(); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
  saveCompany() {
    const name = this.companyName.trim();
    if (!name) { this.toast.show('Company name is required.', 'err'); return; }
    this.api.createCompany({ name, industry: this.companyIndustry.trim() || null }).subscribe({
      next: () => { this.companyOpen.set(false); this.companyName = ''; this.toast.show('Company saved.'); this.showCompanies(); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
  importCsv(event: Event) {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) return;
    this.api.importProspects(file).subscribe({
      next: result => { this.toast.show(`Imported ${result.created}. ${result.failed ? result.failed + ' rows need a look.' : ''}`); this.refresh.bump(); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
}
