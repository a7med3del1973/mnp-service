import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { PagedModel, PortingRequest, SubmitPortingRequest } from './models';

const URL = '/api/v1/porting-requests';

@Injectable({ providedIn: 'root' })
export class PortingRequestApi {
  private readonly http = inject(HttpClient);

  list(page: number, size: number): Observable<PagedModel<PortingRequest>> {
    return this.http.get<PagedModel<PortingRequest>>(URL, { params: { page, size } });
  }

  submit(request: SubmitPortingRequest): Observable<PortingRequest> {
    return this.http.post<PortingRequest>(URL, request);
  }

  accept(id: number): Observable<PortingRequest> {
    return this.http.post<PortingRequest>(`${URL}/${id}/accept`, null);
  }

  reject(id: number): Observable<PortingRequest> {
    return this.http.post<PortingRequest>(`${URL}/${id}/reject`, null);
  }
}
