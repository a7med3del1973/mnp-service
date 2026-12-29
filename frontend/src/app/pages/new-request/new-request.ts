import { Component, inject, linkedSignal, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { PortingRequest } from '../../core/models';
import { OperatorService } from '../../core/operator.service';
import { PortingRequestApi } from '../../core/porting-request.api';
import { problemDetail } from '../../core/problem-detail';

@Component({
  selector: 'app-new-request',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './new-request.html',
  styleUrl: './new-request.scss',
})
export class NewRequest {
  private readonly api = inject(PortingRequestApi);
  protected readonly operators = inject(OperatorService);

  protected readonly form = inject(NonNullableFormBuilder).group({
    phoneNumber: ['', [Validators.required, Validators.pattern(/^01\d{9}$/)]],
  });
  protected readonly sending = signal(false);
  protected readonly created = linkedSignal<string, PortingRequest | null>({
    source: this.operators.current,
    computation: () => null,
  });
  protected readonly error = linkedSignal<string, string | null>({
    source: this.operators.current,
    computation: () => null,
  });

  protected submit(): void {
    if (this.form.invalid || this.sending()) {
      return;
    }
    const operator = this.operators.current();
    this.sending.set(true);
    this.created.set(null);
    this.error.set(null);
    this.api
      .submit(this.form.getRawValue())
      .pipe(finalize(() => this.sending.set(false)))
      .subscribe({
        next: (request) => {
          if (operator === this.operators.current()) {
            this.created.set(request);
            this.form.reset();
          }
        },
        error: (error: unknown) => {
          if (operator === this.operators.current()) {
            this.error.set(problemDetail(error));
          }
        },
      });
  }
}
