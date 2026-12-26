import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  protected readonly links = [
    { path: '/customers', label: 'Clients' },
    { path: '/products', label: 'Produits' },
    { path: '/bills', label: 'Factures' },
    { path: '/chat', label: 'Assistant IA' }
  ];
}
