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
        <a class="brand" routerLink="/login"><span class="brand-mark">F</span><span><span class="brand-name">FounderCRM</span><span class="brand-tag">For founder-led sales</span></span></a>
        <div>
          <h1>The CRM you never have to update.</h1>
          <p>See who needs a reply, which deals actually moved, and what to do next — from the conversations you already had.</p>
        </div>
        <p>Demo workspace included. No Gmail or OpenAI key required.</p>
      </section>
      <section class="auth-panel">
        <form class="auth-card" [formGroup]="form" (ngSubmit)="submit()">
          <p class="eyebrow">Sign in</p>
          <h2 style="margin:6px 0 16px">Welcome back</h2>
          <label class="field">Email<input formControlName="email" type="email" autocomplete="username" required></label>
          <label class="field" style="margin-top:10px">Password<input formControlName="password" type="password" autocomplete="current-password" required></label>
          @if (error()) { <p class="error-box" style="margin-top:12px">{{ error() }}</p> }
          <button class="btn btn-primary" style="width:100%; justify-content:center; margin-top:16px" [disabled]="busy()">{{ busy() ? 'Signing in…' : 'Sign in' }}</button>
          <button type="button" class="btn btn-ghost" style="width:100%; justify-content:center; margin-top:8px" (click)="demo()" [disabled]="busy()">Try the demo</button>
          <p class="meta" style="margin-top:14px">New here? <a routerLink="/register">Create a workspace</a></p>
        </form>
      </section>
    </div>
  `
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  private fb = inject(FormBuilder);
  busy = signal(false);
  error = signal<string | null>(null);
  form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required]
  });

  submit() {
    if (this.form.invalid) return;
    this.busy.set(true);
    this.error.set(null);
    const { email, password } = this.form.getRawValue();
    this.auth.login(email, password).subscribe({
      next: () => this.afterAuth(),
      error: err => { this.busy.set(false); this.error.set(messageOf(err)); }
    });
  }

  demo() {
    this.busy.set(true);
    this.error.set(null);
    this.auth.demo().subscribe({
      next: () => this.afterAuth(),
      error: err => { this.busy.set(false); this.error.set(messageOf(err)); }
    });
  }

  private afterAuth() {
    const workspace = this.auth.currentWorkspace();
    this.router.navigateByUrl(workspace?.onboardingCompleted === false ? '/onboarding' : '/app/dashboard');
  }
}
