import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { AuthenticationService } from './auth/authentication.service';

@Component({
  imports: [RouterLink, RouterOutlet],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  private readonly authentication = inject(AuthenticationService);
  protected readonly router = inject(Router);
  protected readonly title = signal('frontend');

  protected get showPasswordLink(): boolean {
    return (
      this.authentication.getAccessToken() !== null &&
      !this.router.url.startsWith('/change-password')
    );
  }
}
