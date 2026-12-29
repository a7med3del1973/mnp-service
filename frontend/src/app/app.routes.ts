import { Routes } from '@angular/router';
import { NewRequest } from './pages/new-request/new-request';
import { RequestList } from './pages/request-list/request-list';

export const routes: Routes = [
  { path: 'requests', component: RequestList, title: 'Porting requests' },
  { path: 'requests/new', component: NewRequest, title: 'New porting request' },
  { path: '**', redirectTo: 'requests' },
];
