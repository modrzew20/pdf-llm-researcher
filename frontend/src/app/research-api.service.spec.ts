import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ResearchApiService } from './research-api.service';

describe('ResearchApiService', () => {
  let api: ResearchApiService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(ResearchApiService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTestingController.verify());

  it('sends the PDF and question directly for no-RAG search', () => {
    const file = new File(['%PDF-'], 'manual.pdf', { type: 'application/pdf' });
    api.search('Question', 'no-rag', file, null).subscribe();

    const request = httpTestingController.expectOne('/api/search/no-rag');
    expect(request.request.method).toBe('POST');
    expect(request.request.body.get('file')).toBe(file);
    expect(request.request.body.get('question')).toBe('Question');
    request.flush({ mode: 'NO_RAG', answer: 'Answer', sources: ['manual.pdf'] });
  });

  it('sends the indexed document ID for RAG search', () => {
    api.search('Question', 'rag', null, 'document-123').subscribe();

    const request = httpTestingController.expectOne('/api/search/rag');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ question: 'Question', documentId: 'document-123' });
    request.flush({ mode: 'RAG', answer: 'Answer', sources: ['manual.pdf'] });
  });
});