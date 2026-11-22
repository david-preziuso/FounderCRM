import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { messageOf } from '../../core/format';
import { Connection, Member } from '../../core/models';
import { ToastService } from '../../core/toast.service';

@Component({
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <header class="page-head"><div><p class="eyebrow">Workspace</p><h1>Settings</h1><p class="lede">Profile, membership, and the connections FounderCRM is allowed to use.</p></div></header>
    <div class="layout-2">
      <section class="card">
        <h2>Profile</h2>
        <form [formGroup]="profile" (ngSubmit)="saveProfile()" style="margin-top:12px">
          <label class="field">Name<input formControlName="fullName"></label>
          <label class="field" style="margin-top:8px">New password<input formControlName="password" type="password" placeholder="Leave blank to keep the current password"></label>
          <button class="btn btn-primary" style="margin-top:12px">Save profile</button>
        </form>
      </section>
      <section class="card">
        <h2>Workspace</h2>
        <form [formGroup]="workspace" (ngSubmit)="saveWorkspace()" style="margin-top:12px">
          <label class="field">Name<input formControlName="name"></label>
          <button class="btn btn-ghost" style="margin-top:12px">Rename</button>
        </form>
        <h3 style="margin-top:16px">Members</h3>
        @for (member of members(); track member.userId) { <div class="list-row"><span>{{ member.fullName }}</span><span class="meta">{{ member.role }}</span></div> }
      </section>
    </div>
    <section class="card" style="margin-top:14px">
      <h2>Integrations</h2>
      <p class="lede">Leave these disconnected to stay in demo mode. Live Gmail, Calendar, and OpenAI are optional and configured with environment variables.</p>
      <div class="list-row"><div><strong>Gmail</strong><div class="meta">{{ mail()?.status }} · {{ mail()?.accountEmail || 'No account' }} {{ mail()?.lastError || '' }}</div></div>
        <span class="row-actions"><button class="btn btn-ghost btn-small" (click)="connect('gmail')">Connect</button><button class="btn btn-ghost btn-small" (click)="disconnectMail()">Disconnect</button></span></div>
      <div class="list-row"><div><strong>Google Calendar</strong><div class="meta">{{ calendar()?.status }} · {{ calendar()?.accountEmail || 'No account' }} {{ calendar()?.lastError || '' }}</div></div>
        <span class="row-actions"><button class="btn btn-ghost btn-small" (click)="connect('calendar')">Connect</button><button class="btn btn-ghost btn-small" (click)="disconnectCalendar()">Disconnect</button></span></div>
      <p class="meta">Demo login: alex&#64;lumenpath.dev / demo1234</p>
    </section>
  `
})
export class SettingsComponent {
  private api = inject(ApiService);
  private auth = inject(AuthService);
  private toast = inject(ToastService);
  private fb = inject(FormBuilder);
  members = signal<Member[]>([]);
  mail = signal<Connection | null>(null);
  calendar = signal<Connection | null>(null);
  profile = this.fb.nonNullable.group({ fullName: [this.auth.user()?.fullName ?? '', Validators.required], password: [''] });
  workspace = this.fb.nonNullable.group({ name: [this.auth.currentWorkspace()?.name ?? '', Validators.required] });

  constructor() {
    this.api.members().subscribe({ next: rows => this.members.set(rows), error: () => undefined });
    this.api.emailConnection().subscribe({ next: value => this.mail.set(value), error: () => undefined });
    this.api.calendarConnection().subscribe({ next: value => this.calendar.set(value), error: () => undefined });
  }

  saveProfile() {
    const value = this.profile.getRawValue();
    this.api.updateProfile(value.fullName, value.password || null).subscribe({
      next: me => { this.auth.apply(me); this.toast.show('Profile saved.'); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
  saveWorkspace() {
    this.api.updateWorkspace(this.workspace.controls.name.value).subscribe({
      next: updated => { this.auth.replaceWorkspace(updated); this.toast.show('Workspace renamed.'); },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
  connect(provider: 'gmail' | 'calendar') {
    this.api.googleStart(provider).subscribe({
      next: result => { window.location.href = result.authorizationUrl; },
      error: err => this.toast.show(messageOf(err), 'err')
    });
  }
  disconnectMail() { this.api.disconnectEmail().subscribe({ next: () => { this.toast.show('Gmail disconnected.'); this.api.emailConnection().subscribe(value => this.mail.set(value)); }, error: err => this.toast.show(messageOf(err), 'err') }); }
  disconnectCalendar() { this.api.disconnectCalendar().subscribe({ next: () => { this.toast.show('Calendar disconnected.'); this.api.calendarConnection().subscribe(value => this.calendar.set(value)); }, error: err => this.toast.show(messageOf(err), 'err') }); }
}
