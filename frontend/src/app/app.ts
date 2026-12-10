import { Component, inject } from '@angular/core';
import { API_BASE } from './api/api-base';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  constructor() {
    // A free host puts the API to sleep; wake it while the student reads or types.
    const base = inject(API_BASE);
    if (base) {
      fetch(base + '/actuator/health', { mode: 'no-cors' }).catch(() => undefined);
    }
  }

  protected readonly links = [
    { path: '/', label: 'Ejemplos' },
    { path: '/enunciados', label: 'Enunciados' },
    { path: '/tablas', label: 'Tablas de verdad' },
    { path: '/formas-normales', label: 'Formas normales' },
    { path: '/resolucion', label: 'Resolución' },
    { path: '/deduccion', label: 'Deducción natural' },
    { path: '/como-funciona', label: 'Cómo funciona' },
  ];
}
