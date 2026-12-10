import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    title: 'Ejemplos · Asistente de Lógica UOC',
    loadComponent: () => import('./pages/examples-page').then((m) => m.ExamplesPage),
  },
  {
    path: 'enunciados',
    title: 'Enunciados · Asistente de Lógica UOC',
    loadComponent: () => import('./pages/formulas-page').then((m) => m.FormulasPage),
  },
  {
    path: 'tablas',
    title: 'Tablas de verdad · Asistente de Lógica UOC',
    loadComponent: () => import('./pages/truth-table-page').then((m) => m.TruthTablePage),
  },
  {
    path: 'formas-normales',
    title: 'Formas normales · Asistente de Lógica UOC',
    loadComponent: () => import('./pages/normal-form-page').then((m) => m.NormalFormPage),
  },
  {
    path: 'resolucion',
    title: 'Resolución · Asistente de Lógica UOC',
    loadComponent: () => import('./pages/resolution-page').then((m) => m.ResolutionPage),
  },
  {
    path: 'deduccion',
    title: 'Deducción natural · Asistente de Lógica UOC',
    loadComponent: () => import('./pages/deduction-page').then((m) => m.DeductionPage),
  },
  {
    path: 'como-funciona',
    title: 'Cómo funciona · Asistente de Lógica UOC',
    loadComponent: () => import('./pages/help-page').then((m) => m.HelpPage),
  },
  { path: '**', redirectTo: '' },
];
