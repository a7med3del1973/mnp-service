import { Routes } from '@angular/router';
import { NewRequest } from './pages/new-request/new-request';
import { RequestList } from './pages/request-list/request-list';

export const routes: Routes = [
  { path: 'requests', component: RequestList },
  { path: 'requests/new', component: NewRequest },
  { path: '**', redirectTo: 'requests' },
];
