import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import type { UploadResponse } from '../../../api.models';

@Component({
  selector: 'app-document-upload',
  templateUrl: './document-upload.component.html',
  styleUrl: './document-upload.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DocumentUploadComponent {
  readonly selectedFile = input<File | null>(null);
  readonly uploadResult = input<UploadResponse | null>(null);
  readonly uploading = input(false);

  readonly fileSelected = output<File | null>();
  readonly uploadRequested = output<void>();

  onFileInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.fileSelected.emit(input.files?.[0] ?? null);
    input.value = '';
  }
}