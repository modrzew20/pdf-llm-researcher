export type SearchMode = 'rag' | 'no-rag';

export const API_ERROR_CODES = {
  BAD_REQUEST: 'BAD_REQUEST',
  PDF_VALIDATION_ERROR: 'PDF_VALIDATION_ERROR',
  INVALID_REQUEST: 'INVALID_REQUEST',
  FILE_TOO_LARGE: 'FILE_TOO_LARGE',
  INTERNAL_SERVER_ERROR: 'INTERNAL_SERVER_ERROR',
} as const;

export type ApiErrorCode = (typeof API_ERROR_CODES)[keyof typeof API_ERROR_CODES];

export interface ApiErrorResponse {
  time: string;
  message: string;
  errorCode: ApiErrorCode;
  path: string;
}

export interface SearchResponse {
  mode: 'RAG' | 'NO_RAG';
  answer: string;
  sources: string[];
}

export interface UploadResponse {
  filename: string;
  owner: string;
  documentId: string;
  chunksIndexed: number;
}