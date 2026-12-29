import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { OperatorService } from './operator.service';

export const organizationInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith('/api/')) {
    return next(request);
  }
  const organization = inject(OperatorService).current();
  return next(request.clone({ setHeaders: { organization } }));
};
