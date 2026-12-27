# 0.5A — Usługi online dla BLACKBOX

Stan ofert na 25.12.2026. [Plan sprintów](SPRINTY.md). Założenia to prywatna
aplikacja na jednym telefonie, rozliczenia w Polsce, GPS 1 Hz i analiza po
zakończeniu przejazdu. Odkładamy budowę i dystrybucję własnego grafu dróg.

**Rekomendacja do 0.5B** — TomTom Maps Snap to Roads w planie Freemium
do wyświetlenia zakończonej trasy. Zachować MapLibre i OpenFreeMap jako
jedyny podkład online, z uwzględnieniem zasad atrybucji i łączenia danych.
Przed integracją potwierdzić warunki użycia na tym podkładzie i przekazywanie
współrzędnych. Nie włączać płatnych doładowań.

**Najważniejsze ograniczenie** — wśród sześciu ofert nie potwierdzono
bezpłatnego prawa do budowania trwałego archiwum dopasowanych geometrii
i odcinków na potrzeby analiz. Żeby zachować historię bez abonamentu,
proponujemy liczyć trwałe zestawienia z własnych pomiarów. Dopasowanie
online służyłoby do prezentacji. To zmienia dotychczasowe założenie o
jednorazowym dopasowaniu i wymaga decyzji przed wdrożeniem.

## Ile kosztuje dopasowanie

Kwoty katalogowe, bez przeliczania walut, podatków, rabatów i ewentualnych
umów dodatkowych. Limity miesięczne dotyczą dopasowania, chyba że podano inaczej.

| Dostawca | Co obejmuje darmowy plan | Pierwsza płatna stawka | Praktyczne ograniczenie |
| --- | --- | --- | --- |
| [TomTom Maps](https://docs.tomtom.com/pricing) | 2 500 żądań Snap to Roads | 3 USD / 1000 ponad limit w Pay as you grow | [Do 5000 punktów i 100 km](https://docs.tomtom.com/snap-to-roads-api/documentation/snap-to-roads-api/synchronous-snap-to-roads) na żądanie synchroniczne. [Freemium](https://docs.tomtom.com/platform/documentation/my-tomtom/plans-balance-and-top-ups) blokuje dalsze żądania bez naliczania opłat. |
| [Google Roads](https://developers.google.com/maps/billing-and-pricing/pricing) | 5000 żądań Roads – Route Traveled | 10 USD / 1000 ponad limit | [100 punktów, wymagane konto rozliczeniowe](https://developers.google.com/maps/documentation/roads/usage-and-billing). Możliwa dodatkowa licencja do śledzenia pojazdu. |
| [Mapbox](https://www.mapbox.com/pricing) | Katalogowo 100 000 żądań Map Matching | 2 USD / 1000 ponad limit | [100 punktów i mapa Mapbox przez ich SDK](https://docs.mapbox.com/api/navigation/map-matching/). Osobne licencje dla zastosowań samochodowych, więc nie zakładamy darmowego dostępu dla BLACKBOX. |
| [GraphHopper](https://www.graphhopper.com/pricing/) | 500 kredytów dziennie, bez Map Matching | Basic 69 EUR/mies. netto, 5000 kredytów dziennie | Basic do 150 punktów. [Koszt](https://www.graphhopper.com/faq/what-is-one-credit/) to liczba punktów podzielona przez 50, minimum 1 kredyt na żądanie. |
| [Stadia Maps](https://stadiamaps.com/pricing/) | 200 000 kredytów, bez Map Matching i Trace Attributes, także Starter za 20 USD ich nie obejmuje | Standard 80 USD/mies., 7,5 mln kredytów, 20 za żądanie | [Trace Attributes](https://docs.stadiamaps.com/limits/) do 16 000 punktów i 200 km. Trwały zapis wymaga dodatkowego uzgodnienia. |
| [HERE](https://www.here.com/get-started/pricing/limited-plan-restrictions) | Limited ma 1000 żądań dziennie, ale wyłącza telematykę po przejeździe | Wycena indywidualna | [Base](https://www.here.com/get-started/pricing/base-plan-restrictions) ma to samo wyłączenie. Nie ma podstaw do kalkulacji według ogólnych progów. |

TomTom wycenia tu klasyczne **TomTom Maps**. Nowsze [Orbis Snap to Roads](https://docs.tomtom.com/snap-to-roads-api/documentation/tomtom-orbis-maps/v1/product-information/introduction)
nie jest dostępne w ofercie bezpłatnej ani Pay as you grow. Nie zakładać,
że ewentualna zmiana wersji zachowa obecny cennik.

### Przykład miesięczny

Każda godzina to osobny przejazd do 100 km, 3600 próbek bez luk, otwarty raz.
W kolejnych paczkach powtarzamy roboczo 10 punktów, żeby ograniczyć błędy
na łączeniach. Dla limitu 100 punktów wychodzi 1 + zaokrąglenie w górę
z (3600 − 100) / 90, czyli 40 żądań. Nie zmieniamy częstości rejestracji.

| Usługa | 1 h | 30 h/mies. | 60 h/mies. | 150 h/mies. |
| --- | ---: | ---: | ---: | ---: |
| TomTom | 1 żądanie | 30 · 0 USD | 60 · 0 USD | 150 · 0 USD |
| Google | 40 żądań | 1200 · 0 USD | 2400 · 0 USD | 6000 · 10 USD |
| Mapbox, sam licznik API | 40 żądań | 1200 | 2400 | 6000 |
| GraphHopper Basic | 26 żądań, 77 kredytów | 69 EUR | 69 EUR | 69 EUR |
| Stadia Standard | 1 żądanie, 20 kredytów | 80 USD | 80 USD | 80 USD |

Przy takim profilu Google mieści się w limicie do 125 h miesięcznie.
Dla 60 h dwa pełne przeliczenia to 4800 żądań, trzy to 7200 i 22 USD.
TomTom przy trzech przeliczeniach zużyje 180 żądań. Więcej krótkich sesji,
przerwy GPS, długie trasy i powtórzenia podnoszą liczbę wywołań. GraphHopper
zakłada tu rozłożenie obciążenia na miesiąc. Dla Mapbox wszystkie trzy
warianty mieszczą się w progu API, koszt licencji pozostaje nieznany.

## Co daje każdy dostawca w sprintach 0.5, 0.7 i 3

| Dostawca | 0.5 — ślad i kursor | 0.7 — wspólna droga | 3 — powtarzalne spowolnienia |
| --- | --- | --- | --- |
| [TomTom](https://docs.tomtom.com/snap-to-roads-api/documentation/snap-to-roads-api/synchronous-snap-to-roads) | Punkty przypisane do trasy, wynik dopasowania, geometria. Obsługuje kurs i czas. | ID elementu drogi i OpenLR pomagają przy porównaniu. Osobne jezdnie wymagają powiązania. | Dostępne atrybuty drogi. Historia z odpowiedzi API ograniczona regulaminem. |
| [Google](https://developers.google.com/maps/documentation/roads/snap) | Indeks próbki i opcjonalne punkty geometrii. | Identyfikator `placeId` dla fragmentu drogi. Kierunek i relację jezdni ustalamy osobno. | Sama możliwość zachowania identyfikatora nie daje prawa do tworzenia pochodnej bazy dróg. |
| [Mapbox](https://docs.mapbox.com/api/navigation/map-matching/) | `tracepoints`, odrzucone punkty i pewność dopasowania ciągu. Dostawca zaleca odstęp około 5 s. | OpenLR dla kolejnych krawędzi. Wymaga zmiany technologii mapy. | Analiza i użycie w pojeździe podlegają ograniczeniom umownym. |
| [GraphHopper](https://docs.graphhopper.com/openapi/map-matching) | Wejście GPX, geometria i cechy drogi. Sprawdzić przypisanie każdej próbki do wyniku. | Klasa, nazwa i numer drogi pomagają, lecz nie gwarantują tożsamości odcinka. | Atrybuty są użyteczne przy analizie, domyślnie tylko tymczasowy bufor. |
| [Stadia Maps](https://docs.stadiamaps.com/routing/trace-attributes/) | Jeden przebieg Trace Attributes może dostarczyć dane o trasie i drogach. | Klasa drogi, mosty i tunele pomagają odróżniać przecięcia. | Przydatne dane o drodze, osobna umowa na archiwizację. |
| [HERE](https://docs.here.com/routing/docs/intro-route-matching) | Ocena jakości dla punktów i odcinków. Konieczny podział przed lukami. | Informacje o kolejnych odcinkach i ich atrybutach. | Funkcjonalnie pasuje do telematyki. Konieczna oferta dla tego zastosowania. |

Żaden z tych identyfikatorów sam nie rozstrzyga, czy dwie przeciwne jezdnie
stanowią ten sam odcinek. Nie zakładamy też stałości identyfikatorów po
aktualizacji sieci. Jakości na przejazdach użytkownika nie zmierzono.

## Co możemy zachować

- **TomTom** — [warunki, pkt 2.1, 11.4 i 11.6.1](https://docs.tomtom.com/legal/terms-and-conditions).
  Bufor klienta tylko przy obecnych nagłówkach kontroli pamięci i w granicach
  wskazanego czasu. Bez nich korzystać z odpowiedzi w bieżącym widoku.
  Nie tworzyć pochodnej bazy z wyników. Prototyp dotyczy telefonu bez
  integracji z systemem auta, projekcji ekranu i nawigacji.
- **Google** — dla nowego konta rozliczanego w EOG [sekcja 18](https://cloud.google.com/terms/maps-platform/eea/maps-service-terms)
  pozwala zachować współrzędne przez maksymalnie 30 dni. [Zasady Roads](https://developers.google.com/maps/documentation/roads/policies)
  dopuszczają zachowanie Place ID i wskazują możliwą dodatkową licencję.
  [Warunki EOG](https://cloud.google.com/terms/maps-platform/eea) ograniczają
  tworzenie treści pochodnych i przekazywanie danych osobowych. [Ograniczenia
  prędkości z Roads](https://developers.google.com/maps/comms/eea/roads)
  nie mogą być wyświetlane z mapą. Własne odczyty prędkości pochodzą z GPS.
- **Mapbox** — [regulamin](https://www.mapbox.com/legal/tos) przewiduje
  oddzielne licencje dla aplikacji przeznaczonych głównie do użycia w pojazdach,
  także na etapie deweloperskim. Nie potwierdzono prawa do trwałego zapisu.
- **GraphHopper** — [regulamin](https://www.graphhopper.com/terms/) dopuszcza
  tymczasową pamięć podręczną na urządzeniu klienta.
- **Stadia Maps** — [standardowy bufor](https://stadiamaps.com/terms-of-service/)
  według nagłówków HTTP, domyślnie do 7 dni przy ich braku.
  [Trwały zapis wyników routingu](https://stadiamaps.com/learn/best-routing-api/)
  wymaga indywidualnej umowy.
- **HERE** — prawa do zapisu i ceny trzeba ustalić w ofercie telematycznej.

## Wariant bez abonamentu dla pięciu sprintów

1. **0.5** — mapę wyświetlać przez [OpenFreeMap](https://openfreemap.org/).
   Publiczny podkład jest bezpłatny bez klucza i bez gwarancji dostępności.
   Samo oglądanie [ujawnia IP i obszar mapy](https://openfreemap.org/privacy/).
   TomTom otrzymałby dokładne współrzędne, z których można odtworzyć przejazd.
   Wysyłać tylko niezbędne punkty po otwarciu szczegółów, bez UUID, pliku
   kopii, identyfikatora telefonu i na początek bez rzeczywistych dat.
   Dzielić po lukach, kontrolować też dystans. Nie zastępować mapy usługą
   drugiego dostawcy w razie awarii. Odmowa lub błąd nie blokują statystyk.
2. **0.7** — sprawdzić, ile da się osiągnąć porównując własne ślady GPS
   po odległości, kierunku i kolejności odcinków w obu orientacjach. Nie
   utrwalać ID ani geometrii TomTom jako podstawy zestawień. Na węzłach
   i jezdniach równoległych wariant oparty na GPS może mieć mniejsze pokrycie.
   Jeśli okaże się niewystarczający, potrzebna będzie licencja na historię.
3. **1** — pomiar 0–100 km/h w całości z własnych prędkości, ich dokładności
   i zegara monotonicznego. Zero wywołań u każdego z sześciu dostawców.
4. **2** — siatka około 500 m, ranking, dni, dystans i czas z własnych GPS.
   Zero wywołań analitycznych u każdego dostawcy. Nazwy są opcjonalne.
   Podkład online pobierać tylko przy wyświetlaniu mapy. Bez sieci pozostają
   lokalne wyniki z ostrzeżeniem o mapie.
5. **3** — użyć własnych czasów i prędkości na wiarygodnych wspólnych
   odcinkach z 0.7. Nie trzeba kupować bieżących informacji o ruchu. Przy
   niepewnym powiązaniu pominąć obserwację i pokazać liczebność próby.

## Następny krok

Przed 0.5B rozstrzygnąć, czy akceptujemy bufor ograniczony licencją oraz
przesyłanie dokładnego śladu do TomTom. Potwierdzić zasady wyświetlania na
OpenFreeMap, przypisania autorstwa i dostępność klasycznego API dla nowego
konta. Po uzgodnieniu sprawdzić na danych syntetycznych przypisanie próbki do
drogi, obsługę luk i nagłówki pamięci podręcznej. Przejazdy prywatne pozostają
lokalne do odrębnej decyzji. Przy braku zgody na ponowne pobieranie pełny
zakres sprintów 0.5, 0.7 i 3 wymaga innego modelu licencyjnego.

To analiza dokumentacji i cen. Nie założono kont, nie wywoływano usług
dopasowania, nie przesyłano śladów ani nie mierzono jakości i opóźnień na A56.
