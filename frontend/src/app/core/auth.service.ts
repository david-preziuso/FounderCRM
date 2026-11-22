import { Injectable, inject, signal } from '@angular/core';
import { tap } from 'rxjs';
import { ApiService } from './api.service';
import { Me, Workspace } from './models';

const WORKSPACE_KEY = 'fcrm.workspace';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private api = inject(ApiService);
  readonly user = signal<Me | null>(null);
  readonly workspaceId = signal<string | null>(sessionStorage.getItem(WORKSPACE_KEY));

  currentWorkspace(): Workspace | null {
    const me = this.user();
    if (!me) return null;
    return me.workspaces.find(workspace => workspace.id === this.workspaceId()) ?? me.workspaces[0] ?? null;
  }

  apply(me: Me) {
    this.user.set(me);
    const stored = sessionStorage.getItem(WORKSPACE_KEY);
    const match = me.workspaces.find(workspace => workspace.id === stored) ?? me.workspaces[0];
    if (match) this.selectWorkspace(match.id);
  }

  selectWorkspace(id: string) {
    this.workspaceId.set(id);
    sessionStorage.setItem(WORKSPACE_KEY, id);
  }

  replaceWorkspace(workspace: Workspace) {
    const me = this.user();
    if (!me) return;
    this.user.set({
      ...me,
      workspaces: me.workspaces.map(item => item.id === workspace.id ? workspace : item)
    });
  }

  login(email: string, password: string) {
    return this.api.login(email, password).pipe(tap(me => this.apply(me)));
  }
  register(body: { email: string; password: string; fullName: string; workspaceName: string }) {
    return this.api.register(body).pipe(tap(me => this.apply(me)));
  }
  demo() { return this.api.demo().pipe(tap(me => this.apply(me))); }
  bootstrap() { return this.api.me().pipe(tap(me => this.apply(me))); }
  logout() {
    return this.api.logout().pipe(tap(() => this.clear()));
  }
  clear() {
    this.user.set(null);
    this.workspaceId.set(null);
    sessionStorage.removeItem(WORKSPACE_KEY);
  }
}
