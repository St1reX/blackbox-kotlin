# BLACKBOX Mobile — roadmapa v1.0

Rejestrator GPS na Androida z ręcznym START i STOP. Po starcie zapis działa
w tle. Ruch, postój, zmiana zasilania ani utrata GPS nie sterują sesją.
Rejestracja, zapis i analiza działają lokalnie bez internetu. Przejazdy można
oglądać offline. Opcjonalny podkład OpenFreeMap używa sieci po wyborze w ustawieniach.
Po uzyskaniu internetu historia i katalog postojów mogą pobierać nazwy miejsc
przez geokoder Androida dla przybliżonych współrzędnych.
Wersja 1.0 nie wysyła danych do domu.

## Stan prac — zacznij tutaj

- **Postęp** — 25/27 etapów oraz poprawki 25A–25H. Etap 26 odłożony.
  W sprincie v0.6 wdrożono Satynę Motion,
  ikonografię, animację startową, adaptacyjny kokpit, dolną nawigację,
  historię i szczegóły przejazdu ze Wspólną osią i pełnoekranowym Atlasem,
  konfigurację i eksport Orbity, ustawienia, diagnostykę, wspólne przejścia,
  modale i haptykę potwierdzonych zmian stanu rejestracji.
  Po dodaniu Pomiarów zastąpiono karuzelę stałym paskiem z centralnym START/STOP.
- **Weryfikacja 25H** — pomyślna kompilacja Kotlin offline z KSP i zasobami.
  Sprawdzono diff, nowy plik paska, importy, odwołania i XML. Bez uruchamiania
  aplikacji, testów i migracji. Wygląd i obsługa na A56 pozostają do sprawdzenia.
- **Weryfikacja 25E–25F** — kompilacja Kotlin offline z KSP i zasobami, diff,
  importy i odwołania. Bez uruchamiania aplikacji, testów i migracji.
- **Weryfikacja 25C–25D** — kompilacja Kotlin offline z KSP i zasobami, diff i importy.
  Układ pulpitu, skalę i płynność łuku GNSS trzeba ocenić na telefonie.
- **Weryfikacja 25B** — kompilacja Kotlin offline z KSP i zasobami, przegląd
  diffu, importów i odwołań. Bez uruchamiania aplikacji, testów i migracji.
  Płynność przy 120 Hz i odczucia haptyczne wymagają sprawdzenia na telefonie.
- **Weryfikacja 25A** — kompilacja Kotlin offline z KSP i zasobami, przegląd
  diffu, importów i odwołań. Bez uruchamiania aplikacji, testów i migracji.
  Scenariusze do sprawdzenia na urządzeniu opisano w 25A.
- **Weryfikacja 25** — kompilacja Kotlin offline z KSP i zasobami, przegląd
  diffu, importów i przepływów stanu. Bez uruchamiania aplikacji, testów i migracji.
  Zachowanie okien, haptyka i płynność na A56 pozostają do sprawdzenia.
- **Weryfikacja 24** — kompilacja Kotlin offline z KSP i zasobami, przegląd
  diffu, importów, odwołań i tekstów. Bez uruchamiania aplikacji, testów i migracji.
  Zgodność wizualna z podglądami i zachowanie na A56 pozostają do sprawdzenia.
- **Weryfikacja 23** — kompilacja Kotlin offline z KSP i zasobami, przegląd
  diffu, importów i odwołań. Bez uruchamiania aplikacji, testów i migracji.
  Gesty, wygląd i płynność na A56 pozostają do sprawdzenia.
- **Weryfikacja 22** — kompilacja Kotlin offline, KSP, zasoby i manifest,
  przegląd diffu, importów i odwołań. Bez uruchamiania aplikacji, testów i migracji.
- **Weryfikacja 20–21** — kompilacja Kotlin, KSP, przetwarzanie zasobów i manifestu,
  kontrola diffu, importów i odwołań. Bez uruchamiania aplikacji, testów i migracji.
  Zachowanie i wygląd na telefonie pozostają do sprawdzenia.
- **Weryfikacja 18–19** — przegląd stanów i przepływów w kodzie, kompilacja
  `:app:compileDebugKotlin --offline` z KSP i zasobami, obliczenia kontrastu,
  przegląd diffu, importów i odwołań. Bez uruchamiania aplikacji, testów i migracji.
  Wygląd, dostępność i animacje na A56 pozostają do sprawdzenia.
- **Weryfikacja 17A–17C** — kompilacja Kotlin, KSP, zasoby, scalanie assets i bibliotek
  natywnych oraz kontrola diffu, importów i odwołań. Bez uruchamiania aplikacji,
  testów i migracji. Sprawdzenia na A56 pozostają otwarte.
- **Weryfikacja etapu 16** — kompilacja Kotlin, KSP, przetworzenie zasobów, scalanie
  plików assets i bibliotek natywnych. Sprawdzono diff, importy, oba style JSON
  i scalony manifest. Archiwum Polski sprawdzono przy wdrożeniu PMTiles przez `pmtiles verify`.
  Nie uruchamiano aplikacji, testów ani migracji. Import, mapa, wykresy, historia,
  kosz i pulpit wymagają weryfikacji na telefonie.
  Użytkownik zgłosił pierwszy przejazd z pomiarem dystansu i prędkości. Obserwacje opisano w etapie 13.
- **Stan lokalny** — moduł `:app`, Gradle Wrapper, Kotlin i Compose z ciemnym motywem
  BLACKBOX na RikkaUI. Osobna animacja rysowania „B” przy świeżym starcie trwa 1640 ms.
  Pasek prowadzi do Pulpitu, Pomiarów i Historii. „Więcej” otwiera panel
  z Diagnostyką i Ustawieniami. Interfejs roboczo po polsku.
  Pulpit i diagnostyka pokazują bieżące pomiary GPS. Tryb demo jest wspólny dla pulpitu i historii.
  Konfiguracja sprawdza uprawnienia, ustawienie GPS i ograniczenia pracy w tle.
  Diagnostyka pokazuje stan sesji, satelity GNSS, ładowanie, poziom i temperaturę baterii oraz wolne miejsce.
  Pokazuje też kolejkę zapisu, ostatni błąd procesu i liczniki Room. DataStore
  przechowuje preferencje, w tym domyślnie włączone potwierdzenie STOP.
  Ręczne włączenie rejestracji uruchamia usługę GPS z zapisem do Room w tle.
  Pulpit pokazuje czas, dystans i wykres ostatniej minuty przełączany gestem
  na G-Meter. Licznik próbek i zasilanie są w diagnostyce.
  Pomiary obsługują 0–100, 100–200, 60–120 i 100–0 km/h. Każdy zakres
  ma osobny rekord, ostatni wynik i historię.
  Akcelerometr i żyroskop domyślnie wyłączone, automatycznie włączane
  na czas uzbrojonej próby. Opcja stałego zapisu w Ustawienia → Rejestrowanie.
  Podgląd i zwykły zapis żądają GPS 1 Hz, uzbrojona próba żąda 10 Hz.
  Historia udostępnia zakończone
  przejazdy według dni, filtr daty, podsumowania i kosz z przywracaniem.
  Szczegóły łączą mapę i interaktywne wykresy wspólnym wyborem czasu.
  Dalej pokazują statystyki, eksport i katalog postojów.
  Z poziomu szczegółów można lokalnie wyeksportować trasę GPX lub pomiary CSV.
  Ustawienia pozwalają utworzyć i przywrócić kopię ZIP. Cały kosz można
  trwale opróżnić po osobnym potwierdzeniu w historii.
  Można wybrać lokalny PMTiles (domyślnie), OpenFreeMap online lub samą trasę.
  Niepełne sesje są oznaczone po odzyskaniu przy starcie procesu.
  Sam podgląd GPS i demo nie zapisują próbek.
- **Repozytorium wskazane przez użytkownika** — [St1reX/blackbox-kotlin](https://github.com/St1reX/blackbox-kotlin.git).
  Przy inicjalizacji zdalne repozytorium było puste. Lokalna gałąź `main`, zdalne repozytorium `origin`.
- **Plan rozwoju** — [pięć sprintów analizy jazdy](SPRINTY.md).
  To osobny plan. Licznik v1.0 pozostaje bez zmian, etap 26 nadal odłożony.
- **Sprint 1** — wdrożono 1A–1H, odbiór na A56 pozostaje otwarty w 1I.
  Dodano wybór zakresu i osobne historie prób. Dla tej zmiany sprawdzono
  kompilację Kotlin offline z KSP, zasoby XML, diff, importy, odwołania,
  definicje tabel v2 i v3, wygenerowany SQL 2 → 3 oraz kod odczytu ZIP v1–v4.
  Bez uruchamiania aplikacji, testów i migracji.
  Dla przełączania GPS 1 ↔ 10 Hz sprawdzono kompilację Kotlin offline z KSP,
  XML, diff, importy i odwołania. Bez uruchamiania aplikacji, testów i migracji.
  Faktyczna częstotliwość na A56 pozostaje nieznana. Stoper używa prędkości GPS,
  a przeciążenia dotyczą telefonu. Sprawdzono kompilację Kotlin offline
  z KSP i zasobami, wygenerowany SQL migracji, zgodność definicji tabel v1,
  XML, diff, importy i odwołania. Nie uruchamiano aplikacji, testów ani migracji.
- **Odłożone sprinty 0.5 i 0.7** — wykonano [analizę dla sześciu usług online](SPRINT-0.5A.md).
  Uzgodniony cel to jeden podkład online z ostrzeżeniem przy błędzie, wyłącznie
  dopasowany ślad i zapamiętywanie wyniku po pierwszym otwarciu szczegółów.
  W obecnym kodzie nadal działają trzy tryby mapy i dotychczasowy ślad GPS.
  Porównano ceny dla GPS 1 Hz, limity, prawa do wyników i przydatność dla
  pięciu sprintów. Sprawdzono diff i odnośniki lokalne. Odłożono własny graf.
  Bez zmian w aplikacji, wysyłania tras, kompilacji, testów i migracji.
- **Google Play — propozycja** — [plan pierwszego dnia i priorytety](SPRINTY.md#propozycja-pierwszego-wydania-w-google-play).
  Porównano sprinty z manifestem, Gradle i kodem map oraz sprawdzono dokumentację
  Google i diff. Otwarte są typ konta, docelowy podpis, przeniesienie danych
  z instalacji debug i zakres pierwszego wydania. Bez uruchamiania aplikacji,
  testów i migracji. Zadania wydaniowe są w etapie 27.
- **Następny krok rozwojowy** — 1I, weryfikacja na A56 po wyraźnej prośbie.
  Na postoju porównać żądaną i zmierzoną częstotliwość GPS przed uzbrojeniem,
  po 5–10 s oczekiwania i po anulowaniu. Sprawdzić ciągłość sesji i wykresu.
  Najpierw aktualizacja na kopiach baz v1 i v2, odczyt kopii ZIP v1–v4,
  ciągłość GPS i czujników, stabilność postoju i obsługa błędów.
  Następnie pomiar referencyjny na zamkniętym torze oraz koszt pamięci i energii.
  Przy odbiorze na A56 sprawdzić też nowy pasek, panel „Więcej” i STOP poza Pulpitem.

### Urządzenie do testów

Na wyraźną prośbę użytkownika budować aplikację przez Gradle i uruchamiać ją
bezpośrednio na fizycznym Samsungu Galaxy A56 przez ADB, bez Android Studio
i emulatora. Nie zakładać, że A56 będzie docelowym rejestratorem w samochodzie.

Do kompilacji w PowerShell ustaw w bieżącej sesji
`$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'`.
Ścieżka SDK znajduje się w lokalnym, ignorowanym przez Git pliku `local.properties`.

### Otwarte decyzje

W sprincie 1 zweryfikować tolerancję powrotu za próg startu (3 km/h), koniec
hamowania przy maksymalnie 1 km/h, progi jakości GPS i stabilizacji telefonu, czytelność
przedziału czasu i rzeczywiste częstotliwości obu czujników. Luźny telefon
nie pozwala zakładać zgodności osi z autem. Nie planujemy odbiornika zewnętrznego.

Dla odłożonego 0.5 zaakceptowano kierunek TomTom i bufor ograniczony licencją.
Przy powrocie do sprintu potwierdzić możliwość łączenia wyników z OpenFreeMap
i dostępność klasycznego API. W sprincie 3 ustalić progi powtarzalności korków.

| Do ustalenia | Wpływ na projekt |
| --- | --- |
| Wersja Androida na Galaxy A56 oraz model i system docelowego rejestratora | Minimalne SDK, dostępne pomiary GPS i ograniczenia pracy w tle |
| Zasilanie stałe czy po zapłonie | Zużycie energii i ostrzeżenia o niskim poziomie baterii |
| Weryfikacja progów 3% i 50 MiB na urządzeniu docelowym | Rezerwa energii i miejsca potrzebna do zakończenia zapisu |
| Miejsce i orientacja montażu | Układ ekranu, widoczność i warunki odbioru GPS |
| Język interfejsu | Teksty i zasoby aplikacji |
| Kalibracja progów ruchu, postoju i jakości GPS na trasach z A56 | Wiarygodność dystansu i czasów w korku, na postoju oraz przy słabym sygnale |
| Mapa online po zmianach w 0.5C | Sprawdzić błędy kafelków, utratę i powrót sieci, ponowienie oraz odczyt starych kopii ZIP |
| Gesty Atlasu na A56 | Ocenić strefę chwytania kursora 24 dp oraz minimalny zakres 5 s i maksymalne powiększenie 512× |
| Układ diagnostyki na A56 | Ocenić czytelność dwóch kolumn kafelków przy dużym tekście i widoczność komunikatów o blokadach |
| Ruch i haptyka na A56 | Ocenić rozróżnialność impulsów START i STOP, impuls zmiany zakładki, czytelność paska i tempo otwierania panelu „Więcej” przy różnych skalach systemowych |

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
- MVVM, Coroutines, Flow, Navigation Compose, Room/SQLite i Preferences DataStore.
- GPS przez Android LocationManager, rejestracja w Foreground Service typu
  `location`. Interfejs można zamknąć bez kończenia sesji.
- Dane źródłowe zachowujemy oddzielnie od wyników analizy. Czas UTC, jednostki SI,
  współrzędne w stopniach. Brakujące wartości pozostają nieznane.
- Bez automatycznego usuwania przejazdów. Eksport lokalny nie potwierdza synchronizacji.
- Do końca etapu 17 priorytetem są funkcjonalność i niezawodność. Obliczenia i stan
  rejestratora pozostają niezależne od wyglądu ekranów. Docelowy interfejs powstanie w sprincie UI/UX.
- Satyna Motion — tło `#09090F`, grafit `#1B1926`, warstwa `#39324F`,
  tekst `#F7F8FA` i `#B9B5CA`, Ametyst `#B49AFF`, Irys `#9295FF` w gradientach.
  Stany mają własne kolory — poprawny `#95D9BF`, ostrzeżenie `#FFBC72`, błąd `#FF858E`.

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
| `tracking` | `RecorderConfig` określa dostawcę, interwał, limity czasu i progi zasobów. |
| `data/maps` | Zapamiętanie źródła mapy, import, walidacja i wymiana lokalnego archiwum PMTiles. |
| `domain/analysis` | Przygotowanie przebiegu trasy i postojów na podstawie tych samych odcinków co statystyki. |
| `tracking/resources` | Stan baterii i miejsca na dane oraz warunki zatrzymania zapisu. |
| `tracking/gps` | Odbiór pomiarów, model próbki i stan dostawcy GPS. |
| `tracking/motion` | Obsługa czujników telefonu, buforowanie surowych danych i częstotliwości odczytów. |
| `tracking/recording` | Sterowanie rejestracją, usługa pierwszoplanowa i powiadomienia. |
| `data` (etap 07) | Repozytorium i Room odpowiadają za trwały zapis surowych próbek i odczyt przejazdów. |
| `domain/statistics` | Wspólne obliczenia dla trwającej sesji i historii bez zależności od UI i bez nadpisywania źródeł. |
| `ui/pages/<nazwa>` | Każdy ekran ma własny katalog wraz z komponentami używanymi tylko na tej stronie. |
| `ui/components` | Wyłącznie elementy współdzielone przez ekrany. Motyw, nawigacja i dane demo pozostają odpowiednio w `ui/theme`, `ui/navigation` i `ui/demo`. |
| `ui/navigation` | `GpsViewModel` udostępnia stan GPS pulpitowi, diagnostyce i konfiguracji. |

`MainActivity` łączy źródło z ViewModelem. Nawigacja obserwuje ustawienie GPS
tylko na pulpicie, w diagnostyce i konfiguracji w stanie RESUMED.
Po zakończeniu obserwacji zwalniamy odbiornik zmian ustawienia GPS.
Usługa zapisuje próbki niezależnie od obserwatorów UI.
Stan ekranu zawiera tylko ostatnią wartość i nie służy do przesyłania próbek do bazy.

### 03. Motyw i komponenty

- [x] Przygotować kolory, typografię, odstępy, ikony i style stanów.
- [x] Zbudować współdzielone karty, przyciski i wskaźniki dopasowane do różnych ekranów.

`ui/theme/BlackboxTheme.kt` definiuje motyw oparty na ZincDark, odstępy co 4 dp
i cyfry tabelaryczne. W `ui/components` są karty, przycisk, kontrolka stanu,
ikony i wykres. Tarcza prędkości znajduje się w `ui/pages/dashboard`.
Dane w `ui/demo/DemoTrip.kt` służą tylko do podglądu demo, oddzielonego od bieżącej
telemetrii. Układ i skalowanie tekstu wymagają weryfikacji na telefonie.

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
w tle. Usługa jest uruchamiana ręcznie z widocznej aplikacji.
Na A56 sprawdzić odmowę, przybliżoną i dokładną lokalizację, powiadomienia,
wyłączenie GPS i powrót z ustawień baterii.

### 06. Pomiary GPS

- [x] Odbierać pozycję offline z częstotliwością 1 Hz oraz wykrywać utratę i powrót sygnału.
- [x] Zbierać czas UTC i monotoniczny, współrzędne, wysokość, prędkość, kierunek
  oraz dostępne informacje o dokładności pomiarów.

Podgląd wymaga dokładnej lokalizacji i włączonego GPS. Poza rejestracją pomiary są aktywne tylko
na pulpicie poza demo oraz w diagnostyce, gdy aplikacja jest w stanie RESUMED.
`RecorderConfig.GPS_HZ` ustala podstawowe żądanie na 1 Hz. Od sprintu 1
`RUN_GPS_HZ` tymczasowo podnosi je do 10 Hz podczas uzbrojonej próby.
Po 5 s od ostatniej pozycji podgląd ukrywa nieaktualne odczyty. Ostrzeżenie
o utracie sygnału pojawia się domyślnie po 10 s. Czas świeżości jest liczony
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
Odzyskiwanie przerwanych sesji opisuje etap 11.
Do sprawdzenia na urządzeniu pozostają zmiana zakładek, wygaszenie ekranu, brak GPS,
zatrzymanie z powiadomienia, awaria zapisu i ponowne wejście po przerwaniu procesu.

### 09. Ręczna sesja

- [x] Dodać start i stop, przypisywanie próbek do jednej sesji oraz jej bezpieczne zamknięcie (podstawa w etapie 08).
- [x] Pokazać czas, liczbę próbek i oczekiwanie na GPS. Udostępnić zakończony przejazd do odczytu.

Pulpit mierzy czas od rozpoczęcia sesji zegarem monotonicznym, również podczas
oczekiwania na GPS. Licznik rośnie po zatwierdzeniu nowych próbek przez Room.
Historia pobiera metadane zakończonych sesji od najnowszej. Szczegóły pobierają
przejazd po UUID partiami do analizy w kolejności pozyskania.
Godziny sesji są lokalne, jej czas w historii wynika ze znaczników UTC początku
i końca. Przy zmianie zegara systemowego może różnić się od licznika na żywo.
Do sprawdzenia na urządzeniu pozostają powrót z tła, zgodność licznika z historią,
sesja bez pozycji GPS i ponowny odczyt po zamknięciu aplikacji.

### Uzupełnienie etapu 09 — diagnostyka GNSS

- [x] Rozróżnić brak raportu satelitów od raportu z zerową liczbą satelitów.
- [x] Pokazać liczbę widocznych satelitów i użytych do ostatniego wyznaczenia pozycji.

`tracking/gps/GnssStatusSource.kt` nasłuchuje raportów tylko podczas wyświetlania
diagnostyki. Satelity są liczone według pary konstelacja i identyfikator SVID.
Karta pokazuje wiek raportu oraz czas oczekiwania od wejścia do diagnostyki
lub wiek bieżącej pozycji. Raporty nie zmieniają sposobu zapisu telemetrii.
Na A56 porównać liczniki i wiek raportu przy słabym odbiorze i pod otwartym niebem.

## v0.3 — Niezawodność rejestratora

### 10. Stany rejestratora

- [x] Kontrolować ręczne przejścia `Idle → Starting → Recording → Stopping → Idle`, stan `Error` i ponowienie po błędzie.
- [x] Raportować jakość GPS, zasilanie i stan pamięci niezależnie od stanu sesji.

`tracking/recording/Recorder.kt` przyjmuje START tylko z `Idle` lub `Error`.
Po otwarciu sesji w Room przechodzi do `Recording`. STOP z powiadomienia może
przerwać już `Starting`. W trakcie `Stopping` ponowny START jest zablokowany
do zakończenia zapisu i zwolnienia usługi. Przyczynę błędu przechowuje `RecordingError`.
Diagnostyka odświeża zasilanie i miejsce na dane co 10 s podczas wyświetlania.
Na urządzeniu sprawdzić szybkie powtórzenie START/STOP, utratę GPS, odłączenie
zasilania i ponowienie po błędzie.

### 11. Odzyskiwanie przerwanych przejazdów

- [x] Rozpoznać przerwaną sesję po awarii procesu i zapobiec utworzeniu drugiej aktywnej sesji.
- [x] Zachować próbki i oznaczyć niepełną trasę po restarcie. Obsłużyć zmianę zasilania bez automatycznego startu nowej sesji.

`BlackboxApplication.onCreate` uruchamia odzyskiwanie raz na proces, także przy
pierwszym otwarciu po restarcie telefonu. Ponowne utworzenie ekranu nie zamyka
aktywnej sesji. Zmiany zasilania aktualizują diagnostykę bez sterowania zapisem.
Po błędzie zapisu lub przerwaniu usługi odzyskiwanie następuje również przy jej zwolnieniu.

Room w jednej transakcji oznacza niedomknięte sesje zdarzeniem `recording_interrupted`
i zamyka je na ostatnim utrwalonym pomiarze, najwcześniej na czasie startu.
Historia i szczegóły oznaczają niepełny przejazd. Gdy nie ma pomiarów, czas pozostaje
nieznany w UI. START jest zablokowany do udanego sprawdzenia bazy. Po błędzie
można ponowić odzyskiwanie w dolnej nawigacji. Nie zmieniono schematu v1.

Do sprawdzenia na urządzeniu pozostają przerwanie procesu z próbkami i bez nich,
restart telefonu, ponowne otwarcie bez duplikatów, obrót ekranu w trakcie zapisu,
odłączenie ładowarki oraz ponowienie po błędzie bazy.

### 12. Energia i zasoby

- [x] Ograniczyć pobór energii poza rejestracją i widocznym podglądem GPS.
- [x] Monitorować ładowanie, poziom i temperaturę baterii oraz wolne miejsce.
  Obsłużyć stany krytyczne bez kasowania danych.

Usługa, widoczny pulpit poza demo i diagnostyka współdzielą odczyt co 10 s poza głównym wątkiem.
Po odejściu ostatniego obserwatora odczyty ustają. Samo podłączenie lub odłączenie
kabla nie steruje sesją. Robocze warunki krytyczne to bateria ≤ 3% przy braku
ładowania, wolne miejsce ≤ 50 MiB lub zgłoszenie przegrzania baterii przez Androida.
Temperatura w °C jest informacyjna. Nieznane odczyty pokazujemy jako brak danych.

Usługa sprawdza zasoby przed otwarciem sesji. W trakcie zapisu stan krytyczny
zatrzymuje odbiór GPS, a po opróżnieniu kolejki Room zamyka przejazd i oznacza
go jako niepełny w jednej transakcji. Przyczyna jest widoczna na pulpicie
i w powiadomieniu, jeśli dozwolone. Brak automatycznego wznowienia i kasowania danych.
W razie błędu zapisu obowiązuje odzyskiwanie z etapu 11.

Na A56 sprawdzić odczyty podczas ładowania, STOP w trakcie startu, zatrzymanie
przy zasymulowanych progach, oznaczenie w historii i ponowny ręczny START.
Pomiary zużycia energii pozostają w etapie 27.

## v0.4 — Historia i wizualizacja

### 13. Statystyki przejazdu

- [x] Obliczać dystans, czas całkowity, czas ruchu i postoju oraz średnią i maksymalną prędkość.
- [x] Oznaczać przerwy i pomijać niewiarygodne pomiary w obliczeniach bez modyfikowania źródła.

`TripDetailsViewModel` korzysta z `TripAnalyzer` i `TripStatisticsCalculator` na `Dispatchers.Default`.
Wyniki są liczone przy otwarciu szczegółów. Schemat v1 i surowe próbki pozostają bez zmian.
Dystans to suma odległości po powierzchni Ziemi między kolejnymi wiarygodnymi pozycjami
w ruchu. Średnia obejmuje ruch i potwierdzony postój, druga średnia tylko ruch.
Maksimum pochodzi z odczytów prędkości zaakceptowanych na odcinkach.

`StatisticsConfig` ustala robocze progi ruchu ≥ 3 km/h i postoju ≤ 1 km/h przez 5 s.
Przerwa od 5 s lub odrzucony odcinek przerywa ciągłość. Sąsiednie odrzucone odcinki
tworzą jedną przerwę. Limity błędu pozycji i prędkości to 30 m i 2 m/s.
Filtr sprawdza też zgodność przemieszczenia z prędkością, limit 100 m/s i zmianę
prędkości do 12 m/s² z uwzględnieniem dokładności. Przy braku wiarygodnej prędkości
ruch można wyznaczyć z przemieszczenia przekraczającego niepewność pozycji.

Czas sesji wynika z UTC, a odcinki z zegara monotonicznego. Czas bez danych
obejmuje też oczekiwanie na pozycję i odcinki bez rozpoznanego stanu ruchu.
Przy wykrytej niespójności zegarów szczegóły ukrywają czas sesji i czas bez danych.
Od etapu 15 historia stosuje tę samą kontrolę czasu. Zmiana zegara poza zakresem próbek
może pozostać niewykryta.

Według relacji użytkownika BLACKBOX wskazał 4,12 km przy trasie około 4 km w Google Maps.
Wskazania prędkości były zgodne, ale przy mocnym przyspieszaniu odczyt narastał powoli.
Etap 14 skraca animację tarczy i umożliwia sprawdzenie częstotliwości pomiarów.
Porównanie jednego przejazdu nie rozstrzyga o dokładności dystansu.

Do sprawdzenia pozostają sesje bez próbek i z jedną próbką, jazda w korku, dryf
na postoju, skoki pozycji, utrata GPS, zmiana zegara i odzyskane sesje na A56.

### 14. Pulpit na żywo

- [x] Podłączyć prędkościomierz, czas, dystans, wysokość, kierunek i wykres ostatnich prędkości.
- [x] Pokazać stan sesji, jakość GPS, zapis próbek i zasilanie. Odróżnić brak pomiaru od prędkości zero.
- [x] Dodać diagnostykę rzeczywistej częstotliwości GPS.

Podgląd i nagrywanie poza próbami korzystają z 1 Hz. Usunięto przełącznik i odczyt
poprzednich preferencji. Próg przerwy w statystykach to 5 s. Od 25A czas
ostrzeżenia o utracie GPS można wybrać w ustawieniach rejestrowania.
Diagnostyka pokazuje żądaną częstotliwość,
średnią ze znaczników monotonicznych pozycji z ostatnich 5 s oraz wiek pozycji.
Telefon może dostarczać mniej pomiarów, niż zażądano.

`RecordingService` przekazuje każdą nową zatwierdzoną próbkę do `TripStatisticsAccumulator`.
Historia korzysta z tego samego algorytmu. Pulpit wstrzymuje doliczanie dystansu
podczas potwierdzania postoju. Spóźnione próbki pozostają w Room, ale liczy je
dopiero historia po uporządkowaniu pomiarów. Schemat v1 bez zmian.

`DashboardViewModel` łączy postęp, zasilanie i zegar podczas wyświetlania pulpitu lub potwierdzenia STOP.
Cyfry prędkości są aktualizowane po otrzymaniu pozycji bez czekania na bazę.
Od etapu 25 wskaźnik zmienia się razem z cyframi. `SpeedHistory` utrzymuje do 64 punktów z ostatniej
minuty w ramach nasłuchu GPS. Wykres pomija luki i brakujące prędkości.

Na A56 sprawdzić częstotliwość GPS, utratę sygnału, zero i brak prędkości,
demo, obrót, powrót z tła i zgodność dystansu z historią.

### 15. Historia przejazdów

- [x] Wyświetlić przejazdy według dat, godziny, dystans, czas i prędkości oraz oznaczyć przerwane sesje.
- [x] Dodać filtrowanie dat, podsumowania dzienne i przejście do szczegółów.
- [x] Umożliwić usunięcie z historii i przywrócenie zakończonego przejazdu po potwierdzeniu.

`ui/pages/history` grupuje sesje według lokalnej daty rozpoczęcia. Przejazd przez
północ w całości należy do dnia startu. Filtr pozwala wybrać jeden dzień lub wszystkie.
Podsumowanie podaje liczbę przejazdów, sumę znanych dystansów i czasów sesji.
Braki danych są oznaczane. Karty pokazują też średnią z postojami i maksimum.

`HistorySummaries` oblicza wyniki dla widocznych kart i podsumowań poza głównym
wątkiem. `TripRepository` pobiera po 512 próbek w kolejności monotonicznej.
Lista i szczegóły używają tego samego `TripStatisticsCalculator`. Pamięć podręczna
ekranu przechowuje do 256 wyników bez próbek i znaczników przerw.

Kosz wyklucza przejazd z historii i podsumowań. Transakcja Room dodaje znacznik
`trip_trashed` w `events`, a przywrócenie usuwa wyłącznie ten znacznik.
Aktywnej sesji ani demo nie można przenieść do kosza. Surowe dane pozostają
na urządzeniu i w licznikach diagnostyki. Trwałe opróżnianie kosza dodano w 17C bez zmian schematu v1.

Na A56 sprawdzić długie trasy, zmianę dnia, filtry, zgodność kart ze
szczegółami, sesje przerwane i bez pozycji, anulowanie, ponowne otwarcie kosza
po restarcie i przywrócenie przejazdu wraz z aktualizacją sum.

### 16. Szczegóły i mapa offline

- [x] Wyświetlić trasę z lokalnym podkładem oraz bez niego w MapLibre Native.
- [x] Zaznaczyć start, koniec, postoje i przerwy w danych. Kolorować odcinki według prędkości.
- [x] Dodać statystyki i wykresy prędkości oraz wysokości w Compose Canvas.

Mapa Polski to osobny plik `../polska-20261223.pmtiles` (2 087 994 746 bajtów,
Protomaps 4.15.2, dane OpenStreetMap i Natural Earth, poziomy 0–14).
Archiwum pozostaje poza Git i APK. Wycięto je narzędziem `pmtiles extract`
z [wydania Protomaps](https://maps.protomaps.com/builds) z 23.12.2026
z parametrami `--bbox=14.0,48.95,24.2,54.95 --maxzoom=14`.
Ustawienia → Podkład mapy → Lokalny plik PMTiles → Importuj mapę kopiuje dokument do prywatnego katalogu.
Przy wymianie zachowujemy starą mapę do walidacji nowej. Usuwanie dotyczy tylko kopii.
Styl `assets/poland.json` używa lokalnych warstw wektorowych i glifów Noto Sans
z [Protomaps](https://github.com/protomaps/basemaps-assets) z licencją OFL w assets.

`TripDetailsViewModel` analizuje dane partiami po 512 próbek. Przechowuje punkty
trasy i przygotowuje GeoJSON oraz uproszczone serie wykresów poza wątkiem UI.
MapLibre Native 12.3.1 rysuje
trasę na ciemnym tle lub podkładzie, także w trybie pełnoekranowym.
Na A56 sprawdzić import i wymianę, przerwany import, brak podkładu, etykiety,
gesty, powrót z tła, obrót, postoje, przerwy, trasę bez pozycji i z jedną pozycją,
zużycie pamięci na długim przejeździe.

### Uzupełnienie etapu 16 — wybór podkładu mapy

- [x] Zapamiętać w ustawieniach wybór między lokalnym PMTiles, OpenFreeMap online i trasą bez podkładu.
- [x] Zachować niezależną rejestrację offline i lokalne warstwy trasy, postojów oraz przerw GPS.

Od 17A `SettingsRepository` zapisuje wybór w DataStore. Pierwsze uruchomienie i aktualizacja
bez zapisanej preferencji wybierają PMTiles. Brak pliku oznacza samą trasę.
Zmiana źródła nie usuwa pliku. Podkład wybiera się w ustawieniach.

Tylko wybrany podkład online używa `assets/openfreemap.json` i publicznego źródła
`https://tiles.openfreemap.org/planet` bez klucza API. Styl i glify są lokalne.
Manifest dopuszcza dostęp do internetu i blokuje nieszyfrowany HTTP. Dostawca
może poznać IP oraz oglądany obszar na podstawie żądań kafelków. Próbki GPS,
GeoJSON i statystyki pozostają lokalne. Rejestrator nie korzysta z map ani sieci.
Po utracie sieci widok online przechodzi na samą trasę. Błąd ładowania stylu
lub przekroczenie 10 s pozwala ponowić próbę. Brak automatycznego przejścia
z trybów lokalnych do online.

Sprawdzono metadane źródła OpenFreeMap i nazwy warstw. Na A56 pozostają do sprawdzenia
trzy tryby po restarcie, utrata i powrót sieci, oznaczenie źródła, pełny ekran,
zachowanie pliku po przełączeniu oraz nagrywanie w trybie samolotowym.

## v0.5 — Obsługa urządzenia

### 17. Diagnostyka, ustawienia i eksport

#### 17A. Ustawienia i diagnostyka

- [x] Dodać DataStore z przeniesieniem źródła mapy i stanu pierwszej konfiguracji
  z SharedPreferences przy pierwszym odczycie. Schemat Room pozostaje w wersji 1.
- [x] Domyślnie potwierdzać ręczny STOP na pulpicie i w powiadomieniu.
  W powiadomieniu prośba wygasa po 15 s. Anulowanie pozostawia zapis aktywny.
- [x] Dodać opcjonalne podtrzymanie ekranu na widocznym pulpicie podczas
  nagrywania (domyślnie wyłączone) oraz progi ostrzeżeń (15% baterii i 500 MB).
  Zabezpieczenia krytyczne pozostają niezależne od preferencji i potwierdzania STOP.
- [x] Pokazać liczbę zapisanych próbek, kolejkę, czas od ostatniego zapisu,
  ostatni błąd w bieżącym procesie, rozmiary bazy i mapy, wersje oraz licencje.
  Diagnostyka odczytuje liczniki Room co 10 s podczas wyświetlania, w tym
  liczbę przerwanych przejazdów i zawartość kosza.

Na A56 sprawdzić zachowanie preferencji po aktualizacji i restarcie, oba tryby
STOP, anulowanie, wygaśnięcie potwierdzenia, przejście w tło, ostrzeżenia
i zgodność liczników z historią. Migracji preferencji jeszcze nie uruchamiano.

#### 17B. Eksport pojedynczego przejazdu

- [x] Zapisać GPX 1.1 z podziałem przy przerwach GPS oraz CSV z pełnymi surowymi próbkami.
- [x] Dodać systemowy wybór lokalnego miejsca zapisu, postęp, anulowanie i obsługę błędów.

GPX zawiera wszystkie punkty zaakceptowane przez analizę przed uproszczeniem mapy,
czas UTC i dostępną wysokość. Granice segmentów są wspólne z mapą. CSV zawiera
UUID przejazdu i wszystkie pola GPS w kolejności pomiaru, także odrzucone pozycje.
Format CSV to UTF-8, separator przecinkowy, kropka dziesiętna i puste pola dla
brakujących wartości. Room dostarcza po 512 próbek. Bez poprawnych pozycji
dostępny jest tylko CSV, a przy braku próbek karta eksportu jest ukryta.

Zapis działa poza głównym wątkiem. Po błędzie lub przerwaniu może pozostać
niepełny plik. Na A56 sprawdzić wybór folderu offline, obrót ekranu, anulowanie,
brak miejsca, odczyt GPX z przerwami i zgodność liczby wierszy CSV z przejazdem
powyżej 512 próbek. Nie sprawdzano jeszcze wygenerowanych plików na urządzeniu.

#### 17C. Kopia, przywracanie i kosz

- [x] Utworzyć wersjonowane archiwum ZIP z manifestem, ustawieniami, przejazdami
  (także z kosza), zdarzeniami i surowymi próbkami.
- [x] Przywracać dane po kontroli wersji i integralności. Pomijać istniejące UUID
  przejazdów bez nadpisywania ich próbek, zdarzeń ani stanu kosza.
- [x] Umożliwić trwałe opróżnienie kosza wyłącznie po osobnym potwierdzeniu
  użytkownika. Bez automatycznego kasowania.

Ustawienia → Kopia zapasowa ZIP. Obie wersje zawierają `manifest.json` i `blackbox.bin`.
Od 25A zapisujemy wersję 2 z progiem ostrzeżenia GPS i odczytujemy wersje 1 i 2.
Kopia jest lokalna, nieszyfrowana i obejmuje zamknięte sesje, także przerwane.
Nie obejmuje pliku PMTiles ani stanu pierwszej konfiguracji telefonu. Limit wynosi
500 tys. przejazdów i 8 GiB danych. Import wymaga miejsca na tymczasową kopię ZIP
i nowe dane w Room. CRC i SHA-256 służą do wykrywania uszkodzeń. Importować tylko
własne, zaufane kopie.

Po sprawdzeniu archiwum Room scala dane w jednej transakcji, partiami po 512
próbek. Błąd struktury lub konflikt ID zdarzenia nowego przejazdu wycofuje zapis.
Użytkownik może dodatkowo przywrócić preferencje, w tym źródło mapy i potwierdzanie
STOP. DataStore zapisuje je osobno po zatwierdzeniu Room. W razie błędu ustawień
aplikacja zgłasza częściowy wynik i pozwala powtórzyć import.

Historia → Kosz → Opróżnij cały kosz. Potwierdzenie podaje liczbę przejazdów
ze wszystkich dni mimo filtra daty. Room sprawdza oznaczenia i usuwa tylko
potwierdzone przejazdy wraz z próbkami i zdarzeniami w jednej transakcji.
Kopia, przywracanie i opróżnianie kosza wymagają bezczynnego rejestratora.

Na A56 pozostaje sprawdzić pełny cykl na danych próbnych, ponowny import,
uszkodzony ZIP, brak miejsca, oba warianty ustawień, obrót ekranu, anulowanie
potwierdzenia oraz opróżnianie kosza przy aktywnym filtrze. Nie wykonano
importu, eksportu ZIP ani kasowania danych na urządzeniu.

## v0.6 — Sprint UI/UX BLACKBOX

Zatwierdzony kierunek to Satyna Motion z Ametystem i Irysem. Zachowujemy
obsługę offline, ręczny START/STOP i pomiary GPS niezależne od animacji.

### 18. Tożsamość wizualna i układ ekranów

- [x] Zaprojektować charakterystyczny dla BLACKBOX układ pulpitu, historii i szczegółów.
- [x] Ustalić hierarchię odczytów i komunikatów dla nagrywania, oczekiwania na GPS, utraty sygnału i błędu.

Projekt ekranów do realizacji w etapach 20–24

- **Pulpit pionowy** — u góry sama marka, poniżej osobno stan zapisu i GPS.
  W centrum lekka tarcza Satyny z subtelnym pierścieniem i miejscem na trzy cyfry.
  Dalej dystans i czas obok siebie, wykres ostatnich 60 s z Południka, stały
  START/STOP oraz pływający pasek czterech zakładek z podpisem aktywnej.
  Próbki, kurs, wysokość i szczegóły zasilania w diagnostyce.
- **Poziom i małe ekrany** — w poziomie tarcza po lewej, statusy, metryki
  i sterowanie po prawej. Przy braku miejsca najpierw ograniczyć podziałkę
  i ukryć wykres. Prędkość, stan zapisu, GPS i akcja
  pozostają dostępne bez przewijania. Ostrzeżenie zajmuje miejsce danych pomocniczych.
- **Historia** — nagłówek z filtrem dnia i wejściem do kosza, pod nim grupy dni
  z sumą dystansu i czasu. Wiersz przejazdu zawiera godzinę, dystans, czas,
  średnią i maksimum. Niepełność oznaczać słowem i symbolem. Rozróżnić pustą
  historię, pusty filtr i brak pomiarów. Powrót zachowuje filtr i miejsce na liście.
- **Szczegóły** — powrót, data i stan kompletności nad mapą. Poniżej dystans,
  czas, prędkości i wykresy ze wspólnym zaznaczeniem czasu. W luce brak markera
  i wartości. Przy braku pozycji wyjaśnienie zamiast pustej mapy. Dalej postoje
  i eksport zgodny z dostępnością danych.

| Stan | Odczyt i sterowanie |
| --- | --- |
| Podgląd / demo | Podgląd może pokazać prędkość bez danych sesji. Demo stale podpisane, bez akcji zapisu. |
| Blokada / odzyskiwanie | Wskazać powód i konfigurację lub ponowienie. Podczas sprawdzania nie udostępniać START. |
| Uruchamianie / kończenie | Tekst trwającej operacji. Bez ponawiania polecenia. |
| Nagrywanie | Stały status i STOP z dotychczasowym ustawieniem potwierdzania. Anulowanie pozostawia sesję aktywną. |
| Pierwsza pozycja / utrata / brak prędkości | Kreska i odrębny opis przyczyny. Natychmiast ukryć wskaźnik. W trakcie sesji czas i STOP nadal dostępne. |
| Pomiar 0 / postój | Zero tylko z aktualnego pomiaru. Etykieta postoju wyłącznie po potwierdzeniu przez klasyfikator. |
| Ostrzeżenie / błąd | Podać przyczynę tekstem i wyróżnić symbolem. Po zatrzymaniu pokazać rzeczywisty stan oraz dostępną akcję. |

Cyfry pokazują bieżącą próbkę bez animowania wartości pośrednich. Ruch dotyczy
wskaźnika, dotyku i przejść. Nie łączyć luk ani nie opóźniać komunikatów.

### 19. System projektowy na RikkaUI

- [x] Ujednolicić kolory, kontrast, odstępy, kształty i typografię w `ui/theme`. Zapewnić stałą szerokość cyfr telemetrycznych.
- [x] Dopracować współdzielone komponenty w `ui/components`, w tym stany dotyku, blokady i braku danych.

`BlackboxColors.kt` definiuje paletę i gradienty. `BlackboxTheme.kt` ustala siatkę
4 dp, promień bazowy 12 dp i cyfry tabelaryczne `tnum` w systemowym kroju Androida.
Przyciski mają minimum 52 dp wysokości, wspólną reakcję z etapu 25, jasny wariant STOP
i stan niedostępny wykorzystany przy kopiach ZIP. `TelemetryPlot` wypełnia
osobno każdy ciągły fragment na pulpicie, w demo i szczegółach. Jednolita trasa
używa Ametystu, a przedziały prędkości zachowują kolory legendy.

Obliczony kontrast Ametystu na tle wynosi 8,52:1, tekstu pomocniczego na
jaśniejszym końcu gradientu karty 8,14:1, tekstu na wciśniętym przycisku 6,70:1.
Na urządzeniu sprawdzić cyfry przy zmianie liczby znaków, skalę tekstu,
czytelność w słońcu i nocą, blokady, pojedyncze punkty, luki GPS oraz odczyt 0 km/h.

### 20. Ikonografia i start aplikacji

- [x] Przygotować autorskie ikony nawigacji, telemetrii i stanów oraz ikonę aplikacji.
- [x] Dopracować animację BLACKBOX i przejście do pierwszego ekranu bez opóźniania dostępu do aktywnej sesji.

Znak „Podpis” występuje w ikonie adaptacyjnej, powiadomieniu i nagłówku.
Ikony „Pętla” korzystają ze wspólnej siatki 24 × 24. Po korekcie projektu świeży
start przy bezczynnym rejestratorze najpierw rysuje „B” w dwóch ruchach przez
1640 ms przy standardowej skali animacji. Po ostatnim ruchu otwiera się nawigacja.
Odtworzenie ekranu i aktywna sesja pomijają intro. Nagłówek jest statyczny.
Od Androida 12 systemowy ekran startowy ma jednolite tło i przezroczystą ikonę.
Właściwy znak pojawia się dopiero podczas rysowania w Compose.
Sprawdzono kompilację Kotlin, KSP, zasoby, manifest, diff i odwołania.
Bez uruchamiania aplikacji, testów i migracji. Na A56 sprawdzić maski ikon,
powiadomienie, obrót, zimny start, wyłączone animacje i powrót podczas zapisu.

### 21. Kokpit i wskaźniki telemetryczne

Uzgodniono przekazanie istniejącego wyniku klasyfikacji postoju przez
`SessionProgress` bez zmiany algorytmu, zapisu ani schematu bazy.

- [x] Zbudować zegary, skale i wskaźniki w Compose Canvas. Zachować czytelność przy zmianie liczby cyfr.
- [x] Wyróżnić START/STOP i stan zapisu. Pokazać brak sygnału również tekstem i odróżnić go od postoju.

Pulpit używa tarczy 270° z zakresem 0–240 km/h i niezależnym od skali odczytem
liczbowym. Rozmiar cyfr zależy od miejsca na instrument. Podziałka i etykiety
są buforowane. Na małych ekranach priorytet mają cyfry i sterowanie sesją.
W szerokim układzie tarcza zajmuje lewą stronę, informacje prawą. Od 25B nagrywanie obsługuje Orbita.
Usunięto z nagłówka wskaźnik baterii i przycisk wraz z oknem „Pomiary”.
Ostrzeżenia pozostają na pulpicie. Od 25A demo można przełączyć tylko w ustawieniach.
Aktywna zakładka ma podpis, pozostałe opis dostępności.

Od etapu 25 otoczka ametystowej kropki reaguje raz przy rozpoczęciu nagrywania. Wykres na żywo
zachowuje stałą wysokość. Tytuł, zakres i informację o braku pomiarów przekazuje
czytnikowi ekranu. Pusty wykres nie rysuje osi, linia na poziomie zera
oznacza rzeczywiste odczyty. Rząd statusów jest odsunięty od nagłówka.
Od 25E START/STOP ma pole dotyku 56 dp i tarczę 52 dp. Aktywną
zakładkę wyróżniają kolor, podpis i dodane w etapie 25 gradientowe tło. Tło okna sięga pod pasek gestów.
Potwierdzenie STOP pokazuje aktywny zapis, bieżący czas i dystans, główną akcję
„Potwierdź STOP” i osobne „Nagrywaj dalej”. Zamknięcie okna nie kończy sesji.
Sprawdzono kompilację Kotlin, KSP, zasoby, diff i importy bez uruchamiania
aplikacji, testów i migracji. Na A56 sprawdzić przebieg rysowania, przejście do
pulpitu, ostrzeżenia baterii, otoczkę nagrywania i wykres przed pierwszym pomiarem.
Po korekcie sprawdzić na A56 zimny start bez podwójnego logo oraz odstępy
przy nawigacji gestami i przyciskami.

„Postój” wymaga zgodności czasu monotonicznego ostatniego zatwierdzonego
pomiaru zaklasyfikowanego jako postój z bieżącą pozycją. Przy opóźnieniu
zapisu etykieta może pojawić się później. Odczyt prędkości nie czeka na Room.
Na A56 sprawdzić przejścia 9/10 i 99/100, rzeczywiste zero, oczekiwanie,
postój i ruszanie, luki GPS, ostrzeżenia, STOP z potwierdzeniem i bez niego,
demo, obrót, duży tekst, odczyt przez TalkBack i zachowanie na krótkich ekranach.

### 22. Historia i podsumowanie przejazdu

- [x] Dopracować przegląd dni, filtry, karty przejazdów i hierarchię statystyk w szczegółach.
- [x] Wyróżnić niepełne sesje i przerwy w danych. Zachować pozycję listy po powrocie ze szczegółów.

Połączono dziennik A z poziomym kalendarzem B. Domyślnie wybrany jest najnowszy
dzień z przejazdem. Nagłówek pozwala wybrać miesiąc i pokazuje liczbę dni z trasami.
Kafelki zawierają tylko skrót dnia tygodnia i numer dnia. Zmiana miesiąca wybiera
jego najnowszy dzień z trasą, a usunięcie ostatniej trasy z dnia przenosi wybór
na najbliższy dostępny dzień. Te same zasady obowiązują w koszu. Animowany
pasek pokazuje udział przejazdów w zmierzonym dystansie dnia. Niepełne sumy mają
ostrzeżenie. Historia zlicza luki GPS bez przechowywania ich znaczników czasu.
W szczegółach mapa poprzedza statystyki i wykresy. Sterowanie mapą zmieniono w etapie 23.

Do sprawdzenia na A56 pozostają czytelność przy większej czcionce, animacje,
powrót na przewiniętą listę, filtry w koszu oraz przejazdy przerwane i z lukami GPS.
Po sprawdzeniu ocenić, czy zachować domyślny wybór najnowszego dnia.

### 23. Interaktywne wykresy i mapa offline

- [x] Dodać powiększanie, przesuwanie i wybór chwili przejazdu na wykresach prędkości i wysokości.
- [x] Powiązać zaznaczenie na wykresach z pozycją na trasie, także bez podkładu. Nie interpolować przez luki GPS.

Wybrano Wspólną oś w szczegółach i Atlas po rozwinięciu mapy. Oba widoki
dzielą zaznaczenie i zakres w `TripTimeline`. Czas jest liczony od pierwszej
zaakceptowanej pozycji zegarem monotonicznym. Dotknięcie trasy w Atlasie wybiera próbkę
przy najbliższym odcinku lub punkcie. W luce znikają znacznik i wartości.
Brak pojedynczej miary nie ukrywa pozostałych. Dotknięcie czasu trwania luki
przenosi do kolejnej przerwy.

Przeciągnięcie po wykresie przesuwa kursor. Dwa palce powiększają i przesuwają
zakres. Podwójne stuknięcie przełącza przybliżenie i całość. Dostępne są też
przyciski skali i pasek z uchwytami we Wspólnej osi. Atlas przełącza wykresy,
a po powiększeniu przeciągnięcie poza kursorem przesuwa widoczny odcinek.
W poziomie panel Atlasu jest obok mapy.

`ChartSeries` przygotowuje poziomy szczegółowości poza wątkiem UI, zachowując
ekstrema i przerwy. Wykresy buforują ścieżki. Odczyty korzystają z pełnych
punktów analizy. Znacznik korzysta z projekcji MapLibre bez przebudowy GeoJSON.
Animacje dotyczą skali, wyboru miary i legendy prędkości.

Podgląd mapy otwiera Atlas. Przesuwanie mapy, powiększanie gestem i wybór
punktu trasy są dostępne dopiero w Atlasie. Ikona prędkości przełącza kolor
trasy bez przeładowania mapy. Przy włączonym kolorowaniu na mapie pojawia się
skala z dolnymi progami w km/h. Pod mapą są czas, długość luki lub postój,
sterowanie skalą, wspólna karta z zaokrąglonymi odczytami i osobny pasek zakresu.
Po korekcie sprawdzono kompilację i diff. Na A56 ocenić przewijanie przez
podgląd, widoczność skali kolorów i odstępy na wąskim ekranie.

Po korekcie nagłówek łączy datę, godziny, stan zapisu i liczbę luk GPS.
Miejscowość jest orientacyjna, z najbliższej etykiety w załadowanych kafelkach
przy pierwszej pozycji. Bez pasującej nazwy pozostają godziny. Bez dodatkowych
zapytań sieciowych. Podpis w lewym dolnym rogu mapy prowadzi do informacji
o prawach autorskich OSM. Dla Protomaps miesiąc pochodzi z metadanych archiwum,
jeśli są dostępne. W lokalnym pliku potwierdzono 12/2026 i etykietę Krakowa.
Po korekcie ponownie sprawdzono kompilację offline i diff. Na A56 ocenić
trafność nazw, długie etykiety i czytelność podpisu w obu widokach.

Sprawdzono `:app:compileDebugKotlin --offline`, KSP, zasoby, diff i odwołania.
Na A56 sprawdzić przewijanie listy, gesty wielodotykowe, obrót, przejście
do Atlasu i powrót, mapę lokalną i samą trasę, skrzyżowania, długi przejazd,
postój, granice luk, pojedynczą pozycję i brak wysokości. Pomiar klatek w etapie 26.

### 24. Konfiguracja, diagnostyka i eksport

- [x] Ujednolicić pierwszą konfigurację, ustawienia i diagnostykę. Przy blokadach wyjaśnić przyczynę i dostępny krok naprawczy.
- [x] Dopracować wybór formatu eksportu oraz komunikaty o postępie, wyniku i błędach.

Orbita prowadzi przez cztery kroki konfiguracji. Pierścień pokazuje liczbę
spełnionych warunków. Dostęp do dokładnej lokalizacji i włączony GPS są wymagane
do korzystania z GPS. Powiadomienia i praca w tle mają osobne zalecenia.
Po odmowie można przejść do ustawień Androida. Powrót odświeża stan telefonu.
Panel z przyciskiem ponownie przylega do dołu ekranu konfiguracji.

Satyna grupuje ustawienia rejestrowania i ostrzeżeń, mapy, kopii ZIP i danych
lokalnych oraz konfigurację, demo i informacje o aplikacji. Błąd DataStore
pozwala ponowić odczyt. Przywracanie rozróżnia pełny wynik i błąd ustawień.
Ostrzeżenia i kopia ZIP mają osobne wejścia na liście ustawień bez dodatkowych
skrótów w podstronach. Dane lokalne pokazują w osobnych wierszach wszystkie
przejazdy, niepełne i w koszu. Dwie ostatnie grupy mogą się pokrywać.

Diagnostyka pokazuje pierścień GNSS Orbity nad czterema kafelkami. Liczby
satelitów użytych i widocznych pochodzą z raportu, a brak raportu pozostaje
nieznany. Kafelki otwierają pomiar GPS, rejestrator, urządzenie i pamięć.
Rejestrator pokazuje parametry zapisu i stan aktywnej sesji bez skrótu do bazy.
Ostatni wykryty błąd widać w przeglądzie diagnostyki, gdy nie ma bieżącego alarmu krytycznego.

Eksport w szczegółach otwiera podsumowanie i dolny panel Orbity z GPX i CSV.
Brak trasy pozostawia CSV, a przy braku próbek akcja jest ukryta.
Android wybiera lokalny dokument. Pierścień pokazuje postęp zapisu, sukces
jest zgłaszany po zamknięciu strumienia, a nazwa pochodzi od dostawcy pliku,
jeśli jest dostępna. Po błędzie lub anulowaniu można wybrać nowy dokument.
Animowane są przejścia, panele, wskaźniki i reakcje na dotyk. Wartości
telemetrii nie są interpolowane. Haptykę opisano w etapie 25.

Sprawdzono `:app:compileDebugKotlin --offline`, KSP, zasoby, diff i odwołania.
Na A56 porównać ekrany z podglądami, odstęp pod ikonami i animację pierścienia
przy zmianach liczby satelitów. Zweryfikować odmowę i powrót z ustawień,
duży tekst, obrót, brak raportu GNSS, utratę GPS, blokady rejestratora,
import mapy, przywracanie ZIP oraz eksport z przerwaniem, odmową dostępu,
brakiem miejsca i ponownym wyborem pliku. Tych scenariuszy nie uruchamiano.

### 25. Animacje, mikrointerakcje i haptyka

- [x] Ujednolicić przejścia między ekranami, reakcje na dotyk i animacje wskaźników.
- [x] Powiązać haptykę z potwierdzonymi zmianami stanu sesji. Uwzględnić systemowe ustawienia animacji i wibracji.

Wybrano Satynę z elementami Irysa. `SatinMotion` ujednolica nacisk (85 ms),
powrót i zmianę zaznaczenia (160 ms) oraz przejścia kierunkowe (16 dp, 210 ms).
Aktywna zakładka rozszerza się i pokazuje gradient pod ikoną i podpisem.
Animacje Compose korzystają z systemowej skali czasu. Przy wyłączonych animatorach
przycisk „Cała trasa” ustawia kamerę MapLibre bez animacji.

`SatinModal` obsługuje centralne potwierdzenia STOP, zmian historii i opróżnienia
kosza oraz dolne panele wyboru miesiąca i przywracania ZIP. STOP pokazuje
bieżące metryki. Anulowanie pozostawia zapis aktywny. Trwałe usunięcie wyróżnia
kolor błędu. Polecenia nie czekają na animację zamykania. Atlas i eksport zachowują
pełny ekran. Wspólna oś, gesty i luki GPS zachowują dotychczasowe zasady.

Tarcza i liczby GNSS pokazują od razu aktualny pomiar. Od 25D łuk GNSS zmienia się płynnie. Usunięto ciągłe pulsowanie.
`SessionHaptics` obserwuje stan w RESUMED, rozpoczynając od bieżącego stanu.
START daje lekki impuls po przejściu Starting → Recording. STOP daje potwierdzenie
po Stopping → Idle, jeśli obserwowano nagrywanie. Używamy systemowej haptyki
widoku bez wymuszania wibracji. Błąd, anulowanie, utrata GPS i odtworzenie
ekranu nie wyzwalają potwierdzenia. Usługa, Room i częstotliwość GPS bez zmian.

Sprawdzono `:app:compileDebugKotlin --offline`, KSP, zasoby, diff i odwołania.
Na A56 sprawdzić szybkie zmiany zakładek, duży tekst, obrót, powrót z tła,
STOP z potwierdzeniem i bez, błędy zapisu, blokady w trakcie operacji ZIP i kosza,
skalę animacji 0× i 1× oraz wyłączoną haptykę. Pomiar klatek w etapie 26,
pomiar zużycia energii w etapie 27. Nie uruchamiano aplikacji ani testów.

### 25A. Sprint poprawkowy

- [x] Płynnie odsłaniać odebrane odcinki wykresu ostatniej minuty przez około 1 s.
  Przesuwamy buforowaną ścieżkę w obszarze wykresu. Cyfry i tarcza reagują
  natychmiast. Brak prędkości i luki przerywają linię. Zapis GPS nadal 1 Hz.
- [x] Ustawienia → Rejestrowanie → Ostrzeżenie o utracie GPS. Wybór 5, 10,
  15, 20 lub 30 s, domyślnie 10 s. Po 5 s bez pozycji odczyty znikają.
  Wyłączenie dostawcy GPS działa natychmiast. Import ustawień ZIP v1 odtwarza
  dawny próg 5 s. Schemat Room pozostaje w wersji 1.
- [x] Katalogować tylko postoje dłuższe niż 60 s, włącznie z czasem od początku
  zatrzymania. Zachować klasyfikację po 5 s dla statystyk, pulpitu i mapy.
  Wybór wpisu przewija do mapy i ustawia wspólny kursor na początku postoju.
- [x] Na liście przejazdów pokazywać miejscowości startu i końca, z godzinami
  poniżej. Bez nazw pozostają godziny. Katalog pokazuje też miejscowość postoju.
  Geokoder Androida otrzymuje współrzędne zaokrąglone do siatki 0,005°.
  Pobieranie obejmuje wyświetlane wpisy, także po odzyskaniu internetu.
  Prywatna pamięć nazw jest niezależna od przejazdów i podkładu mapy.
  Nie zawiera czasu ani identyfikatora trasy, nie jest częścią ZIP.
- [x] Przyciąć marker wyboru do granic mapy i opisać górną granicę skali
  wykresów oraz dolną dla wysokości we Wspólnej osi i Atlasie.
- [x] Usunąć przełączanie demo z pulpitu i historii. Pozostawić oznaczenie
  aktywnego trybu i jeden przełącznik w ustawieniach.

Sprawdzono `:app:compileDebugKotlin --offline`, KSP, zasoby, diff i odwołania.
Bez uruchamiania aplikacji, testów i migracji. Na A56 sprawdzić płynność
przy nierównych odstępach GPS, powrót sygnału, zmianę progu w trakcie sesji,
postoje dokładnie 60 s i dłuższe, wybór postoju, marker przy krawędzi mapy,
etykiety skali, brak geokodera, ponowne połączenie, trafność nazw na granicach
miejscowości oraz import kopii obu wersji. Do oceny pozostaje czytelność
tras w obrębie jednej miejscowości. Dolna nawigacja bez zmian w 25A.

### 25B. Kompaktowa Orbita

- [x] Zastąpić pasek karuzelą o wysokości 108 dp bez tarczy. Aktywna zakładka
  ma gradient i podpis, sąsiednie ikony cofają się po łuku, czwarta jest ukryta.
  Dotyk sąsiada lub poziome przeciągnięcie przełącza o jedną pozycję w pętli.
- [x] Przenieść START/STOP na cztery główne zakładki. Demo blokuje START.
  STOP zachowuje powiązanie z sesją, preferencję potwierdzenia i bieżące sumy.
  Historia i ustawienia obserwują stan dostawcy bez żądania pozycji.
- [x] Animować obrót warstwami Compose z systemową skalą czasu, bez zmiany
  pomiarów etykiet podczas obrotu. Po zatwierdzeniu wyboru przez nawigację
  Android obsługuje impuls SEGMENT_TICK od API 34 lub CLOCK_TICK wcześniej.

Sprawdzono :app:compileDebugKotlin --offline, KSP, zasoby, diff i odwołania.
Bez uruchamiania aplikacji, testów i migracji. Na A56 sprawdzić szybkie zmiany
kierunku, przejście Ustawienia ↔ Pulpit, przerwany gest nad START, STOP poza
pulpitem przy utracie GPS, demo, duży tekst, obrót telefonu, animacje 0× i 1×,
wyłączoną haptykę i płynność przy 120 Hz. Etap 26 pozostaje odłożony.

### 25C. Pulpit i skala prędkości

- [x] W pionie przesunąć tarczę i metryki w górę, gdy widać wykres.
  Wysokość wykresu wynosi 100 dp, w tym 84 dp pola pomiarowego. Pod nim
  pozostaje dodatkowy odstęp przed Orbitą.
- [x] Oznaczyć zero, połowę i górną granicę w km/h. Pionowe linie co 15 s
  pozostają nieruchome. W demo skala odpowiada normalizacji do 120 km/h.
  Bez pomiarów brak osi. Zachowano przerwy GPS i odsłanianie odebranych odcinków.

Kompilacja Kotlin offline, KSP, zasoby, diff i importy sprawdzone. Bez uruchamiania
aplikacji, testów i migracji. Na A56 ocenić odstępy, duży tekst, zmianę zakresu,
postój i brak próbek.

### 25D. Ruch łuku w diagnostyce

- [x] Animować wyłącznie graficzny łuk GNSS w przeglądzie i szczegółach GPS.
  Kolejny raport zmienia cel od bieżącego położenia. Czas wynosi 280 ms przy
  skali systemowej 1×. Liczby i opis dostępności od razu podają nowy wynik.
  Brak raportu usuwa wypełnienie. Konfiguracja i eksport bez zmian.

Sprawdzono kompilację Kotlin offline z KSP i zasobami, diff, importy i użycia
pierścienia. Bez uruchamiania aplikacji, testów i migracji. Na A56 sprawdzić
pierwszy raport, szybkie zmiany, zero użytych satelitów, utratę raportu i skalę 0×.

### 25E. Satynowe klawisze i odstępy pulpitu

- [x] Zachować wysokość Orbity 108 dp. Kafelki mają boczną krawędź, rozświetlony
  rant i wypukłą ikonę. Dotknięty klawisz unosi się o 4 dp podczas przeciągania.
  Podpis pojawia się po rozszerzeniu kafelka. Haptyka nadal potwierdza wybór.
- [x] Rozsunąć START/STOP i aktywny klawisz. W spoczynku od dolnej krawędzi
  przycisku do powierzchni klawisza pozostaje około 13 dp.
- [x] W pionie podnieść tarczę i dane. Odstęp przed menu wynosi 24 dp z wykresem,
  12 dp z samymi metrykami, bez dodatkowego odstępu na najmniejszych ekranach.

Na A56 ocenić głębię przy powolnym przeciąganiu i zmianie kierunku, czytelność
podpisów, odstęp przy przytrzymaniu klawisza, anulowanie gestu i płynność 120 Hz.
Sprawdzić pulpit przy dużym tekście i ostrzeżeniach. Etap 26 pozostaje odłożony.

### 25F. Tło Orbity

- [x] Korekta odstępu nad START/STOP o 4 dp. Cały obszar zajmuje 112 dp,
  w tym 108 dp na samą Orbitę. Sprawdzono diff bez ponownej kompilacji.
- [x] Połączyć Satynowe klawisze nieruchomą elipsą bez podziałki, z delikatną
  poświatą i cieniem pod przednim łukiem. Zachować 108 dp i położenie klawiszy.

Kompilacja Kotlin offline z KSP i zasobami oraz przegląd diffu i importów.
Bez uruchamiania aplikacji, testów i migracji. Na A56 sprawdzić widoczność
krawędzi przy niskiej jasności oraz podczas przeciągania.

### 25G. Szczegóły bez listy surowych pomiarów

- [x] Usunąć kartę próbek GPS i stronicowanie z widoku przejazdu. Zachować
  informację o braku pomiarów przy mapie. Zapis, analiza i eksport CSV bez zmian.

Sprawdzono kompilację Kotlin offline z KSP i zasobami, diff, importy i odwołania.
Bez uruchamiania aplikacji, testów i migracji. Na telefonie sprawdzić szczegóły
przejazdu z pomiarami i bez nich.

### 25H. Stały pasek z centralnym START/STOP

- [x] Zastąpić karuzelę z 25B–25F stałymi ikonami i podpisami. Od lewej
  Pulpit, Pomiary, START/STOP, Historia i Więcej. Aktywny ekran wyróżnia
  kolor i kreska. Przejścia odpowiadają kolejności na pasku, bez zawijania.
- [x] Przenieść Diagnostykę i Ustawienia do dolnego panelu „Więcej”.
  Zachować stan ekranów oraz haptykę przy rzeczywistej zmianie zakładki.
- [x] Pokazać stan rejestratora nad przyciskiem o średnicy 56–68 dp.
  START ma koło, STOP kwadrat. Zachować powiązanie STOP z bieżącą sesją,
  potwierdzenie, blokadę demo, dostęp do konfiguracji i ponowienia odzyskiwania.

Na A56 ocenić pola dotykowe przy dużej czcionce, obrót z otwartym panelem,
powrót z konfiguracji i szczegółów, STOP po utracie GPS oraz przy wyłączonym
potwierdzeniu. Decyzję o ewentualnej korekcie odstępów podjąć po odbiorze.

### 26. Płynność, dostępność i starsze urządzenia

- [ ] Zmierzyć czasy klatek na pulpicie, wykresach i mapie podczas zapisu. Cel to płynne 60/120 Hz zależnie od ekranu.
- [ ] Sprawdzić A56 i starszy telefon. Ograniczyć koszt rysowania i animacji bez zmiany częstotliwości zapisu GPS.
- [ ] Zweryfikować kontrast, skalowanie tekstu, opisy dla czytnika ekranu i rozmiary pól dotykowych.

## v1.0 — Wersja do samochodu

### 27. Weryfikacja na telefonie i wydanie

- [ ] Sprawdzić rzeczywiste przejazdy offline z wygaszonym ekranem, postoje, korki i utratę GPS.
- [ ] Sprawdzić restart, przerwanie procesu, zmiany zasilania oraz integralność sesji i próbek.
- [ ] Zmierzyć zużycie energii i przyrost bazy podczas pomiarów oraz po zatrzymaniu zapisu. Zapisać wyniki dla docelowego telefonu.
- [ ] Sprawdzić aktualizację i odtworzenie ZIP na osobnej instalacji. Przed zmianą
  podpisu zachować dane z A56. Sprawdzić [zasady aktualizacji aplikacji](https://developer.android.com/google/play/app-updates).
- [ ] Ustalić wersję i podpis. Przygotować podpisany [Android App Bundle](https://developer.android.com/guide/app-bundle)
  do Google Play. Sprawdzić biblioteki natywne MapLibre pod kątem [stron 16 KB](https://developer.android.com/guide/practices/page-sizes).
- [ ] Opisać przechowywanie, usuwanie i eksport danych oraz ruch do OpenFreeMap
  i geokodera Androida. Udostępnić [politykę prywatności](https://support.google.com/googleplay/android-developer/answer/10144311)
  w aplikacji i Play Console. Przygotować [Bezpieczeństwo danych](https://support.google.com/googleplay/android-developer/answer/10787469)
  na podstawie rzeczywistych przepływów w wersji wydaniowej.
- [ ] Przygotować uzasadnienie [ciągłego dostępu do precyzyjnej lokalizacji](https://support.google.com/googleplay/android-developer/answer/17033915)
  oraz [deklarację usługi pierwszoplanowej](https://support.google.com/googleplay/android-developer/answer/13392821)
  z nagraniem START, działania poza ekranem aplikacji i STOP.
- [ ] Przygotować opis, ikonę, grafikę, zrzuty na danych demo, kontakt, kategorię
  i klasyfikację treści. Sprawdzić wersję przez test wewnętrzny, następnie
  przeprowadzić test zamknięty i uwzględnić opinie przed publikacją.

## Sprint 1 — Pomiary osiągów i przeciążeń

Po START i odebraniu GPS można uzbroić pojedynczą próbę w Pomiarach.
W 0–100 stoper wymaga 3 s postoju. W 60–120 i 100–200 oczekuje na przejście
od prędkości poniżej progu startu do co najmniej tego progu. W 100–0 wymaga
odczytu co najmniej 100 km/h, startuje przy spadku poniżej 100 km/h i kończy
przy odczycie do 1 km/h. Zmiana zakresu jest zablokowana do zakończenia
lub anulowania próby i podczas zapisu. Czas wynika z czterech
granic GPS, nigdy z odświeżania UI. Wynik pokazuje środek przedziału w dziesiątych
częściach sekundy i jego zakres. Odrzucenie ma widoczną przyczynę, w historii
zostają udane próby. Kosz i przerwane przejazdy nie wpływają na rekord.
W szczegółach wyniku są wykresy, dystans z próbek i dokładność prędkości.
Z poziomu przejazdu można wybrać próbę na wspólnej osi.

W czterech trybach usługa zmienia interwał tego samego odbiornika GPS
z 1000 na 100 ms od uzbrojenia do końca pomiaru, odrzucenia lub anulowania.
Zmiana ekranu nie zmienia interwału. Pomiary i Diagnostyka pokazują osobno
żądanie i częstotliwość z monotonicznych czasów pozycji z ostatnich 5 s.
Zmiana interwału zeruje okno częstotliwości bez wyczyszczenia wykresu minuty.
Pierwsze wskazanie wymaga dwóch nowych pozycji. Szczegóły wyniku podają
średnią między skrajnymi próbkami próby i ich liczbę. Schemat Room i ZIP bez zmian.

Zapis czujników trwa podczas uzbrojenia albo całego nagrywania po włączeniu
opcji. Po zakończeniu próby wraca aktualna preferencja. Żądane 25 Hz na każdy
czujnik daje około 3,78 MB/h surowego ładunku przy równym próbkowaniu, przed
narzutem SQLite. Diagnostyka telefonu pokazuje modele i dostarczone częstotliwości.
Przy braku czujników pozostaje GPS. Błąd zapisu czujników jest sygnalizowany
osobno i oznaczany zdarzeniem `motion_interrupted` przy zamknięciu sesji.

Room v2 dodaje `motion_blocks` i `acceleration_runs` przez AutoMigration 1 → 2.
W bloku jest do 50 rekordów w kolejności odbioru. Rekord ma 21 bajtów w porządku
big-endian (typ 1 B, czas monotoniczny 8 B, XYZ jako trzy Float w jednostkach SI).
STOP zamyka dopływ próbek i czeka na opróżnienie kolejek. Trwałe usunięcie
przejazdu usuwa powiązane dane przez klucze obce. Room v3 dodaje do wyników
kolumnę `mode` z domyślną wartością `ZERO_TO_100`. ZIP v4 zapisuje rodzaj
każdej próby. Wyniki z ZIP v3 należą do 0–100. ZIP v1/v2 są nadal odczytywane,
a po przywróceniu ich ustawień zapis czujników jest wyłączony. GPX i CSV
zachowują format GPS.

Szczegóły etapów i scenariusze do sprawdzenia są w [planie sprintów](SPRINTY.md).

## Poza zakresem v1.0

Synchronizacja przez Wi-Fi, backend, panel webowy, analiza stylu jazdy,
nierówności nawierzchni, OBD-II i nagrywanie obrazu.
