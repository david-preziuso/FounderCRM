CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE workspaces (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    owner_id UUID NOT NULL REFERENCES users (id),
    onboarding_completed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE workspace_memberships (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_membership UNIQUE (workspace_id, user_id)
);

CREATE INDEX idx_memberships_user ON workspace_memberships (user_id);

CREATE TABLE companies (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    industry VARCHAR(255),
    website VARCHAR(255),
    location VARCHAR(255),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_companies_workspace ON companies (workspace_id);

CREATE TABLE prospects (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    company_id UUID REFERENCES companies (id) ON DELETE SET NULL,
    owner_id UUID REFERENCES users (id) ON DELETE SET NULL,
    first_name VARCHAR(255) NOT NULL,
    last_name VARCHAR(255) NOT NULL,
    email VARCHAR(255),
    phone VARCHAR(255),
    job_title VARCHAR(255),
    industry VARCHAR(255),
    website VARCHAR(255),
    location VARCHAR(255),
    lead_source VARCHAR(255),
    relationship_status VARCHAR(255) NOT NULL,
    notes TEXT,
    archived BOOLEAN NOT NULL DEFAULT FALSE,
    last_contacted_at TIMESTAMPTZ,
    last_activity_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_prospects_workspace ON prospects (workspace_id);
CREATE INDEX idx_prospects_email ON prospects (workspace_id, email);
CREATE INDEX idx_prospects_company ON prospects (company_id);

CREATE TABLE prospect_tags (
    prospect_id UUID NOT NULL REFERENCES prospects (id) ON DELETE CASCADE,
    tag VARCHAR(255) NOT NULL,
    PRIMARY KEY (prospect_id, tag)
);

CREATE TABLE pipeline_stages (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    position INTEGER NOT NULL,
    probability INTEGER NOT NULL,
    closed_state VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_stage_position UNIQUE (workspace_id, position)
);

CREATE INDEX idx_stages_workspace ON pipeline_stages (workspace_id);

CREATE TABLE opportunities (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    company_id UUID REFERENCES companies (id) ON DELETE SET NULL,
    stage_id UUID NOT NULL REFERENCES pipeline_stages (id),
    owner_id UUID REFERENCES users (id) ON DELETE SET NULL,
    name VARCHAR(255) NOT NULL,
    value_cents BIGINT NOT NULL DEFAULT 0,
    expected_close_date DATE,
    probability INTEGER,
    description TEXT,
    last_activity_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_value_nonnegative CHECK (value_cents >= 0)
);

CREATE INDEX idx_opportunities_workspace ON opportunities (workspace_id);
CREATE INDEX idx_opportunities_stage ON opportunities (stage_id);

CREATE TABLE opportunity_prospects (
    opportunity_id UUID NOT NULL REFERENCES opportunities (id) ON DELETE CASCADE,
    prospect_id UUID NOT NULL REFERENCES prospects (id) ON DELETE CASCADE,
    PRIMARY KEY (opportunity_id, prospect_id)
);

CREATE TABLE activities (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    prospect_id UUID REFERENCES prospects (id) ON DELETE CASCADE,
    opportunity_id UUID REFERENCES opportunities (id) ON DELETE SET NULL,
    actor_id UUID REFERENCES users (id) ON DELETE SET NULL,
    type VARCHAR(255) NOT NULL,
    title VARCHAR(255) NOT NULL,
    body TEXT,
    occurred_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_activities_workspace_time ON activities (workspace_id, occurred_at DESC);
CREATE INDEX idx_activities_prospect ON activities (prospect_id);

CREATE TABLE email_connections (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    provider VARCHAR(255) NOT NULL,
    account_email VARCHAR(255),
    status VARCHAR(255) NOT NULL,
    scopes TEXT,
    access_token_enc TEXT,
    refresh_token_enc TEXT,
    token_expires_at TIMESTAMPTZ,
    last_error VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_email_connections_workspace ON email_connections (workspace_id);

CREATE TABLE email_threads (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    prospect_id UUID REFERENCES prospects (id) ON DELETE SET NULL,
    provider VARCHAR(255) NOT NULL,
    provider_thread_id VARCHAR(255),
    subject VARCHAR(500) NOT NULL,
    snippet TEXT,
    last_message_at TIMESTAMPTZ,
    unanswered BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_email_threads_workspace ON email_threads (workspace_id, last_message_at DESC);
CREATE INDEX idx_email_threads_prospect ON email_threads (prospect_id);

CREATE TABLE email_messages (
    id UUID PRIMARY KEY,
    thread_id UUID NOT NULL REFERENCES email_threads (id) ON DELETE CASCADE,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    provider_message_id VARCHAR(255),
    from_email VARCHAR(255) NOT NULL,
    from_name VARCHAR(255),
    to_emails TEXT,
    direction VARCHAR(255) NOT NULL,
    subject VARCHAR(500),
    body_text TEXT NOT NULL,
    delivery_state VARCHAR(255) NOT NULL,
    sent_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_email_messages_thread ON email_messages (thread_id, sent_at);
CREATE UNIQUE INDEX uq_email_provider_message
    ON email_messages (workspace_id, provider_message_id)
    WHERE provider_message_id IS NOT NULL;

CREATE TABLE calendar_connections (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    provider VARCHAR(255) NOT NULL,
    account_email VARCHAR(255),
    status VARCHAR(255) NOT NULL,
    scopes TEXT,
    access_token_enc TEXT,
    refresh_token_enc TEXT,
    token_expires_at TIMESTAMPTZ,
    last_error VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_calendar_connections_workspace ON calendar_connections (workspace_id);

CREATE TABLE calendar_events (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    prospect_id UUID REFERENCES prospects (id) ON DELETE SET NULL,
    opportunity_id UUID REFERENCES opportunities (id) ON DELETE SET NULL,
    provider VARCHAR(255) NOT NULL,
    provider_event_id VARCHAR(255),
    title VARCHAR(255) NOT NULL,
    description TEXT,
    location VARCHAR(255),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    external_sync BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_events_workspace_start ON calendar_events (workspace_id, starts_at);

CREATE TABLE tasks (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    prospect_id UUID REFERENCES prospects (id) ON DELETE SET NULL,
    opportunity_id UUID REFERENCES opportunities (id) ON DELETE SET NULL,
    owner_id UUID REFERENCES users (id) ON DELETE SET NULL,
    title VARCHAR(255) NOT NULL,
    notes TEXT,
    due_at TIMESTAMPTZ,
    status VARCHAR(255) NOT NULL,
    source VARCHAR(255) NOT NULL,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_tasks_workspace ON tasks (workspace_id, due_at);

CREATE TABLE ai_recommendations (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    type VARCHAR(255) NOT NULL,
    status VARCHAR(255) NOT NULL,
    priority VARCHAR(255) NOT NULL,
    title VARCHAR(255) NOT NULL,
    explanation TEXT NOT NULL,
    evidence TEXT,
    prospect_id UUID REFERENCES prospects (id) ON DELETE SET NULL,
    opportunity_id UUID REFERENCES opportunities (id) ON DELETE SET NULL,
    suggested_stage_id UUID REFERENCES pipeline_stages (id) ON DELETE SET NULL,
    suggested_due_at TIMESTAMPTZ,
    dedupe_key VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_recommendation_dedupe UNIQUE (workspace_id, dedupe_key)
);

CREATE INDEX idx_recommendations_status ON ai_recommendations (workspace_id, status);

CREATE TABLE recommendation_decisions (
    id UUID PRIMARY KEY,
    recommendation_id UUID NOT NULL REFERENCES ai_recommendations (id) ON DELETE CASCADE,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    decision VARCHAR(255) NOT NULL,
    note TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_recommendation_decisions ON recommendation_decisions (recommendation_id);

CREATE TABLE assistant_conversations (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_assistant_conversations ON assistant_conversations (workspace_id, user_id, updated_at DESC);

CREATE TABLE assistant_messages (
    id UUID PRIMARY KEY,
    conversation_id UUID NOT NULL REFERENCES assistant_conversations (id) ON DELETE CASCADE,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    role VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_assistant_messages ON assistant_messages (conversation_id, created_at);

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    body TEXT,
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_notifications_user ON notifications (workspace_id, user_id, created_at DESC);

CREATE TABLE integration_sync_state (
    id UUID PRIMARY KEY,
    workspace_id UUID NOT NULL REFERENCES workspaces (id) ON DELETE CASCADE,
    provider VARCHAR(255) NOT NULL,
    status VARCHAR(255) NOT NULL,
    last_synced_at TIMESTAMPTZ,
    sync_cursor TEXT,
    message VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_sync_provider UNIQUE (workspace_id, provider)
);
