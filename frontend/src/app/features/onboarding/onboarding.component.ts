import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { blankToNull, messageOf } from '../../core/format';
import { ToastService } from '../../core/toast.service';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="page" style="max-width:680px; margin:32px auto">
      <h1>Set up {{ auth.currentWorkspace()?.name }}</h1>
      <div class="steps" style="margin-top:16px" aria-label="Setup progress">
        @for (item of [1,2,3,4]; track item) { <span [class.on]="step() >= item"></span> }
      </div>
      @if (step() === 1) {
        <section class="card">
          <h2>Name the workspace</h2>
          <p class="lede">This is the only required setup. Integrations can wait.</p>
          <label class="field" style="margin-top:12px">Workspace name<input [formControl]="name"></label>
          <button class="btn btn-primary" style="margin-top:12px" (click)="rename()">Continue</button>
        </section>
      }
      @if (step() === 2) {
        <section class="card">
          <h2>Add a first contact</h2>
          <p class="lede">Skip this and import a CSV from Contacts later.</p>
          <form [formGroup]="prospect" style="margin-top:12px" (ngSubmit)="addProspect()">
            <div class="form-grid">
              <label class="field">First name<input formControlName="firstName"></label>
              <label class="field">Last name<input formControlName="lastName"></label>
              <label class="field">Email<input formControlName="email" type="email"></label>
              <label class="field">Company<input formControlName="companyName"></label>
            </div>
            <div class="modal-actions">
              <button type="button" class="btn btn-ghost" (click)="step.set(3)">Skip</button>
              <button class="btn btn-primary" [disabled]="prospect.invalid">Save and continue</button>
            </div>
          </form>
        </section>
      }
      @if (step() === 3) {
        <section class="card">
          <h2>Connect Gmail later</h2>
          <p class="lede">FounderCRM works with the demo mailbox until Google OAuth is configured. You can connect from Settings.</p>
          <div class="modal-actions">
            <a class="btn btn-ghost" routerLink="/app/settings">Open settings</a>
            <button class="btn btn-primary" (click)="step.set(4)">Skip for now</button>
          </div>
        </section>
      }
      @if (step() === 4) {
        <section class="card">
          <h2>You're ready</h2>
          <p class="lede">Home stays quiet until there are conversations and deals to brief you on.</p>
          <button class="btn btn-primary" style="margin-top:12px" (click)="finish()">Enter FounderCRM</button>
        </section>
      }
      @if (error()) { <p class="error-box" style="margin-top:12px">{{ error() }}</p> }
    </div>
  `
})
export class OnboardingComponent {
  auth = inject(AuthService);
  private api = inject(ApiService);
  private router = inject(Router);
  private fb = inject(FormBuilder);
  private toast = inject(ToastService);
  step = signal(1);
  error = signal<string | null>(null);
  name = this.fb.nonNullable.control(this.auth.currentWorkspace()?.name ?? '', Validators.required);
  prospect = this.fb.nonNullable.group({
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    email: [''],
    companyName: ['']
  });

  rename() {
    const workspace = this.auth.currentWorkspace();
    if (!workspace || this.name.invalid) return;
    this.api.updateWorkspace(this.name.value, false).subscribe({
      next: updated => { this.auth.replaceWorkspace(updated); this.step.set(2); },
      error: err => this.error.set(messageOf(err))
    });
  }

  addProspect() {
    if (this.prospect.invalid) return;
    const value = this.prospect.getRawValue();
    this.api.createProspect({
      firstName: value.firstName,
      lastName: value.lastName,
      email: blankToNull(value.email),
      companyName: blankToNull(value.companyName),
      relationshipStatus: 'NEW'
    }).subscribe({
      next: () => { this.toast.show('Contact added.'); this.step.set(3); },
      error: err => this.error.set(messageOf(err))
    });
  }

  finish() {
    const workspace = this.auth.currentWorkspace();
    if (!workspace) return;
    this.api.updateWorkspace(workspace.name, true).subscribe({
      next: updated => {
        this.auth.replaceWorkspace(updated);
        this.router.navigateByUrl('/app/home');
      },
      error: err => this.error.set(messageOf(err))
    });
  }
}
