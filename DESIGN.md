---
name: FounderCRM
description: The CRM you never have to update.
colors:
  ink: "#0F172A"
  muted: "#64748B"
  faint: "#94A3B8"
  canvas: "#FFFFFF"
  surface: "#F8FAFC"
  subtle: "#F1F5F9"
  line: "#E2E8F0"
  accent: "#2563EB"
  accent-hover: "#1D4ED8"
  accent-soft: "#EFF6FF"
  accent-line: "#BFDBFE"
  danger: "#DC2626"
  danger-soft: "#FEF2F2"
  danger-line: "#FECACA"
  warn: "#D97706"
  warn-text: "#92400E"
  warn-soft: "#FFFBEB"
  warn-line: "#FDE68A"
  ok: "#16A34A"
  ok-text: "#15803D"
  ok-soft: "#F0FDF4"
  ok-line: "#BBF7D0"
typography:
  headline:
    fontFamily: "Inter, Segoe UI, sans-serif"
    fontSize: "24px"
    fontWeight: 600
    lineHeight: 1.2
    letterSpacing: "-0.02em"
  title:
    fontFamily: "Inter, Segoe UI, sans-serif"
    fontSize: "16px"
    fontWeight: 600
    lineHeight: 1.3
    letterSpacing: "-0.02em"
  body:
    fontFamily: "Inter, Segoe UI, sans-serif"
    fontSize: "14px"
    fontWeight: 400
    lineHeight: 1.45
  label:
    fontFamily: "Inter, Segoe UI, sans-serif"
    fontSize: "12px"
    fontWeight: 600
    lineHeight: 1.3
    letterSpacing: "0.04em"
rounded:
  sm: "6px"
  md: "8px"
  lg: "10px"
  pill: "999px"
spacing:
  xs: "4px"
  sm: "8px"
  md: "12px"
  lg: "16px"
  xl: "20px"
components:
  button-primary:
    backgroundColor: "{colors.accent}"
    textColor: "{colors.canvas}"
    rounded: "{rounded.sm}"
    padding: "6px 10px"
    height: "32px"
  button-primary-hover:
    backgroundColor: "{colors.accent-hover}"
    textColor: "{colors.canvas}"
    rounded: "{rounded.sm}"
    padding: "6px 10px"
    height: "32px"
  button-ghost:
    backgroundColor: "{colors.canvas}"
    textColor: "{colors.ink}"
    rounded: "{rounded.sm}"
    padding: "6px 10px"
    height: "32px"
  input:
    backgroundColor: "{colors.canvas}"
    textColor: "{colors.ink}"
    rounded: "{rounded.sm}"
    padding: "7px 9px"
  card:
    backgroundColor: "{colors.canvas}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    padding: "12px 14px"
---

# Design System: FounderCRM

## Overview

**Creative North Star: "Relationship OS and Sales Command Center"**

FounderCRM is a light operating surface for one founder selling. The screen should make the next action obvious: who it is for, why it matters, and what to do. Density is closer to a working desk than a marketing page. White and cool gray carry the structure. Blue is reserved for the thing the founder can act on.

The system is deliberately not a dark-sidebar dashboard and not another product's chrome. Color earns its place only when it names a status: red for overdue, amber for due today, blue for active, green for completed or confirmed.

**Key Characteristics:**

- Light canvas, thin borders, almost no shadow
- Compact type, 13–14px in tables and rows
- One primary action per row
- Status is a word plus a color, never a color alone
- Records open in place when a drawer is enough

## Colors

The palette is cool and quiet. Blue is the only brand accent. Red, amber, and green are status, not decoration.

### Primary

- **Action Blue** (#2563EB): Primary buttons, active navigation, links, and the open-task column. Hover is #1D4ED8. Pale fill is #EFF6FF.

### Neutral

- **Ink** (#0F172A): Primary text.
- **Slate** (#64748B): Secondary text and metadata.
- **Canvas** (#FFFFFF): Page background and card interiors.
- **Surface** (#F8FAFC): Column wells, table headers, and inset rows.
- **Line** (#E2E8F0): Borders and dividers.

### Named Rules

**The Status, Not Decoration Rule.** Red means overdue or destructive. Amber means due today or waiting. Blue means active or actionable. Green means completed or a meeting that is only local until Google is connected. Gray is informational.

**The Rare Blue Rule.** Blue marks selection and the primary action. It does not fill large page regions.

## Typography

**Body Font:** Inter, with Segoe UI and sans-serif as fallbacks.

**Character:** Compact and even. Headlines are short. Metadata is smaller and quieter, not a second voice.

### Hierarchy

- **Headline** (600, 24px, 1.2): Page title only. No display sizes inside the app.
- **Title** (600, 16px, 1.3): Section titles.
- **Body** (400, 14px, 1.45): Reading text. Table and row text may drop to 13px.
- **Label** (600, 12px, 0.04em tracking, often uppercase): Table headers, navigation group labels, and badges.

### Named Rules

**The No Billboard Rule.** The application does not use oversized display headings.

## Layout

The shell is a 232px light sidebar and a top bar. Pages use a 16/20px inset. Home is a four-up metric row and a two-column body. Contacts and deals are tables or boards with a drawer. Inbox is three panes. Calendar is a grid, and Tasks is three columns.

Spacing steps are 4, 8, 12, 16, and 20px. Related lines sit tight. Sections separate by 16–18px. Below 1100px, multi-column regions stack. Below 860px, the sidebar becomes an overlay and inbox collapses to one column. Task columns stack in urgency order: overdue, open, meetings.

## Elevation & Depth

Depth comes from borders and a one-step surface change, not from shadow. The only shadows are a 1px resting shadow on menus and a soft side shadow on drawers that cover the page.

### Shadow Vocabulary

- **Menu** (`0 1px 2px rgba(15, 23, 42, 0.05)`): Menus and popovers.
- **Drawer** (`-8px 0 24px rgba(15, 23, 42, 0.06)`): Panels that overlay the workspace.

### Named Rules

**The Flat-By-Default Rule.** Resting cards, tables, and columns do not float. A border is enough.

## Shapes

Corners are 6–8px on controls and 8–10px on panels. Badges and completion controls are pills. Borders are 1px and neutral unless the region itself is a status column.

## Components

### Buttons

- **Shape:** 7px radius, 32px height, 13px type.
- **Primary:** Action blue, white text.
- **Hover / Focus:** Primary darkens to #1D4ED8. Every control shows a 2px blue focus ring on `:focus-visible`.
- **Ghost:** White, ink text, line border. Destructive actions sit in an overflow menu, not as a row of red buttons.

### Chips

- **Style:** 11px, pill, pale fill with a darker label.
- **State:** Overdue uses danger pale and danger text. Due today uses amber pale and amber text. Meetings and links use blue pale.

### Cards / Containers

- **Corner Style:** 8px.
- **Background:** White on a white or pale status well.
- **Shadow Strategy:** None at rest.
- **Border:** 1px line, or the status border on a task column.
- **Internal Padding:** 8–14px.

### Inputs / Fields

- **Style:** White, 1px line, 7px radius.
- **Focus:** The global focus ring.
- **Error:** Pale danger fill, danger text, a sentence that says what failed.

### Navigation

Light sidebar. Active item is pale blue with blue text. The mobile sidebar is off-canvas until the menu button opens it.

### Task completion

A 32px outlined check. Hover turns it green. The accessible name is "Mark task complete." Completed rows show a green check and the word completed in context.

## Do's and Don'ts

### Do

- **Do** keep page backgrounds white and secondary regions on #F8FAFC.
- **Do** put the next action in the row, and secondary actions in an overflow menu.
- **Do** name status in text as well as color.
- **Do** say when a meeting or email stayed inside FounderCRM.

### Don't

- **Don't** use a dark sidebar, a cream canvas, or a copper primary button.
- **Don't** borrow another product's navigation, palette, or component shapes.
- **Don't** fill a whole task card with solid red, blue, or green.
- **Don't** invent lead scores, owners, or timeline events the API did not return.
- **Don't** imply a demo email was delivered or a local meeting was written to Google.
