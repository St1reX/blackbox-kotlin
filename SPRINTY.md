# BLACKBOX — pięć sprintów analizy jazdy

Trwa sprint 1. Sprinty 0.5 i 0.7 odłożone. Numery odpowiadają pomysłom z rozmowy i są
niezależne od wersji aplikacji oraz etapów 26–27 w [roadmapie](ROADMAP.md).
Każdy sprint kończy się osobnym commitem po odbiorze.

| Sprint | Rezultat | Trudność | Zależności |
| --- | --- | --- | --- |
| 0.5 | Ślad dopasowany do drogi | 5/5 | Dane o sieci dróg |
| 0.7 | Prędkości na wspólnym odcinku w obu kierunkach | 4/5 | 0.5 |
| 1 | Ręczne próby przyspieszania i hamowania, historia i przeciążenia | 4/5 | Aktywna sesja GPS, czujniki telefonu |
| 2 | Najczęściej odwiedzane okolice | 3/5 | Historia przejazdów |
| 3 | Powtarzające się korki | 5/5 | 0.5, 0.7 i 2 |

Skala od 1 (lokalna zmiana interfejsu) do 5 (nowy algorytm, dane i weryfikacja
w terenie). Ocena dotyczy pierwszej użytecznej wersji. Sprinty 1 i 2 można
przyspieszyć, jeśli pozyskanie sieci dróg opóźni prace.

## Propozycja pierwszego wydania w Google Play

Cel wersji 1.0 to ręczny rejestrator GPS z historią, mapą, wykresami,
eksportem i opcjonalnymi próbami na torze. Pierwszy użytkownik powinien
umieć zapisać i ponownie otworzyć trasę bez konta, pobierania plików
czy znajomości ustawień GPS. Poniższe priorytety są propozycją do odbioru.

### Plan na najbliższy dzień

1. [ ] **Rano — zabezpieczenie danych i Play Console.** Ustalić typ i datę
   utworzenia konta, identyfikator aplikacji i sposób podpisywania. Zachować
   kopię ZIP z A56 poza aplikacją. Nie zastępować instalacji debug bez
   sprawdzenia podpisu i odtworzenia danych na osobnej instalacji.
2. [ ] **Przed południem — 1I i etap 27.** Po uzgodnieniu testów sprawdzić
   przejazd ze zgaszonym ekranem, powrót z tła, utratę GPS, STOP z powiadomienia
   i zapis dokładnie jednej sesji. Na postoju sprawdzić 1 → 10 → 1 Hz.
   Cztery zakresy sprawdzić na zapisanych lub syntetycznych próbkach,
   później porównać na torze. Błąd zapisu ma pierwszeństwo przed zmianami UI.
3. [ ] **Po południu — pierwsze uruchomienie i 0.5C.** Wyjaśnić lokalizację
   przed prośbą o uprawnienia, obsłużyć odmowę i pokazać demo. Uprościć mapę
   do OpenFreeMap z informacją o dostawcy. Bez sieci zachować lokalny ślad,
   wykresy i ponowienie pobrania. Sprawdzić stare ustawienia i kopie ZIP.
4. [ ] **Na koniec — przegląd wersji do testów.** Przejść od czystej instalacji
   do otwarcia pierwszej trasy. Spisać błędy blokujące testy wewnętrzne,
   zwłaszcza utratę danych, brak STOP i nieczytelne komunikaty. Przygotować
   listę testerów, jeśli konto podlega [wymogowi testów zamkniętych](https://support.google.com/googleplay/android-developer/answer/14151465).

### Zakres po pierwszym dniu

| Kiedy | Co robimy | Uzasadnienie |
| --- | --- | --- |
| Przed betą | 1I, 0.5C, najważniejsze punkty 26–27 i przygotowanie wydania | Zapis, odczyt, kopie i pierwsza mapa muszą działać na świeżej instalacji. |
| Po pierwszych opiniach | 2 w wersji uproszczonej — najczęstsze okolice według dni i przejazdów | Korzyść pojawia się po zebraniu historii. Zacząć bez mapy intensywności i rozdzielania dystansu. |
| Jeśli testerzy zgłoszą problem ze śladem | 0.5B i 0.5D–H | Najpierw ocenić na prawdziwych trasach skalę problemu, koszty, licencje i prywatność. |
| Po potwierdzeniu potrzeby | 0.7, następnie ewentualnie 3 | Porównanie jezdni i rozróżnianie korków od świateł lub parkingów wymaga wielu powtórzeń i oceny błędów. |

## Wspólne założenia

- Analizować zakończone przejazdy lokalnie, poza wątkiem interfejsu. Zachować
  ręczne START/STOP, pracę offline i GPS 1 Hz poza uzbrojonymi próbami.
  Brak danych do analizy nie może blokować zapisu ani otwarcia przejazdu.
- Zachować oryginalne próbki, dotychczasowe statystyki, GPX, CSV i kopie ZIP.
  Wyniki pochodne można przeliczyć. Przy buforowaniu uwzględnić wersję algorytmu
  i danych drogowych. Nie interpolować telemetrii ani nie łączyć luk GPS.
- W zestawieniach domyślnie pomijać demo, kosz i niepełne sesje. Uwzględniać
  przeniesienie do kosza, przywrócenie, import i trwałe usunięcie bez duplikatów.
  Do uzgodnienia dostawcy i zakresu danych nie wysyłać śladów poza telefon.
  Nie przesyłać całej historii, kopii ZIP ani identyfikatorów przejazdów.
- Zachować Satynę, Atlas i wspólny kursor. Pomiary mają stałe miejsce
  obok Pulpitu. Pozostałe analizy otwierać z historii lub szczegółów.

## 0.5 — Dopasowanie śladu do drogi · 5/5

Uzgodniono jeden podkład online i jeden widok dopasowanego śladu.
Rejestrator pozostaje niezależny od sieci. Celem jest dopasowanie przy
pierwszym otwarciu szczegółów i ponowne użycie wyniku. Trwały zapis
wymaga ustalenia praw do wyników usługi online.

### 1. Dane i integracja

- [x] **0.5A** — [Porównanie sześciu usług online, kosztów i praw do wyników](SPRINT-0.5A.md).
  Kandydatem do prototypu jest TomTom Maps Snap to Roads. Odłożono własny graf.
- [ ] **0.5B** — uzgodnić dostawcę, prywatność, zasady ponownego pobierania
  i prezentacji na wybranym podkładzie. Zweryfikować dostępność API dla nowego
  konta, pola odpowiedzi, limity i bufor na syntetycznym przejeździe.
- [ ] **0.5C** — usunąć obsługę PMTiles i wybór
  podkładu, zachowując odczyt starych kopii ZIP. Pobierać mapę z OpenFreeMap.
  Przy błędzie pokazać ostrzeżenie „Nie można pobrać mapy” i możliwość ponowienia.

### 2. Dopasowanie

- [ ] **0.5D** — podzielić zaakceptowane próbki na ciągłe fragmenty i paczki
  według limitu punktów i dystansu. Zachować powiązanie z czasem monotonicznym.
- [ ] **0.5E** — po otwarciu szczegółów pobrać dopasowanie i scalić paczki.
  Nie łączyć luk GPS. Obsłużyć brak sieci, limit usługi i częściowy wynik.

### 3. Wynik i pamięć podręczna

- [ ] **0.5F** — powiązać próbki z odcinkiem, kierunkiem, pozycją wzdłuż drogi
  i oceną jakości. Oddzielić geometrię od pomiarów. Buforować wynik wyłącznie
  na uzgodnionych warunkach. Nie włączać odpowiedzi dostawcy do kopii ZIP.

### 4. Atlas i odbiór

- [ ] **0.5G** — w podglądzie i Atlasie pokazać tylko dopasowany ślad, bez
  przełącznika i porównania. Pominąć niepewne fragmenty, oznaczyć brak
  dopasowania. Zachować kolorowanie prędkości i wspólny kursor.
- [ ] **0.5H** — ocenić dostępne przejazdy miejskie i koszt analizy na A56.
  Sprawdzić równoległe jezdnie, zjazd, wiadukt, parking, brak pokrycia,
  utratę sieci, wygaśnięcie bufora i koszt ponownego otwarcia przejazdu.

**Kryterium odbioru** — na znanym przejeździe ocenić liczbę błędnych wyborów
drogi i udział fragmentów bez dopasowania. Kursor nadal pokazuje pomiar
z właściwej chwili. Nie obiecywać rozpoznawania pasa ruchu.

## 0.7 — Ten sam odcinek w obie strony · 4/5

Porównujemy wspólną część drogi, nawet jeśli początki i końce tras są inne.
Najtrudniejsze jest rozpoznanie odpowiadających sobie jezdni i nawrotów.
Wariant bez abonamentu do oceny po 0.5A korzysta z własnych śladów GPS.
Trwałe porównania oparte na danych dostawcy wymagają praw do ich użycia.

1. [ ] Podzielić trasę na kolejne przejazdy przez odcinki z zachowaniem
   kierunku i czasu. Obsłużyć powrót w tej samej sesji oraz w osobnym zapisie.
2. [ ] Wyszukać wspólne ciągi odcinków. Powiązać przeciwne jezdnie tej samej
   drogi, gdy relacja jest wiarygodna. Odrzucić pojedyncze przecięcia i drogi
   serwisowe. Liczyć przejazdy, a nie punkty GPS.
3. [ ] W Atlasie oznaczyć odcinek liczbą przejazdów i strzałkami. Po dotknięciu
   pokazać daty, kierunki i możliwość wyboru dwóch przejazdów do porównania.
4. [ ] Zestawić prędkości względem odległości od wspólnego początku.
   Odwrócić oś odległości dla powrotu. Przy kursorze podać najbliższy wiarygodny
   odczyt i jego czas dla każdego kierunku. Bez bliskiej próbki wyświetlić brak.

**Kryterium odbioru** — Kraków → Wieliczka → Kraków daje dwa przejazdy na
wspólnym fragmencie i jeden na jednostronnym objeździe. Postój nie zwiększa
licznika. Trzeci przejazd pozostaje dostępny do wyboru.

## 1 — Pomiary przyspieszania, hamowania i przeciążeń · 4/5

Wyłącznie telefon, bez odbiornika zewnętrznego. START otwiera przejazd,
„Uzbrój pomiar” włącza jedną próbę. STOP lub anulowanie kończy oczekiwanie.
Kolejna próba wymaga ponownego uzbrojenia. Bez automatycznego wykrywania
prób w tle lub w archiwalnych przejazdach.

- [x] **1A** — GPS 1 Hz w zwykłym zapisie, żądane 10 Hz podczas uzbrojonej
  próby i 25 Hz dla akcelerometru i żyroskopu. Pomiary pokazują żądaną
  i zmierzoną częstotliwość GPS oraz średnią w szczegółach wyniku.
  Rzeczywiste parametry na A56 pozostają do sprawdzenia w 1I.
- [x] **1B** — Room v3, automatyczne migracje v1 → v2 → v3, paczki czujników,
  wyniki i kopie ZIP v4 z odczytem v1–v4. Migracji nie uruchamiano.
- [x] **1C** — zapis czujników w trakcie przejazdu, domyślnie wyłączony.
  Uzbrojenie wymusza odczyt dostępnych czujników bez zmiany preferencji.
  Osobna kolejka i opróżnienie bufora przed zamknięciem sesji.
- [x] **1D** — estymacja grawitacji z korektą obrotów, filtracja i pomijanie
  okresów stabilizacji. Bez założenia, że telefon jest zamocowany w osi auta.
- [x] **1E** — G-Meter w Pomiarach i na drugiej stronie wykresu pulpitu,
  wykres i szczyt w szczegółach. Punkt przedstawia składowe X/Y telefonu,
  liczba uwzględnia wszystkie trzy osie po kompensacji grawitacji.
- [x] **1F** — pomiar z czasu monotonicznego kolejnych zatwierdzonych próbek
  GPS. W 0–100 wymagane są 3 s postoju do 1 km/h i ruch od 3 km/h.
  W 60–120 i 100–200 start po przekroczeniu dolnego progu w górę.
  W 100–0 start przy spadku poniżej 100 km/h i koniec do 1 km/h.
  Wymagane dokładności pozycji do 30 m i prędkości do 1,5 m/s. Przerwa
  powyżej 2,5 s, niespójny odcinek, postój podczas przyspieszania,
  powrót za próg startu o ponad 3 km/h lub przekroczenie 120 s odrzucają
  próbę. Przyczyna widoczna w Pomiarach.
- [x] **1G** — zakładka Pomiary obok Pulpitu, stoper, pasek prędkości, GPS,
  stan próby i anulowanie niezależne od STOP.
- [x] **1H** — osobno dla każdego zakresu historia, rekord, różnica względem rekordu,
  czas, dystans GPS, przebieg prędkości i przeciążenia. Przejście do
  przejazdu oraz wybór fragmentu na wspólnej osi. Kosz i przerwane sesje
  nie wchodzą do rankingu.
- [ ] **1I** — odbiór na A56. Sprawdzić dostępność obu czujników, rzeczywiste
  częstotliwości z wygaszonym ekranem, przyrost bazy i zużycie energii.
  Na postoju sprawdzić GPS przed uzbrojeniem i po nim, powrót do 1 Hz po
  anulowaniu, odrzuceniu i zakończeniu próby oraz zachowanie wykresu minuty.
  Sprawdzić migracje na kopiach, ZIP v1–v4, odtworzenie i kosz. Na zamkniętym
  torze porównać cztery zakresy z referencją, zweryfikować fałszywe starty, ruch
  telefonu, utratę GPS, postój, STOP, obrót ekranu i powrót z tła.

**Kryterium odbioru** — przyspieszenie od 30 km/h bez postoju nie daje wyniku
0–100. Próg startu trzeba przekroczyć we właściwym kierunku. Minimum czasu
to ostatnia próbka przed metą minus pierwsza po starcie. Maksimum to pierwsza
po osiągnięciu celu minus ostatnia przed startem. Rekord porównuje środki
przedziałów wyłącznie w tym samym zakresie. Pokazujemy
dziesiąte części sekundy. Przedział opisuje odstępy między pomiarami,
bez gwarancji dokładności odbiornika. Ruch telefonu nie wyzwala startu.

## 2 — Najczęściej odwiedzane okolice · 3/5

Pytanie przewodnie brzmi „Gdzie jeżdżę najczęściej?”. Wynik ma odróżniać
częste wizyty od jednego długiego postoju. Największy koszt to agregacja
długiej historii i aktualizacja po zmianach w bazie.

1. [ ] Podzielić mapę na stałe komórki. Zacząć od okolic o szerokości około
   500 m i sprawdzić czytelność w mieście oraz poza nim. Nazwy miejsc opcjonalne.
2. [ ] Dla każdej okolicy zliczać osobne przejazdy i dni z wizytą, dystans
   oraz czas ruchu. Jedna sesja liczy się raz w danej komórce. Dystans
   rozdzielać na granicach komórek, omijać luki i dryf na postoju.
3. [ ] W historii dodać mapę intensywności i ranking dla wybranego okresu.
   Domyślnie sortować według liczby przejazdów. Pozwolić zmienić miarę
   i otworzyć przejazdy składające się na wynik.
4. [ ] Sprawdzić koszt przeliczenia dla dużej historii. W razie potrzeby
   przechowywać lokalne podsumowania per przejazd i aktualizować tylko zmiany.

**Kryterium odbioru** — pięć wizyt w różne dni ma wyższą częstotliwość
niż jedna godzina w korku. Wynik działa offline i zgadza się z listą przejazdów
po przywróceniu trasy z kosza.

## 3 — Powtarzające się korki · 5/5

GPS pokazuje przebieg jazdy, ale sam nie wyjaśnia przyczyny zatrzymania.
Wyniki opisują prawdopodobne utrudnienia we własnej historii przejazdów.

1. [ ] Analizować również krótkie zatrzymania i wolny ruch z kolejnych próbek.
   Katalog postojów powyżej 60 s zostawić bez zmian. Oddzielić brak sygnału
   od spoczynku i wyłączyć z klasyfikacji niepewne dopasowania.
2. [ ] Rozróżnić postój, prawdopodobny korek i sytuację niejednoznaczną.
   Uwzględnić cykle ruszania i hamowania, postęp wzdłuż drogi, wjazd na parking,
   początek i koniec sesji oraz typowy czas przejazdu w tym kierunku.
3. [ ] Grupować zdarzenia według odcinka, kierunku, pory dnia i dnia tygodnia.
   Pokazać udział utrudnionych przejazdów we wszystkich wiarygodnych przejazdach
   w tej grupie. Wstępny próg do kalibracji to 5 przejazdów z co najmniej
   3 różnych dni i utrudnienia w co najmniej 2 dniach.
4. [ ] Na mapie pokazać częstotliwość, np. „4 z 7 przejazdów”, i typowe
   opóźnienie względem własnych płynnych przejazdów. Bez punktu odniesienia
   pominąć opóźnienie. Umożliwić sprawdzenie konkretnych zdarzeń.

**Kryterium odbioru** — na ręcznie opisanych przykładach porównać korek,
światła, parking, tankowanie i utratę GPS. Osobno policzyć fałszywe alarmy
i pominięte korki. Pojedynczy długi postój nie tworzy stałego miejsca utrudnień.
