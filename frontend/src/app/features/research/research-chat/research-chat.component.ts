import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { FormsModule } from '@angular/forms';
import type { SearchMode, SearchResponse } from '../../../api.models';

@Component({
  selector: 'app-research-chat',
  imports: [FormsModule],
  templateUrl: './research-chat.component.html',
  styleUrl: './research-chat.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ResearchChatComponent {
  readonly question = input('');
  readonly mode = input<SearchMode>('rag');
  readonly answer = input<SearchResponse | null>(null);
  readonly canSubmit = input(false);
  readonly searching = input(false);

  readonly questionChange = output<string>();
  readonly modeChange = output<SearchMode>();
  readonly questionSubmit = output<void>();
}