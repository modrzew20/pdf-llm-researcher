# Kontekst projektu dla asystentów kodujących

Przed zmianami w tym repozytorium przeczytaj ten plik oraz odpowiednie fragmenty `README.md`. Traktuj poniższe punkty jako zapis aktualnych decyzji projektowych; jeśli użytkownik poprosi o zmianę jednej z nich, obowiązuje jego najnowsza prośba.

## Cel i aktualny stan

- To lokalna aplikacja do porównania odpowiedzi modelu na podstawie wybranego PDF-u w dwóch trybach: bez wyszukiwania wektorowego (bez RAG) oraz z RAG.
- Backend: Java 25, Spring Boot 4.2.1, Spring AI 2.1.1, PostgreSQL z `pgvector` i Ollama.
- Frontend: Angular 21, TypeScript i RxJS. Uruchomienie lokalne i Docker opisuje `README.md`.
- Aplikacja jest przeznaczona wyłącznie do użytku lokalnego. Nie ma uwierzytelniania: Spring Security zostało celowo usunięte. Nie przywracaj logowania ani nie wystawiaj usług na interfejs sieciowy bez wyraźnej prośby.
- Dane używają jednego stałego właściciela `local` (`LocalTenant.OWNER`); to nie jest izolacja użytkowników/tenantów. Nie opisuj tego jako bezpiecznej konfiguracji produkcyjnej.

## Najważniejsza reguła funkcjonalna: porównanie trybów

- `POST /api/search/no-rag` przyjmuje PDF i pytanie jako multipart. PDF jest walidowany i parsowany, a jego treść trafia bezpośrednio do modelu. Ta ścieżka nie indeksuje PDF-u i nie wykonuje wyszukiwania w `VectorStore`.
- `POST /api/documents/upload` waliduje i parsuje PDF, dzieli strony na fragmenty, dodaje metadane (`owner`, `source`, `documentId`) i indeksuje je w `VectorStore`. Odpowiedź uploadu zawiera `documentId` potrzebne do wyszukiwania.
- `POST /api/search/rag` przyjmuje JSON z `question` i `documentId`; pobiera fragmenty wyłącznie z zaindeksowanego dokumentu. Filtr jest budowany przez Spring AI `FilterExpressionBuilder` i obejmuje `owner` oraz `documentId`.
- Nie zmieniaj tych ścieżek w sposób, który sprawiłby, że tryb bez RAG używa wektorowej bazy albo tryb RAG omija wcześniejsze indeksowanie. To rozróżnienie jest kluczowe dla demonstracji.

## Backend: układ i konwencje

Kod aplikacji znajduje się w `backend/src/main/java/dm/java/it/pdfllmresearcher/`:

- `controller/` — `DocumentController`, `SearchController` i kontrakt HTTP.
- `service/` — `PdfIngestionService` (indeksowanie/ekstrakcja dla kontrolera), `NoRagSearchService` (bezpośrednia analiza PDF-u) i `RagSearchService` (wyszukiwanie fragmentów i odpowiedź RAG).
- `validation/PdfValidator` — walidacja wejścia PDF: rozszerzenie, `Content-Type`, magic bytes `%PDF-`, rozmiar, liczba stron, odczytany tekst i bezpieczna nazwa pliku.
- `utils/PdfParser` — parsowanie PDF na strony/tekst; korzysta z `PdfValidator`.
- `config/` — m.in. `UploadProperties`, `RagProperties` i `LocalTenant`.
- `dto/` i `exception/` — kontrakty API oraz centralna obsługa wyjątków.

Preferencje implementacyjne:

- Do wstrzykiwania zależności w kontrolerach, serwisach i komponentach używaj Lomboka `@RequiredArgsConstructor` oraz pól `final`, zgodnie z istniejącym kodem.
- Ustawienia aplikacji wiąż przez typowane klasy z `@ConfigurationProperties` (`UploadProperties`, `RagProperties`); nie dodawaj `@Value`.
- Reguły walidacji plików utrzymuj w `PdfValidator`, a parsowanie w `PdfParser`. Nie przenoś ich z powrotem do `PdfIngestionService`.
- Instrukcje systemowe dla trybu PDF bez RAG i RAG są w `backend/src/main/resources/application.yaml` (`app.rag.direct-pdf-instructions`, `app.rag.rag-instructions`), a nie jako teksty zaszyte w serwisach wyszukiwania.
- Traktuj pytania i treść PDF-u jako niezaufane dane. Zachowuj rozdzielenie instrukcji systemowych od danych, escapowanie danych w promptach oraz limity długości. Prompt nie jest granicą bezpieczeństwa ani gwarancją odporności na prompt injection.
- Zachowuj styl i nazewnictwo z sąsiednich klas; unikaj niezwiązanych refaktoryzacji.

## API i błędy

- Odpowiedź wyszukiwania ma pola `mode`, `answer`, `sources`; tryby to `RAG` i `NO_RAG`.
- Błędy HTTP mają jeden kontrakt: `{ time, message, errorCode, path }`, zdefiniowany przez `ApiErrorResponse`.
- `errorCode` jest enumem `ApiErrorCode`; bieżące wartości to `BAD_REQUEST`, `PDF_VALIDATION_ERROR`, `INVALID_REQUEST`, `FILE_TOO_LARGE`, `INTERNAL_SERVER_ERROR`.
- Frontend utrzymuje odpowiadające kody w `frontend/src/app/api.models.ts` i mapuje je na komunikaty w interfejsie. Aktualizuj backend i frontend razem, jeśli kontrakt się zmienia.
- Ustalona obecna reguła handlerów: pole `message` jest mapowane z `exception.getMessage()`. Dotyczy to również handlera ogólnego. Taka treść może ujawnić szczegóły wewnętrzne; pamiętaj o tym przy zmianach AppSec, ale nie zmieniaj świadomie przyjętego kontraktu bez uzgodnienia z użytkownikiem.

## Frontend

- Aplikacja Angular znajduje się w `frontend/src/app/`; `App` jest komponentem-kontenerem i koordynuje stan oraz wywołania, a prezentacyjne komponenty funkcji badawczej są grupowane w `features/research/` (m.in. `document-upload/` i `research-chat/`). `ResearchApiService` odpowiada za HTTP, a `api.models.ts` za typy kontraktu.
- Utrzymuj jednokierunkowy przepływ danych: komponent-kontener przekazuje stan przez `input()` i odbiera intencje przez `output()`; komponenty prezentacyjne nie powinny samodzielnie wywoływać API.
- Preferuj sygnały (`signal`, `computed`) do stanu widoku i wartości pochodnych, `inject()` do wstrzykiwania zależności oraz `ChangeDetectionStrategy.OnPush` dla komponentów.
- Używaj wbudowanego sterowania szablonem (`@if`, `@for` z `track`), ścisłych typów i szablonów; unikaj ręcznych subskrypcji dla strumieni widoku, a subskrypcje imperatywnych żądań HTTP ograniczaj do obsługi zdarzeń i zawsze domykaj stan operacji.
- Style elementów umieszczaj w arkuszach komponentów; globalne `styles.css` rezerwuj dla resetu, bazowych reguł i rzeczywiście współdzielonych stylów.
- Zachowuj zgodność formularzy i typów z rzeczywistym kontraktem endpointów opisanym wyżej. Serwer deweloperski używa `frontend/proxy.conf.json`.
- Nie dodawaj frameworków ani zależności, jeśli istniejące Angular/RxJS wystarczają.

## Testowanie i uruchamianie

- Testy backendu: `(cd backend && ./mvnw test)`; przy zmianie jednej klasy preferuj odpowiednie testy selektywne przez Maven. Pisz wyłącznie testy integracyjne oraz testy jednostkowe serwisów.
- Nie twórz testów repozytoriów ani `GlobalExceptionHandler`.
- Testy pisz lub aktualizuj dopiero po potwierdzeniu przez użytkownika implementacji; nie dodawaj ich przed tym potwierdzeniem.
- Testy frontendu: `npm --prefix frontend test -- --watch=false`.
- Build frontendu: `npm --prefix frontend run build`.
- Konfiguracje IntelliJ są w `backend/.run/` (backend) i `frontend/.run/` (frontend).
- Pełne uruchomienie Docker Compose oraz wymagania lokalne sprawdź w `README.md`. UI Dockerowego środowiska udostępniane jest na `http://127.0.0.1:4200`; lokalny backend domyślnie na `127.0.0.1:8080`.
- Dla zaakceptowanych zmian logiki obejmij testami istotne ścieżki i przypadki negatywne, zgodnie z powyższymi ograniczeniami. Nie uruchamiaj testów integracyjnych zależnych od Ollama/PostgreSQL bez potrzeby; jasno odróżniaj testy jednostkowe od weryfikacji z działającymi usługami.

## Ograniczenia lokalnego trybu

- API, UI, PostgreSQL i Ollama mają być dostępne tylko lokalnie zgodnie z konfiguracją. Nie używaj tej konfiguracji w sieci współdzielonej ani produkcji.
- Nie dodawaj sekretów, haseł ani danych osobowych do kodu lub dokumentacji. Ustawienia połączeń powinny korzystać z istniejących zmiennych środowiskowych opisanych w `README.md` i `application.yaml`.
- Nie ujawniaj stacktrace w odpowiedziach HTTP; zachowuj centralny `GlobalExceptionHandler` oraz ustawienia `server.error`.