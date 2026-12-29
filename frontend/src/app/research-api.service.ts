import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { SearchMode, SearchResponse, UploadResponse } from './api.models';

@Injectable({ providedIn: 'root' })
export class ResearchApiService {
  constructor(private readonly http: HttpClient) {}

  uploadPdf(file: File): Observable<UploadResponse> {
    const body = new FormData();
    body.append('file', file);
    return this.http.post<UploadResponse>('/api/documents/upload', body);
  }

  search(question: string, mode: SearchMode, file: File | null, documentId: string | null): Observable<SearchResponse> {
    if (mode === 'no-rag') {
      if (!file) {
        throw new Error('Wybierz plik PDF do bezpośredniej analizy.');
      }
      const body = new FormData();
      body.append('file', file);
      body.append('question', question);
      return this.http.post<SearchResponse>('/api/search/no-rag', body);
    }

    if (!documentId) {
      throw new Error('Najpierw dodaj wybrany PDF do bazy RAG.');
    }
    return this.http.post<SearchResponse>('/api/search/rag', { question, documentId });
  }
}