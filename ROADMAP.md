# BLACKBOX Mobile — roadmapa v1.0

Autonomiczny rejestrator GPS na telefon z Androidem pozostawiony w samochodzie.
Cały przepływ od pomiaru do przeglądania trasy działa lokalnie i bez internetu.
Wersja 1.0 nie wysyła danych do domu.

## Stan prac — zacznij tutaj

- **Postęp** — 9/20 etapów ukończonych. Zakończono implementację ręcznego nagrywania GPS v0.2.
- **Weryfikacja** — kompilacja Kotlin, przetworzenie zasobów i generowanie kodu Room przez KSP zakończone powodzeniem.
  Sprawdzono diff i zapytania Room. W etapie 09 nie uruchamiano aplikacji, testów ani migracji.
- **Stan lokalny** — moduł `:app`, Gradle Wrapper, Kotlin i Compose z ciemnym motywem
  BLACKBOX na RikkaUI. Animacja startowa napisu BLACKBOX trwa 2,5 s.
  Cztery zakładki oraz szczegóły przejazdu. Interfejs roboczo po polsku.
  Pulpit i diagnostyka pokazują bieżące pomiary GPS. Tryb demo jest wspólny dla pulpitu i historii.
  Konfiguracja sprawdza uprawnienia, ustawienie GPS i ograniczenia pracy w tle.
  Ręczne włączenie rejestracji uruchamia usługę GPS z zapisem do Room w tle.
  Pulpit pokazuje czas sesji i liczbę zapisanych próbek, a historia udostępnia zakończone
  przejazdy i ich pomiary. Sam podgląd GPS i demo nie zapisują próbek.
- **Repozytorium wskazane przez użytkownika** — [St1reX/blackbox-kotlin](https://github.com/St1reX/blackbox-kotlin.git).
  Przy inicjalizacji zdalne repozytorium było puste. Lokalna gałąź `main`, zdalne repozytorium `origin`.
- **Następny krok** — etap 10, stany rejestratora i przejścia między nimi.

### Urządzenie do testów

Na wyraźną prośbę użytkownika budować aplikację przez Gradle i uruchamiać ją
bezpośrednio na fizycznym Samsungu Galaxy A56 przez ADB, bez Android Studio
i emulatora. Nie zakładać, że A56 będzie docelowym rejestratorem w samochodzie.

Do kompilacji w PowerShell ustaw w bieżącej sesji
`$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'`.
Ścieżka SDK znajduje się w lokalnym, ignorowanym przez Git pliku `local.properties`.

### Otwarte decyzje

| Do ustalenia | Wpływ na projekt |
| --- | --- |
| Wersja Androida na Galaxy A56 oraz model i system docelowego rejestratora | Minimalne SDK, dostępne pomiary GPS i ograniczenia pracy w tle |
| Zasilanie stałe czy po zapłonie | Strategia czuwania i dodatkowy sygnał rozpoczęcia jazdy |
| Miejsce i orientacja montażu | Układ ekranu, widoczność i warunki odbioru GPS |
| Język interfejsu | Teksty i zasoby aplikacji |
| Źródło i obszar map offline | Rozmiar danych i sposób instalacji podkładu w etapie 18 |

### Jak aktualizować ten dokument

1. Na początku sesji porównaj stan prac z plikami projektu. W razie rozbieżności
   popraw opis i zachowaj informacje o tym, czego jeszcze nie sprawdzono.
2. Po zmianie odhacz wykonane punkty. Przy częściowo wykonanym zadaniu dopisz,
   co zostało do zrobienia. Uaktualnij licznik, stan lokalny i następny krok.
3. Przenieś rozstrzygnięte decyzje do założeń. Zapisz wyniki sprawdzeń i znane
   problemy, w tym brak weryfikacji na telefonie.
4. Etap jest ukończony po spełnieniu wszystkich jego punktów. Uruchamiaj aplikację,
   testy i migracje wyłącznie na wyraźną prośbę użytkownika.

## Założenia techniczne i wygląd

- Kotlin, Jetpack Compose Foundation i RikkaUI (`dev.rikkaui:foundation:0.3.0`).
  Interfejs bez Material 3. Komponenty RikkaUI dodawać w miarę potrzeb od etapu 03.
- Identyfikator `pl.st1rex.blackbox`, compileSdk i targetSdk 37, roboczo minSdk 26
  (Android 8.0). Zweryfikować minimum po wyborze docelowego telefonu.
- MVVM, Coroutines, Flow, Navigation Compose i Room/SQLite. DataStore pozostaje w planach.
- GPS przez Android LocationManager, rejestracja w Foreground Service typu
  `location`. Interfejs można zamknąć bez kończenia sesji.
- Dane źródłowe zachowujemy oddzielnie od wyników analizy. Czas UTC, jednostki SI,
  współrzędne w stopniach. Brakujące wartości pozostają nieznane.
- Bez automatycznego usuwania przejazdów. Eksport lokalny nie potwierdza synchronizacji.
- Proponowany wygląd — ciemny kokpit, duże cyfry, stała szerokość cyfr telemetrycznych,
  subtelne animacje i własne wskaźniki Compose Canvas. Stany opisane również tekstem.
- Paleta robocza — tło `#090B0E`, karty `#11151B`, obramowania `#232A34`,
  tekst `#F4F6F8` i `#A0AAB8`, akcent `#FF762B`, stany `#51E6AC`, `#FFBF47`, `#FF6066`.

## v0.1 — Fundament i interfejs

### 01. Inicjalizacja projektu

- [x] Powiązać katalog z właściwym repozytorium i przygotować `.gitignore`.
- [x] Skonfigurować projekt Android, Kotlin, Gradle, Compose i SDK zgodne z telefonem.

### 02. Architektura aplikacji

- [x] Rozdzielić rejestrację, zapis, obliczenia oraz prezentację danych.
- [x] Ustalić przepływ stanu przez ViewModel i Flow oraz jedno miejsce konfiguracji rejestratora.

W module `:app` obowiązuje następujący podział odpowiedzialności.

| Pakiet | Odpowiedzialność |
| --- | --- |
| `tracking` | Wspólny `RecorderConfig` określa dostawcę i interwał. |
| `tracking/gps` | Odbiór pomiarów, model próbki i stan dostawcy GPS. |
| `tracking/recording` | Sterowanie rejestracją, usługa pierwszoplanowa i powiadomienia. |
| `data` (etap 07) | Repozytorium i Room odpowiadają za trwały zapis surowych próbek i odczyt przejazdów. |
| `domain` (etap 15) | Obliczenia na zapisanych próbkach bez zależności od UI i bez nadpisywania źródeł. |
| `ui/pages/<nazwa>` | Każdy ekran ma własny katalog wraz z komponentami używanymi tylko na tej stronie. |
| `ui/components` | Wyłącznie elementy współdzielone przez ekrany. Motyw, nawigacja i dane demo pozostają odpowiednio w `ui/theme`, `ui/navigation` i `ui/demo`. |
| `ui/navigation` | `GpsViewModel` udostępnia stan GPS pulpitowi, diagnostyce i konfiguracji. |

`MainActivity` łączy źródło z ViewModelem i obserwuje `StateFlow` zgodnie z cyklem
życia ekranu. Po zakończeniu obserwacji zwalniamy odbiornik zmian ustawienia GPS.
Usługa zapisuje próbki niezależnie od obserwatorów UI.
Stan ekranu zawiera tylko ostatnią wartość i nie służy do przesyłania próbek do bazy.

### 03. Motyw i komponenty

- [x] Przygotować kolory, typografię, odstępy, ikony i style stanów.
- [x] Zbudować współdzielone karty, przyciski i wskaźniki dopasowane do różnych ekranów.

`ui/theme/BlackboxTheme.kt` definiuje motyw oparty na ZincDark, odstępy co 4 dp
i cyfry tabelaryczne. W `ui/components` są karty, przycisk, kontrolka stanu,
ikony i wykres. Tarcza prędkości znajduje się w `ui/pages/dashboard`.
Dane demo w `ui/demo/DemoTrip.kt` służą tylko
do oceny wyglądu. Przy podłączaniu telemetrii w etapie 16 oddzielić je od ekranu
produkcyjnego. Układ i skalowanie tekstu wymagają weryfikacji na telefonie.

### 04. Nawigacja

- [x] Połączyć pulpit, historię, szczegóły przejazdu, diagnostykę i ustawienia.
- [x] Przygotować podglądy z przykładową telemetrią oraz widoki bez danych.

`ui/navigation/BlackboxNavigation.kt` obsługuje dolny pasek i wspólny stan demo.
Szczegóły otwierają się z historii. Demo ma osobny ekran szczegółów. Diagnostyka pokazuje model,
wersję Androida i stan GPS niezależnie od trybu. Ustawienia pozwalają przełączać
podgląd, bez trwałego zapisu preferencji. Na telefonie sprawdzić powrót ze
szczegółów, zachowanie stanu po obrocie i czytelność etykiet zakładek.

## v0.2 — Ręczne nagrywanie GPS

### 05. Pierwsza konfiguracja

- [x] Obsłużyć wymagane uprawnienia lokalizacji i powiadomień zależnie od systemu.
- [x] Pokazać stan GPS, ograniczenia pracy w tle i sposób usunięcia blokad.

`ui/pages/setup` otwiera się automatycznie raz, a później z ustawień lub diagnostyki.
Zapamiętywany jest tylko fakt pokazania konfiguracji. Stan dostępu odczytujemy
z Androida po odpowiedzi na pytanie o uprawnienia i po powrocie z ustawień.
Na Androidzie 13+ powiadomienia mają osobną prośbę o zgodę. Nie prosimy o lokalizację
w tle. Ocenić potrzebę tego dostępu przy automatycznym starcie rejestracji.
Na A56 sprawdzić odmowę, przybliżoną i dokładną lokalizację, powiadomienia,
wyłączenie GPS i powrót z ustawień baterii.

### 06. Pomiary GPS

- [x] Odbierać pozycję offline z konfigurowalną częstotliwością oraz wykrywać utratę i powrót sygnału.
- [x] Zbierać czas UTC i monotoniczny, współrzędne, wysokość, prędkość, kierunek
  oraz dostępne informacje o dokładności pomiarów.

Podgląd wymaga dokładnej lokalizacji i włączonego GPS. Poza rejestracją pomiary są aktywne tylko
na pulpicie poza demo oraz w diagnostyce, gdy aplikacja jest w stanie RESUMED.
`RecorderConfig.SAMPLE_INTERVAL_MS` ustala żądany interwał (domyślnie 1 s).
Po 5 s od ostatniej pozycji podgląd zgłasza utratę sygnału i ukrywa nieaktualne
odczyty. Pierwszą pozycję poprzedza stan oczekiwania. Czas świeżości jest liczony
zegarem monotonicznym. Podgląd odrzuca spóźnione pomiary, a usługa przekazuje
surowe dane do kolejki zapisu przed tym filtrem i niezależnie od stanu UI.
Na A56 sprawdzić pierwszy odczyt offline, utratę i odzyskanie sygnału, odmowę
uprawnień, przełączanie GPS, demo i powrót z tła.

### 07. Lokalna baza danych

- [x] Przygotować encje Room dla `trips`, `gps_samples` i `events`, relacje, indeksy i stabilne identyfikatory.
- [x] Zapewnić spójny zapis i odczyt sesji, wersjonowanie schematu oraz ochronę surowych danych.

`BlackboxApplication` udostępnia wspólne repozytorium `trips` dla pliku `blackbox.db`.
`data/TripRepository.kt` obsługuje otwarcie, dopisywanie paczek, zamknięcie i odczyt sesji
w transakcjach. `data/local` zawiera encje, DAO i definicję bazy. Schemat v1 jest
w `app/schemas`. Kolejne wersje wymagają migracji zachowujących dane.

Przy ponawianiu zapisu zachować UUID przejazdu i zdarzeń. Klucz próbki to UUID
przejazdu i czas monotoniczny w ns. Po restarcie telefonu zamknąć poprzednią
sesję przed rozpoczęciem nowej, bo zegar monotoniczny zaczyna się od nowa.
Identyczne powtórzenie nie zmienia danych. Konflikt treści wycofuje całą paczkę.
Do sprawdzenia podczas testów bazy pozostają duplikaty, wycofanie transakcji,
odczyt po restarcie oraz próba dopisania nowych danych do zamkniętej sesji.

### 08. Rejestrowanie w tle

- [x] Przenieść obsługę GPS i zapisu do usługi z widocznym powiadomieniem.
- [x] Uniezależnić zapis od cyklu życia ekranu i obsłużyć błędy zapisu.

`tracking/recording/RecordingService.kt` działa jako usługa typu location po ręcznym starcie
z pulpitu. Nie wymaga dostępu do lokalizacji w tle przy starcie z widocznej aplikacji.
Po odmowie powiadomień Android może ukryć przycisk zatrzymania w panelu powiadomień.
Zatrzymanie z pulpitu lub powiadomienia kończy nasłuch i opróżnia kolejkę przed
zamknięciem sesji. Tryb demo jest niedostępny w czasie rejestracji.

Błąd zapisu lub przepełnienie kolejki (64 próbki) zatrzymuje usługę i zgłasza problem.
Przy zabiciu procesu niezapisane próbki mogą przepaść. Usługa nie startuje automatycznie.
Kolejny ręczny start zamyka przerwaną sesję na ostatnim zapisanym pomiarze lub czasie
startu, dodając zdarzenie `recording_interrupted`. Pełne odzyskiwanie pozostaje w etapie 13.
Do sprawdzenia na urządzeniu pozostają zmiana zakładek, wygaszenie ekranu, brak GPS,
zatrzymanie z powiadomienia, awaria zapisu i ponowne wejście po przerwaniu procesu.

### 09. Ręczna sesja

- [x] Dodać start i stop, przypisywanie próbek do jednej sesji oraz jej bezpieczne zamknięcie (podstawa w etapie 08).
- [x] Pokazać czas, liczbę próbek i oczekiwanie na GPS. Udostępnić zakończony przejazd do odczytu.

Pulpit mierzy czas od rozpoczęcia sesji zegarem monotonicznym, również podczas
oczekiwania na GPS. Licznik rośnie po zatwierdzeniu nowych próbek przez Room.
Historia pobiera metadane zakończonych sesji od najnowszej. Szczegóły pobierają
cały wybrany przejazd po UUID i wyświetlają pomiary w kolejności pozyskania.
Godziny sesji są lokalne, jej czas w historii wynika ze znaczników UTC początku
i końca. Przy zmianie zegara systemowego może różnić się od licznika na żywo.
Do sprawdzenia na urządzeniu pozostają powrót z tła, zgodność licznika z historią,
sesja bez pozycji GPS i ponowny odczyt po zamknięciu aplikacji.

## v0.3 — Autonomiczna praca

### 10. Stany rejestratora

- [ ] Zdefiniować przejścia między `DISABLED`, `STANDBY`, `STARTING`, `RECORDING`, `STOPPING` i `ERROR`.
- [ ] Raportować jakość GPS, zasilanie i stan pamięci niezależnie od stanu sesji.

### 11. Automatyczny start

- [ ] Potwierdzać ruch na podstawie prędkości, dystansu i dokładności GPS. Uwzględnić ustalony sposób zasilania.
- [ ] Buforować początek jazdy i dołączać próbki po potwierdzeniu ruchu bez duplikatów.

### 12. Automatyczne zakończenie

- [ ] Rozróżniać dłuższy postój, chwilowe zatrzymanie i utratę GPS.
- [ ] Po wznowieniu ruchu kontynuować sesję, a po potwierdzonym postoju wracać do czuwania.

### 13. Odzyskiwanie działania

- [ ] Rozpoznać przerwaną sesję po awarii procesu i zapobiec utworzeniu drugiej aktywnej sesji.
- [ ] Obsłużyć restart telefonu i zmianę zasilania. Opisać sytuacje wymagające interwencji na docelowym Androidzie.

### 14. Energia i zasoby

- [ ] Dostosować częstość pomiarów do jazdy i czuwania.
- [ ] Monitorować ładowanie, poziom i temperaturę baterii oraz wolne miejsce.
  Obsłużyć stany krytyczne bez kasowania danych.

## v0.4 — Historia i wizualizacja

### 15. Statystyki przejazdu

- [ ] Obliczać dystans, czas całkowity, czas ruchu i postoju oraz średnią i maksymalną prędkość.
- [ ] Oznaczać przerwy i pomijać niewiarygodne pomiary w obliczeniach bez modyfikowania źródła.

### 16. Pulpit na żywo

- [ ] Podłączyć prędkościomierz, czas, dystans, wysokość, kierunek i wykres ostatnich prędkości.
- [ ] Pokazać stan sesji, jakość GPS, zapis próbek i zasilanie. Odróżnić brak pomiaru od prędkości zero.

### 17. Historia przejazdów

- [ ] Wyświetlić przejazdy według dat, godziny, dystans, czas i prędkości oraz oznaczyć przerwane sesje.
- [ ] Dodać filtrowanie dat, podsumowania dzienne i przejście do szczegółów.

### 18. Szczegóły i mapa offline

- [ ] Wyświetlić trasę z lokalnym podkładem oraz bez niego. Planowana biblioteka to MapLibre Native.
- [ ] Zaznaczyć start, koniec, postoje i przerwy w danych. Kolorować odcinki według prędkości.
- [ ] Dodać statystyki i wykresy prędkości oraz wysokości. Rozważyć Vico lub Compose Canvas.

## v0.5 — Obsługa urządzenia

### 19. Diagnostyka, ustawienia i eksport

- [ ] Zapisywać ustawienia rejestracji i pokazać diagnostykę GPS, pamięci, bazy, próbek oraz błędów.
- [ ] Umożliwić lokalny eksport GPX i CSV oraz utworzenie spójnej kopii danych.

## v1.0 — Wersja do samochodu

### 20. Weryfikacja na telefonie i wydanie

- [ ] Sprawdzić rzeczywiste przejazdy offline z wygaszonym ekranem, postoje, korki i utratę GPS.
- [ ] Sprawdzić restart, przerwanie procesu, zmiany zasilania oraz integralność sesji i próbek.
- [ ] Zmierzyć zużycie energii i przyrost bazy podczas jazdy i czuwania. Zapisać wyniki dla docelowego telefonu.
- [ ] Dopracować płynność UI, ikonę i ekran startowy. Przygotować podpisany APK i sprawdzić wersję wydaniową.

## Poza zakresem v1.0

Synchronizacja przez Wi-Fi, backend, panel webowy, akcelerometr, żyroskop,
analiza przeciążeń i stylu jazdy, nierówności nawierzchni, OBD-II i nagrywanie obrazu.
