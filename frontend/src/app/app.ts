import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly links = [
    { path: '/', label: 'Ejemplos' },
    { path: '/enunciados', label: 'Enunciados' },
    { path: '/tablas', label: 'Tablas de verdad' },
    { path: '/formas-normales', label: 'Formas normales' },
    { path: '/resolucion', label: 'Resolución' },
    { path: '/deduccion', label: 'Deducción natural' },
  ];
}
