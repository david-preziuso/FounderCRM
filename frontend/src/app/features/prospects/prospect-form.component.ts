import { Component, inject, input, output, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { blankToNull, messageOf } from '../../core/format';
import { Company, Prospect } from '../../core/models';
import { ToastService } from '../../core/toast.service';

@Component({
  selector: 'app-prospect-form',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <form [formGroup]="form" (ngSubmit)="save()">
      <h2>{{ prospect() ? 'Edit prospect' : 'Add prospect' }}</h2>
      <div class="form-grid">
        <label class="field">First name<input formControlName="firstName" required></label>
        <label class="field">Last name<input formControlName="lastName" required></label>
        <label class="field">Email<input formControlName="email" type="email"></label>
        <label class="field">Phone<input formControlName="phone"></label>
        <label class="field">Job title<input formControlName="jobTitle"></label>
        <label class="field">Status
          <select formControlName="relationshipStatus">
            <option>NEW</option><option>ACTIVE</option><option>NURTURING</option><option>CUSTOMER</option><option>ARCHIVED</option>
          </select>
        </label>
        <label class="field">Company
          <select formControlName="companyId">
            <option value="">New or none</option>
            @for (company of companies(); track company.id) {
              <option [value]="company.id">{{ company.name }}</option>
            }
          </select>
        </label>
        <label class="field">New company name<input formControlName="companyName" placeholder="Only if not in the list"></label>
        <label class="field">Lead source<input formControlName="leadSource"></label>
        <label class="field">Location<input formControlName="location"></label>
        <label class="field wide">Tags<input formControlName="tags" placeholder="champion, security"></label>
        <label class="field wide">Notes<textarea formControlName="notes"></textarea></label>
      </div>
      <div class="modal-actions">
        <button type="button" class="btn btn-ghost" (click)="cancel.emit()">Cancel</button>
        <button class="btn btn-primary" [disabled]="form.invalid || saving()">{{ saving() ? 'Saving…' : 'Save prospect' }}</button>
      </div>
    </form>
  `
})
export class ProspectFormComponent {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  private fb = inject(FormBuilder);
  prospect = input<Prospect | null>(null);
  saved = output<Prospect>();
  cancel = output<void>();
  companies = signal<Company[]>([]);
  saving = signal(false);
  form = this.fb.nonNullable.group({
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    email: [''],
    phone: [''],
    jobTitle: [''],
    relationshipStatus: ['NEW', Validators.required],
    companyId: [''],
    companyName: [''],
    leadSource: [''],
    location: [''],
    tags: [''],
    notes: ['']
  });

  constructor() {
    this.api.companies().subscribe({ next: rows => this.companies.set(rows), error: () => undefined });
    queueMicrotask(() => {
      const current = this.prospect();
      if (!current) return;
      this.form.patchValue({
        firstName: current.firstName,
        lastName: current.lastName,
        email: current.email ?? '',
        phone: current.phone ?? '',
        jobTitle: current.jobTitle ?? '',
        relationshipStatus: current.relationshipStatus,
        companyId: current.companyId ?? '',
        companyName: '',
        leadSource: current.leadSource ?? '',
        location: current.location ?? '',
        tags: (current.tags ?? []).join(', '),
        notes: current.notes ?? ''
      });
    });
  }

  save() {
    if (this.form.invalid) return;
    const value = this.form.getRawValue();
    const body = {
      firstName: value.firstName.trim(),
      lastName: value.lastName.trim(),
      email: blankToNull(value.email),
      phone: blankToNull(value.phone),
      jobTitle: blankToNull(value.jobTitle),
      relationshipStatus: value.relationshipStatus,
      companyId: blankToNull(value.companyId),
      companyName: blankToNull(value.companyName),
      leadSource: blankToNull(value.leadSource),
      location: blankToNull(value.location),
      notes: blankToNull(value.notes),
      tags: value.tags.split(',').map(tag => tag.trim()).filter(Boolean)
    };
    this.saving.set(true);
    const request = this.prospect()
      ? this.api.updateProspect(this.prospect()!.id, body)
      : this.api.createProspect(body);
    request.subscribe({
      next: prospect => { this.saving.set(false); this.saved.emit(prospect); },
      error: err => { this.saving.set(false); this.toast.show(messageOf(err), 'err'); }
    });
  }
}
