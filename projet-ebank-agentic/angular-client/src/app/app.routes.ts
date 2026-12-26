import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'accounts' },
  { path: 'customers', title: 'Clients', loadComponent: () => import('./pages/customers').then(m => m.Customers) },
  { path: 'accounts', title: 'Comptes', loadComponent: () => import('./pages/accounts').then(m => m.Accounts) },
  { path: 'chat', title: 'Assistant', loadComponent: () => import('./pages/chat').then(m => m.Chat) },
  { path: '**', redirectTo: 'accounts' }
];
