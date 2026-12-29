import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { OperatorKey, OperatorService } from './core/operator.service';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {
  protected readonly operators = inject(OperatorService);

  protected selectOperator(event: Event): void {
    this.operators.select((event.target as HTMLSelectElement).value as OperatorKey);
  }
}
