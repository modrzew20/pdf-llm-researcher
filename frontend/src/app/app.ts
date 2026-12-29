import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { DocumentUploadComponent } from './features/research/document-upload/document-upload.component';
import { ResearchChatComponent } from './features/research/research-chat/research-chat.component';
import { API_ERROR_CODES } from './api.models';
import type { ApiErrorResponse, SearchMode, SearchResponse, UploadResponse } from './api.models';
import { ResearchApiService } from './research-api.service';

@Component({
  selector: 'app-root',
  imports: [DocumentUploadComponent, ResearchChatComponent],
  templateUrl: './app.html',
  styleUrl: './app.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class App {
  private readonly api = inject(ResearchApiService);

  readonly selectedFile = signal<File | null>(null);
  readonly question = signal('');
  readonly mode = signal<SearchMode>('rag');
  readonly uploadResult = signal<UploadResponse | null>(null);
  readonly answer = signal<SearchResponse | null>(null);
  readonly errorMessage = signal('');
  readonly uploading = signal(false);
  readonly searching = signal(false);
  readonly canSubmit = computed(
    () =>
      !!this.question().trim() &&
      !this.searching() &&
      (this.mode() === 'no-rag' ? !!this.selectedFile() : !!this.uploadResult()),
  );

  onFileSelected(file: File | null): void {
    this.selectedFile.set(file);
    this.uploadResult.set(null);
    this.answer.set(null);
    this.errorMessage.set('');
  }

  onQuestionChanged(question: string): void {
    this.question.set(question);
  }

  onModeChanged(mode: SearchMode): void {
    this.mode.set(mode);
    this.answer.set(null);
  }

  uploadDocument(): void {
    const file = this.selectedFile();
    if (!file || this.uploading()) {
      return;
    }

    this.uploading.set(true);
    this.errorMessage.set('');
    this.api
      .uploadPdf(file)
      .pipe(finalize(() => this.uploading.set(false)))
      .subscribe({
        next: (result) => this.uploadResult.set(result),
        error: (error: unknown) => this.errorMessage.set(this.describeError(error)),
      });
  }

  submitQuestion(): void {
    const question = this.question().trim();
    const mode = this.mode();
    const selectedFile = this.selectedFile();
    const uploadResult = this.uploadResult();

    if (!question || this.searching()) {
      return;
    }
    if (mode === 'no-rag' && !selectedFile) {
      this.errorMessage.set('Wybierz plik PDF do bezpośredniej analizy.');
      return;
    }
    if (mode === 'rag' && !uploadResult) {
      this.errorMessage.set('Najpierw dodaj wybrany PDF do bazy RAG.');
      return;
    }

    this.searching.set(true);
    this.answer.set(null);
    this.errorMessage.set('');
    this.api
      .search(question, mode, selectedFile, uploadResult?.documentId ?? null)
      .pipe(finalize(() => this.searching.set(false)))
      .subscribe({
        next: (response) => this.answer.set(response),
        error: (error: unknown) => this.errorMessage.set(this.describeError(error)),
      });
  }

  private describeError(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const apiError = error.error as Partial<ApiErrorResponse> | null;
      if (apiError && typeof apiError.errorCode === 'string') {
        switch (apiError.errorCode) {
          case API_ERROR_CODES.PDF_VALIDATION_ERROR:
          case API_ERROR_CODES.BAD_REQUEST:
          case API_ERROR_CODES.INVALID_REQUEST:
            return typeof apiError.message === 'string' ? apiError.message : 'Żądanie jest nieprawidłowe.';
          case API_ERROR_CODES.FILE_TOO_LARGE:
            return 'Przesłany plik przekracza dozwolony rozmiar.';
          case API_ERROR_CODES.INTERNAL_SERVER_ERROR:
            return 'Wystąpił błąd po stronie serwera. Spróbuj ponownie.';
          default:
            return typeof apiError.message === 'string' ? apiError.message : 'Nie udało się wykonać żądania.';
        }
      }
      if (error.status === 0) {
        return 'Nie można połączyć się z API. Sprawdź, czy backend działa na localhost:8080.';
      }
    }
    return 'Nie udało się wykonać żądania. Spróbuj ponownie.';
  }
}
