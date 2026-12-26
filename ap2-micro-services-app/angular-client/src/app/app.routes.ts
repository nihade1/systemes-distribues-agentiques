import { Routes } from '@angular/router';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'customers' },
  { path: 'customers', title: 'Clients', loadComponent: () => import('./pages/customers').then(m => m.Customers) },
  { path: 'products', title: 'Produits', loadComponent: () => import('./pages/products').then(m => m.Products) },
  { path: 'bills', title: 'Factures', loadComponent: () => import('./pages/bills').then(m => m.Bills) },
  { path: 'chat', title: 'Assistant', loadComponent: () => import('./pages/chat').then(m => m.Chat) },
  { path: '**', redirectTo: 'customers' }
];
