import { HttpErrorResponse } from '@angular/common/http';

export function problemDetail(error: unknown): string {
  if (error instanceof HttpErrorResponse && typeof error.error?.detail === 'string') {
    return error.error.detail;
  }
  return 'The server could not process the request. Please try again.';
}
