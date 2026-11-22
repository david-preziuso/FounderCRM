import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import {
  CalendarEvent, ChatResponse, Company, Connection, Dashboard, Draft, EmailMessage, EmailThread,
  Insight, Me, Member, Opportunity, OpportunityInput, Page, Pipeline, Prospect, ProspectDetail,
  ProspectInput, Recommendation, SyncResult, Task, TaskInput, Workspace
} from './models';

function params(values: Record<string, string | number | boolean | null | undefined>): HttpParams {
  let result = new HttpParams();
  for (const [key, value] of Object.entries(values)) {
    if (value !== undefined && value !== null && value !== '') {
      result = result.set(key, String(value));
    }
  }
  return result;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  login(email: string, password: string) {
    return this.http.post<Me>('/api/auth/login', { email, password });
  }
  register(body: { email: string; password: string; fullName: string; workspaceName: string }) {
    return this.http.post<Me>('/api/auth/register', body);
  }
  demo() { return this.http.post<Me>('/api/auth/demo', {}); }
  logout() { return this.http.post<void>('/api/auth/logout', {}); }
  me() { return this.http.get<Me>('/api/auth/me'); }
  updateProfile(fullName: string, password?: string | null) {
    return this.http.put<Me>('/api/auth/profile', { fullName, password: password || null });
  }

  createWorkspace(name: string) { return this.http.post<Workspace>('/api/workspaces', { name }); }
  updateWorkspace(name: string, onboardingCompleted?: boolean) {
    return this.http.put<Workspace>('/api/workspaces/current', { name, onboardingCompleted });
  }
  members() { return this.http.get<Member[]>('/api/workspaces/current/members'); }

  companies() { return this.http.get<Company[]>('/api/companies'); }
  createCompany(body: { name: string; industry?: string | null; website?: string | null; location?: string | null; notes?: string | null }) {
    return this.http.post<Company>('/api/companies', body);
  }
  prospects(query: Record<string, string | number | boolean | null | undefined>) {
    return this.http.get<Page<Prospect>>('/api/prospects', { params: params(query) });
  }
  prospect(id: string) { return this.http.get<ProspectDetail>(`/api/prospects/${id}`); }
  createProspect(body: ProspectInput) { return this.http.post<Prospect>('/api/prospects', body); }
  updateProspect(id: string, body: ProspectInput) { return this.http.put<Prospect>(`/api/prospects/${id}`, body); }
  archiveProspect(id: string) { return this.http.post<Prospect>(`/api/prospects/${id}/archive`, {}); }
  deleteProspect(id: string) { return this.http.delete<void>(`/api/prospects/${id}`); }
  addNote(id: string, body: string) { return this.http.post(`/api/prospects/${id}/notes`, { body }); }
  importProspects(file: File) {
    const data = new FormData();
    data.append('file', file);
    return this.http.post<{ created: number; failed: number; errors: string[] }>('/api/prospects/import', data);
  }
  duplicates() { return this.http.get<{ reason: string; prospects: Prospect[] }[]>('/api/prospects/duplicates'); }
  insight(id: string) { return this.http.get<Insight>(`/api/prospects/${id}/insight`); }

  pipeline(q?: string) { return this.http.get<Pipeline>('/api/pipeline', { params: params({ q }) }); }
  opportunity(id: string) { return this.http.get<Opportunity>(`/api/opportunities/${id}`); }
  createOpportunity(body: OpportunityInput) { return this.http.post<Opportunity>('/api/opportunities', body); }
  updateOpportunity(id: string, body: OpportunityInput) { return this.http.put<Opportunity>(`/api/opportunities/${id}`, body); }
  changeStage(id: string, stageId: string) { return this.http.patch<Opportunity>(`/api/opportunities/${id}/stage`, { stageId }); }
  deleteOpportunity(id: string) { return this.http.delete<void>(`/api/opportunities/${id}`); }

  dashboard() { return this.http.get<Dashboard>('/api/dashboard'); }

  tasks(status?: string) { return this.http.get<Task[]>('/api/tasks', { params: params({ status }) }); }
  createTask(body: TaskInput) { return this.http.post<Task>('/api/tasks', body); }
  completeTask(id: string) { return this.http.post<Task>(`/api/tasks/${id}/complete`, {}); }
  deleteTask(id: string) { return this.http.delete<void>(`/api/tasks/${id}`); }

  threads() { return this.http.get<EmailThread[]>('/api/emails/threads'); }
  thread(id: string) { return this.http.get<{ thread: EmailThread; messages: EmailMessage[] }>(`/api/emails/threads/${id}`); }
  emailConnection() { return this.http.get<Connection>('/api/emails/connection'); }
  syncEmail() { return this.http.post<SyncResult>('/api/emails/sync', {}); }
  disconnectEmail() { return this.http.post<void>('/api/emails/disconnect', {}); }
  draftEmail(prospectId: string, instruction?: string) {
    return this.http.post<Draft>('/api/emails/draft', { prospectId, instruction });
  }
  sendEmail(body: { prospectId: string; subject: string; body: string; confirm: boolean }) {
    return this.http.post<{ sent: boolean; message: string }>('/api/emails/send', body);
  }
  saveDraft(body: { prospectId: string; subject: string; body: string; confirm: boolean }) {
    return this.http.post<{ sent: boolean; message: string }>('/api/emails/drafts', body);
  }

  events(range?: { from?: string; to?: string }) {
    return this.http.get<CalendarEvent[]>('/api/calendar/events', { params: params(range ?? {}) });
  }
  createEvent(body: { title: string; description?: string | null; location?: string | null; startsAt: string; endsAt: string; prospectId?: string | null; opportunityId?: string | null; confirm: boolean }) {
    return this.http.post<CalendarEvent>('/api/calendar/events', body);
  }
  calendarConnection() { return this.http.get<Connection>('/api/calendar/connection'); }
  syncCalendar() { return this.http.post<SyncResult>('/api/calendar/sync', {}); }
  disconnectCalendar() { return this.http.post<void>('/api/calendar/disconnect', {}); }

  recommendations(status = 'PENDING') { return this.http.get<Recommendation[]>('/api/recommendations', { params: params({ status }) }); }
  prospectRecommendations(id: string) { return this.http.get<Recommendation[]>(`/api/recommendations/prospect/${id}`); }
  generateRecommendations() { return this.http.post<{ created: number; pending: number }>('/api/recommendations/generate', {}); }
  acceptRecommendation(id: string, dueAt?: string | null) {
    return this.http.post<Recommendation>(`/api/recommendations/${id}/accept`, dueAt ? { dueAt } : {});
  }
  dismissRecommendation(id: string) { return this.http.post<Recommendation>(`/api/recommendations/${id}/dismiss`, {}); }

  chat(message: string, conversationId?: string | null) {
    return this.http.post<ChatResponse>('/api/assistant/chat', { message, conversationId: conversationId || null });
  }
  conversations() { return this.http.get<{ id: string; title: string; updatedAt: string }[]>('/api/assistant/conversations'); }
  conversation(id: string) { return this.http.get<{ id: string; role: string; content: string; createdAt: string }[]>(`/api/assistant/conversations/${id}`); }

  notifications() { return this.http.get<{ id: string; title: string; body?: string | null; readAt?: string | null; createdAt: string }[]>('/api/notifications'); }
  unread() { return this.http.get<{ count: number }>('/api/notifications/unread-count'); }
  readNotification(id: string) { return this.http.post(`/api/notifications/${id}/read`, {}); }
  search(q: string) {
    return this.http.get<{ prospects: Hit[]; companies: Hit[]; opportunities: Hit[] }>('/api/search', { params: params({ q }) });
  }
  googleStart(provider: 'gmail' | 'calendar') {
    return this.http.get<{ authorizationUrl: string }>('/api/integrations/google/start', { params: params({ provider }) });
  }
}

export interface Hit { type: string; id: string; title: string; subtitle?: string | null; }
