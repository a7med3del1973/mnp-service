import { DatePipe } from '@angular/common';
import { Component, inject, linkedSignal, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
import { PortingRequest } from '../../core/models';
import { OperatorService } from '../../core/operator.service';
import { PortingRequestApi } from '../../core/porting-request.api';
import { problemDetail } from '../../core/problem-detail';

const PAGE_SIZE = 20;

@Component({
  selector: 'app-request-list',
  imports: [DatePipe],
  templateUrl: './request-list.html',
  styleUrl: './request-list.scss',
})
export class RequestList {
  private readonly api = inject(PortingRequestApi);
  protected readonly operators = inject(OperatorService);

  protected readonly page = linkedSignal<string, number>({
    source: this.operators.current,
    computation: () => 0,
  });
  protected readonly requests = rxResource({
    params: () => ({ operator: this.operators.current(), page: this.page() }),
    stream: ({ params }) => this.api.list(params.page, PAGE_SIZE),
  });
  protected readonly busy = signal(false);
  protected readonly actionError = linkedSignal<string, string | null>({
    source: this.operators.current,
    computation: () => null,
  });

  protected readonly problemDetail = problemDetail;

  protected canDecide(request: PortingRequest): boolean {
    return request.status === 'PENDING' && request.donorOrganizationKey === this.operators.current();
  }

  protected refresh(): void {
    this.actionError.set(null);
    this.requests.reload();
  }

  protected decide(request: PortingRequest, action: 'accept' | 'reject'): void {
    this.busy.set(true);
    this.actionError.set(null);
    this.api[action](request.id)
      .pipe(
        finalize(() => {
          this.busy.set(false);
          this.requests.reload();
        }),
      )
      .subscribe({
        error: (error: unknown) => this.actionError.set(problemDetail(error)),
      });
  }
}
