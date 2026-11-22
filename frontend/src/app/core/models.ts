export interface Workspace {
  id: string;
  name: string;
  role: string;
  onboardingCompleted: boolean;
}

export interface Me {
  id: string;
  email: string;
  fullName: string;
  workspaces: Workspace[];
}

export interface Member {
  userId: string;
  fullName: string;
  email: string;
  role: string;
}

export interface Company {
  id: string;
  name: string;
  industry?: string | null;
  website?: string | null;
  location?: string | null;
  notes?: string | null;
}

export interface Prospect {
  id: string;
  firstName: string;
  lastName: string;
  email?: string | null;
  phone?: string | null;
  jobTitle?: string | null;
  companyId?: string | null;
  companyName?: string | null;
  industry?: string | null;
  website?: string | null;
  location?: string | null;
  leadSource?: string | null;
  relationshipStatus: string;
  tags: string[];
  notes?: string | null;
  archived: boolean;
  lastContactedAt?: string | null;
  lastActivityAt?: string | null;
  createdAt?: string | null;
  ownerId?: string | null;
  ownerName?: string | null;
}

export interface ProspectInput {
  firstName: string;
  lastName: string;
  email?: string | null;
  phone?: string | null;
  jobTitle?: string | null;
  companyId?: string | null;
  companyName?: string | null;
  industry?: string | null;
  website?: string | null;
  location?: string | null;
  leadSource?: string | null;
  relationshipStatus: string;
  tags?: string[];
  notes?: string | null;
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
}

export interface TimelineItem {
  kind: string;
  title: string;
  body?: string | null;
  occurredAt: string;
  direction?: string | null;
}

export interface LinkedOpportunity {
  id: string;
  name: string;
  stageName: string;
  valueCents: number;
  closedState: string;
}

export interface LinkedTask {
  id: string;
  title: string;
  dueAt?: string | null;
  status: string;
}

export interface LinkedMeeting {
  id: string;
  title: string;
  startsAt: string;
  endsAt: string;
}

export interface ProspectDetail {
  prospect: Prospect;
  opportunities: LinkedOpportunity[];
  timeline: TimelineItem[];
  tasks: LinkedTask[];
  meetings: LinkedMeeting[];
}

export interface Opportunity {
  id: string;
  name: string;
  companyId?: string | null;
  companyName?: string | null;
  stageId: string;
  stageName: string;
  closedState: string;
  stageProbability: number;
  valueCents: number;
  expectedCloseDate?: string | null;
  probability: number;
  ownerId?: string | null;
  ownerName?: string | null;
  description?: string | null;
  lastActivityAt?: string | null;
  stale: boolean;
  prospects: { id: string; name: string; email?: string | null }[];
}

export interface OpportunityInput {
  name: string;
  companyId?: string | null;
  stageId: string;
  prospectIds?: string[];
  valueCents: number;
  expectedCloseDate?: string | null;
  probability?: number | null;
  description?: string | null;
}

export interface StageColumn {
  id: string;
  name: string;
  position: number;
  probability: number;
  closedState: string;
  totalValueCents: number;
  opportunities: Opportunity[];
}

export interface Pipeline {
  stages: StageColumn[];
  totalPipelineValueCents: number;
  openCount: number;
  wonRevenueCents: number;
}

export interface Task {
  id: string;
  title: string;
  notes?: string | null;
  dueAt?: string | null;
  status: string;
  source: string;
  prospectId?: string | null;
  prospectName?: string | null;
  opportunityId?: string | null;
  opportunityName?: string | null;
  overdue: boolean;
}

export interface TaskInput {
  title: string;
  notes?: string | null;
  dueAt?: string | null;
  prospectId?: string | null;
  opportunityId?: string | null;
}

export interface Recommendation {
  id: string;
  type: string;
  status: string;
  priority: string;
  title: string;
  explanation: string;
  evidence?: string | null;
  prospectId?: string | null;
  prospectName?: string | null;
  companyName?: string | null;
  opportunityId?: string | null;
  opportunityName?: string | null;
  suggestedStageId?: string | null;
  suggestedStageName?: string | null;
  suggestedDueAt?: string | null;
}

export interface Dashboard {
  greetingName: string;
  briefing: Recommendation[];
  kpis: {
    activeProspects: number;
    openOpportunities: number;
    pipelineValueCents: number;
    wonRevenueCents: number;
    overdueFollowUps: number;
    upcomingMeetings: number;
  };
  pipeline: { name: string; closedState: string; count: number; valueCents: number }[];
  recentActivity: { id: string; type: string; title: string; body?: string | null; occurredAt: string; prospectId?: string | null }[];
  schedule: { kind: string; id: string; title: string; at: string; overdue: boolean; prospectId?: string | null }[];
}

export interface EmailThread {
  id: string;
  subject: string;
  snippet?: string | null;
  lastMessageAt?: string | null;
  unanswered: boolean;
  prospectId?: string | null;
  prospectName?: string | null;
  companyName?: string | null;
  provider: string;
}

export interface EmailMessage {
  id: string;
  direction: string;
  fromName?: string | null;
  fromEmail: string;
  body: string;
  deliveryState: string;
  sentAt: string;
}

export interface Draft {
  subject: string;
  body: string;
  provider: string;
  sendingAvailable: boolean;
}

export interface CalendarEvent {
  id: string;
  title: string;
  description?: string | null;
  location?: string | null;
  startsAt: string;
  endsAt: string;
  prospectId?: string | null;
  prospectName?: string | null;
  externalSync: boolean;
  provider: string;
}

export interface Insight {
  provider: string;
  summary: string;
  signals: string[];
  nextAction: string;
  stale: boolean;
}

export interface ChatResponse {
  conversationId: string;
  provider: string;
  answer: string;
  actions: { type: string; label: string; prospectId?: string | null; opportunityId?: string | null; recommendationId?: string | null }[];
  messages: { id: string; role: string; content: string; createdAt: string }[];
}

export interface Connection {
  provider: string;
  status: string;
  accountEmail?: string | null;
  lastError?: string | null;
  configured?: boolean;
}

export interface SyncResult {
  status: string;
  message: string;
  lastSyncedAt?: string | null;
  external?: boolean;
}
