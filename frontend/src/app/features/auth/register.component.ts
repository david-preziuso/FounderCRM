import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { messageOf } from '../../core/format';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <div class="auth-shell">
      <section class="auth-story">
        <a class="brand" routerLink="/login"><span class="brand-mark">F</span><span class="brand-name">FounderCRM</span></a>
        <div>
          <h1>Start with one workspace.</h1>
          <p>Add a prospect, skip the integrations, and land on a briefing that only talks about records you actually have.</p>
        </div>
        <p>Prefer to look around first? The demo is one click from the sign-in page.</p>
      </section>
      <section class="auth-panel">
        <form class="auth-card" [formGroup]="form" (ngSubmit)="submit()">
          <p class="eyebrow">Create account</p>
          <h2 style="margin:6px 0 16px">Name the workspace</h2>
          <label class="field">Your name<input formControlName="fullName" required></label>
          <label class="field" style="margin-top:10px">Work email<input formControlName="email" type="email" required></label>
          <label class="field" style="margin-top:10px">Password<input formControlName="password" type="password" minlength="8" required></label>
          <label class="field" style="margin-top:10px">Workspace name<input formControlName="workspaceName" required></label>
          @if (error()) { <p class="error-box" style="margin-top:12px">{{ error() }}</p> }
          <button class="btn btn-primary" style="width:100%; justify-content:center; margin-top:16px" [disabled]="form.invalid || busy()">Create workspace</button>
          <p class="meta" style="margin-top:14px">Already have an account? <a routerLink="/login">Sign in</a></p>
        </form>
      </section>
    </div>
  `
})
export class RegisterComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  private fb = inject(FormBuilder);
  busy = signal(false);
  error = signal<string | null>(null);
  form = this.fb.nonNullable.group({
    fullName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    workspaceName: ['', Validators.required]
  });

  submit() {
    if (this.form.invalid) return;
    this.busy.set(true);
    this.auth.register(this.form.getRawValue()).subscribe({
      next: () => this.router.navigateByUrl('/onboarding'),
      error: err => { this.busy.set(false); this.error.set(messageOf(err)); }
    });
  }
}
