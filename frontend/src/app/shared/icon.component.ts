import { Component, Input } from '@angular/core';

const ICONS: Record<string, string> = {
  dashboard: 'M4 4h7v7H4zM13 4h7v4h-7zM13 10h7v10h-7zM4 13h7v7H4z',
  people: 'M16 21v-2a4 4 0 0 0-4-4H7a4 4 0 0 0-4 4v2M9.5 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM22 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75',
  pipeline: 'M4 5h6v14H4zM14 5h6v7h-6zM14 14h6v5h-6z',
  inbox: 'M4 6h16v12H4zM4 7l8 6 8-6',
  spark: 'M12 3l1.5 5.2L19 9.5 13.5 11 12 16.5 10.5 11 5 9.5l5.5-1.3z',
  calendar: 'M7 3v3M17 3v3M4 8h16M5 5h14a1 1 0 0 1 1 1v13H4V6a1 1 0 0 1 1-1z',
  settings: 'M12 15.5a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7zM12 3v2.2M12 18.8V21M4.8 6.2l1.6 1.6M17.6 16.2l1.6 1.6M3 12h2.2M18.8 12H21M4.8 17.8l1.6-1.6M17.6 7.8l1.6-1.6',
  search: 'M11 19a8 8 0 1 1 0-16 8 8 0 0 1 0 16zM21 21l-4.2-4.2',
  plus: 'M12 5v14M5 12h14',
  bell: 'M6 9a6 6 0 1 1 12 0c0 7 3 7 3 7H3s3 0 3-7zM10 19a2 2 0 0 0 4 0',
  check: 'M5 12.5l4.2 4.2L19 7',
  'check-circle': 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM8.2 12.2l2.3 2.3 5.3-5.5',
  alert: 'M12 8.5v4.5M12 16.5h.01M10.3 4.2 2.4 18.2A2 2 0 0 0 4.1 21h15.8a2 2 0 0 0 1.7-2.8L13.7 4.2a2 2 0 0 0-3.4 0z',
  clock: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 7.5V12l3 2',
  x: 'M6 6l12 12M18 6L6 18',
  menu: 'M4 7h16M4 12h16M4 17h16',
  logout: 'M9 6H5v12h4M10 12h10M16 8l4 4-4 4'
};

@Component({
  selector: 'app-icon',
  standalone: true,
  template: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path [attr.d]="path"/></svg>`,
  styles: [':host{display:inline-flex;line-height:0} svg{width:1em;height:1em}']
})
export class IconComponent {
  @Input({ required: true }) name = 'search';
  get path() { return ICONS[this.name] ?? ICONS['search']; }
}
