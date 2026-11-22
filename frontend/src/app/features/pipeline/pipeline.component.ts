import { CdkDragDrop, DragDropModule, transferArrayItem } from '@angular/cdk/drag-drop';
import { Component, effect, inject, signal, untracked } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { blankToNull, messageOf, money } from '../../core/format';
import { Opportunity, Pipeline, Prospect } from '../../core/models';
import { RefreshService } from '../../core/refresh.service';
import { ToastService } from '../../core/toast.service';

@Component({
  standalone: true,
  imports: [DragDropModule, ReactiveFormsModule, RouterLink],
  template: `
    <header class="page-head">
      <div><h1>Deals</h1><p class="lede">{{ pipeline() ? money(pipeline()!.totalPipelineValueCents) + ' open · ' + money(pipeline()!.wonRevenueCents) + ' won' : 'Loading the board' }}</p></div>
      <div class="row-actions"><input placeholder="Filter" [value]="q" (input)="filter($event)" aria-label="Filter opportunities"><button class="btn btn-primary" (click)="openCreate()">New opportunity</button></div>
    </header>
    <div class="tabs">
      <button type="button" [class.on]="view() === 'board'" (click)="view.set('board')">Board</button>
      <button type="button" [class.on]="view() === 'table'" (click)="view.set('table')">Table</button>
    </div>
    @if (error()) { <div class="error-box">{{ error() }}</div> }
    @if (pipeline(); as board) {
      @if (view() === 'table') {
        <div class="table-wrap"><table>
          <thead><tr><th>Opportunity</th><th>Company</th><th>Stage</th><th>Value</th><th>Probability</th><th>Close</th><th>Last activity</th><th></th></tr></thead>
          <tbody>
            @for (deal of flat(board); track deal.id) {
              <tr (click)="inspect.set(deal)">
                <td><strong>{{ deal.name }}</strong>@if (deal.stale) { <div class="meta">Quiet 14+ days</div> }</td>
                <td>{{ deal.companyName || '—' }}</td>
                <td>{{ deal.stageName }}</td>
                <td>{{ money(deal.valueCents) }}</td>
                <td>{{ deal.probability }}%</td>
                <td>{{ deal.expectedCloseDate || '—' }}</td>
                <td>{{ deal.lastActivityAt ? 'Recorded' : '—' }}</td>
                <td (click)="$event.stopPropagation()"><div class="more"><button class="btn btn-ghost btn-small" (click)="menu.set(menu() === deal.id ? null : deal.id)">···</button>
                  @if (menu() === deal.id) { <div class="more-menu"><button type="button" (click)="edit(deal)">Edit</button><button type="button" class="danger" (click)="remove(deal)">Delete</button></div> }
                </div></td>
              </tr>
            }
          </tbody>
        </table></div>
      } @else {
        <div class="kanban" cdkDropListGroup>
          @for (column of board.stages; track column.id) {
            <section class="column">
              <header><strong>{{ column.name }}</strong><span class="meta">{{ column.opportunities.length }} · {{ money(column.totalValueCents) }}</span></header>
              <div cdkDropList [id]="column.id" [cdkDropListData]="column.opportunities" (cdkDropListDropped)="drop($event, column.id)">
                @for (deal of column.opportunities; track deal.id) {
                  <article class="deal" cdkDrag [class.stale]="deal.stale">
                    <button class="linkish" type="button" (click)="inspect.set(deal)">{{ deal.name }}</button>
                    @if (deal.stale) { <span class="badge soon">Quiet 14+ days</span> }
                    <p class="meta">{{ deal.companyName || 'No company' }}{{ deal.prospects[0] ? ' · ' + deal.prospects[0].name : '' }}</p>
                    <p>{{ money(deal.valueCents) }}</p>
                    <div class="more"><button class="btn btn-ghost btn-small" (click)="menu.set(menu() === deal.id ? null : deal.id)">···</button>
                      @if (menu() === deal.id) { <div class="more-menu"><button type="button" (click)="edit(deal)">Edit</button><button type="button" class="danger" (click)="remove(deal)">Delete</button></div> }
                    </div>
                  </article>
                }
              </div>
            </section>
          }
        </div>
      }
      @if (inspect(); as deal) {
        <aside class="record-drawer" role="dialog" aria-label="Opportunity">
          <div class="section-title"><h2>{{ deal.name }}</h2><button class="btn btn-ghost btn-small" (click)="inspect.set(null)">Close</button></div>
          <p>{{ money(deal.valueCents) }} · {{ deal.stageName }} · {{ deal.probability }}%{{ deal.expectedCloseDate ? ' · close ' + deal.expectedCloseDate : '' }}</p>
          <p class="meta">{{ deal.companyName || 'No company' }}{{ deal.stale ? ' · quiet for 14+ days' : '' }}</p>
          @if (deal.description) { <p>{{ deal.description }}</p> }
          @for (person of deal.prospects; track person.id) { <p><a [routerLink]="['/app/contacts', person.id]">{{ person.name }}</a></p> }
          <div class="modal-actions"><button class="btn btn-primary" type="button" (click)="edit(deal)">Edit</button><button class="btn btn-ghost" type="button" (click)="remove(deal)">Delete</button></div>
        </aside>
      }
    }
    @if (editing()) {
      <div class="modal-root" (click)="editing.set(false)"><div class="modal" role="dialog" aria-modal="true" (click)="$event.stopPropagation()">
        <form [formGroup]="form" (ngSubmit)="save()">
          <h2>{{ selected() ? 'Edit opportunity' : 'Create opportunity' }}</h2>
          <div class="form-grid">
            <label class="field wide">Name<input formControlName="name" required></label>
            <label class="field">Value (USD)<input formControlName="dollars" type="number" min="0"></label>
            <label class="field">Stage<select formControlName="stageId">@for (stage of pipeline()?.stages ?? []; track stage.id) { <option [value]="stage.id">{{ stage.name }}</option> }</select></label>
            <label class="field">Close date<input formControlName="expectedCloseDate" type="date"></label>
            <label class="field">Prospect
              <select formControlName="prospectId"><option value="">None</option>@for (person of people(); track person.id) { <option [value]="person.id">{{ person.firstName }} {{ person.lastName }}</option> }</select>
            </label>
            <label class="field wide">Description<textarea formControlName="description"></textarea></label>
          </div>
          <div class="modal-actions"><button type="button" class="btn btn-ghost" (click)="editing.set(false)">Cancel</button><button class="btn btn-primary" [disabled]="form.invalid">Save</button></div>
        </form>
      </div></div>
    }
  `
})
export class PipelineComponent {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  private refresh = inject(RefreshService);
  private route = inject(ActivatedRoute);
  private fb = inject(FormBuilder);
  pipeline = signal<Pipeline | null>(null);
  people = signal<Prospect[]>([]);
  error = signal<string | null>(null);
  editing = signal(false);
  view = signal<'board' | 'table'>('board');
  menu = signal<string | null>(null);
  inspect = signal<Opportunity | null>(null);
  selected = signal<Opportunity | null>(null);
  q = '';
  money = money;
  form = this.fb.nonNullable.group({
    name: ['', Validators.required],
    dollars: [0, Validators.min(0)],
    stageId: ['', Validators.required],
    expectedCloseDate: [''],
    prospectId: [''],
    description: ['']
  });

  constructor() {
    effect(() => { this.refresh.tick(); untracked(() => this.load()); });
    this.api.prospects({ size: 100 }).subscribe({ next: page => this.people.set(page.items), error: () => undefined });
    this.route.queryParamMap.subscribe(params => { if (params.get('create') === '1') this.openCreate(); if (params.get('q')) { this.q = params.get('q')!; this.load(); } });
  }

  load() {
    this.api.pipeline(this.q).subscribe({
      next: board => {
        if (!this.form.controls.stageId.value && board.stages[0]) this.form.controls.stageId.setValue(board.stages[0].id);
        this.pipeline.set(board);
      },
      error: err => this.error.set(messageOf(err))
    });
  }

  flat(board: Pipeline) { return board.stages.flatMap(stage => stage.opportunities); }
  filter(event: Event) { this.q = (event.target as HTMLInputElement).value; this.load(); }
  openCreate() { this.selected.set(null); this.form.patchValue({ name: '', dollars: 0, description: '', prospectId: '', expectedCloseDate: '' }); this.editing.set(true); }
  edit(deal: Opportunity) {
    this.selected.set(deal);
    this.form.patchValue({
      name: deal.name, dollars: deal.valueCents / 100, stageId: deal.stageId,
      expectedCloseDate: deal.expectedCloseDate ?? '', prospectId: deal.prospects[0]?.id ?? '', description: deal.description ?? ''
    });
    this.editing.set(true);
  }
  save() {
    const value = this.form.getRawValue();
    const body = {
      name: value.name.trim(), stageId: value.stageId, valueCents: Math.round(Number(value.dollars) * 100),
      expectedCloseDate: blankToNull(value.expectedCloseDate), description: blankToNull(value.description),
      prospectIds: value.prospectId ? [value.prospectId] : []
    };
    const request = this.selected() ? this.api.updateOpportunity(this.selected()!.id, body) : this.api.createOpportunity(body);
    request.subscribe({
      next: () => { this.editing.set(false); this.toast.show('Opportunity saved.'); this.refresh.bump(); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
  remove(deal: Opportunity) {
    if (!confirm(`Delete ${deal.name}?`)) return;
    this.api.deleteOpportunity(deal.id).subscribe({
      next: () => { this.toast.show('Opportunity deleted.'); this.refresh.bump(); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
  drop(event: CdkDragDrop<Opportunity[]>, stageId: string) {
    if (event.previousContainer === event.container) return;
    const deal = event.previousContainer.data[event.previousIndex];
    transferArrayItem(event.previousContainer.data, event.container.data, event.previousIndex, event.currentIndex);
    this.api.changeStage(deal.id, stageId).subscribe({
      next: () => this.toast.show(`${deal.name} moved.`),
      error: err => { this.toast.show(messageOf(err), 'err'); this.load(); }
    });
  }
}
