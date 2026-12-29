export type PortingRequestStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'CANCELED';

export interface PortingRequest {
  id: number;
  phoneNumber: string;
  recipientOrganizationKey: string;
  donorOrganizationKey: string;
  status: PortingRequestStatus;
  requestedAt: string;
  resolvedAt: string | null;
}

export interface SubmitPortingRequest {
  phoneNumber: string;
}

export interface PagedModel<T> {
  content: T[];
  page: {
    size: number;
    number: number;
    totalElements: number;
    totalPages: number;
  };
}
