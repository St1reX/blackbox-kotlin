# BLACKBOX — pięć sprintów analizy jazdy

Status: plan do realizacji. Numery odpowiadają pomysłom z rozmowy i są
niezależne od wersji aplikacji oraz etapów 26–27 w [roadmapie](ROADMAP.md).
Każdy sprint obejmuje cztery kroki i kończy się osobnym commitem.

| Sprint | Rezultat | Trudność | Zależności |
| --- | --- | --- | --- |
| 0.5 | Ślad dopasowany do drogi | 5/5 | Dane o sieci dróg |
| 0.7 | Prędkości na wspólnym odcinku w obu kierunkach | 4/5 | 0.5 |
| 1 | Pomiar 0–100 km/h | 3/5 | Zapisane próbki GPS |
| 2 | Najczęściej odwiedzane okolice | 3/5 | Historia przejazdów |
| 3 | Powtarzające się korki | 5/5 | 0.5, 0.7 i 2 |

Skala od 1 (lokalna zmiana interfejsu) do 5 (nowy algorytm, dane i weryfikacja
w terenie). Ocena dotyczy pierwszej użytecznej wersji. Sprinty 1 i 2 można
przyspieszyć, jeśli pozyskanie sieci dróg opóźni prace.

## Wspólne założenia

- Analizować zakończone przejazdy lokalnie, poza wątkiem interfejsu. Zachować
  ręczne START/STOP, pracę offline i dotychczasową częstotliwość rejestracji.
  Brak danych do analizy nie może blokować zapisu ani otwarcia przejazdu.
- Zachować oryginalne próbki, dotychczasowe statystyki, GPX, CSV i kopie ZIP.
  Wyniki pochodne można przeliczyć. Przy buforowaniu uwzględnić wersję algorytmu
  i danych drogowych. Nie interpolować telemetrii ani nie łączyć luk GPS.
- W zestawieniach domyślnie pomijać demo, kosz i niepełne sesje. Uwzględniać
  przeniesienie do kosza, przywrócenie, import i trwałe usunięcie bez duplikatów.
  Nie wysyłać historii ani śladów do zewnętrznych usług dopasowania.
- Zachować Satynę, Atlas i wspólny kursor. Nowe widoki otwierać w kontekście
  historii lub szczegółów. Nie dodawać zakładek do Orbity w ramach tego planu.

## 0.5 — Dopasowanie śladu do drogi · 5/5

Największe ryzyko to wybór błędnej jezdni na węźle. Obecne PMTiles i OpenFreeMap
służą do rysowania mapy. Potrzebna jest również informacja, które odcinki są
połączone i w jakim kierunku można nimi jechać.

1. [ ] Przygotować mały wycinek sieci drogowej dla Krakowa i Wieliczki.
   Ocenić źródło, licencję, rozmiar, aktualizacje i koszt przetwarzania na A56
   przed wyborem biblioteki i formatu danych.
2. [ ] Dla kolejnych próbek znaleźć możliwe drogi w granicach dokładności GPS.
   Ocenić cały ciąg z uwzględnieniem kierunku, czasu i możliwych połączeń.
   Przy małej prędkości ograniczyć wpływ niepewnego kursu.
3. [ ] Powiązać czas próbki z odcinkiem, kierunkiem, pozycją wzdłuż drogi
   i pewnością dopasowania. Oddzielić geometrię linii od punktów pomiaru.
   Przy luce przerwać ślad, przy niepewności pozostawić oryginalny fragment.
4. [ ] W Atlasie umożliwić porównanie śladu GPS z dopasowanym. Sprawdzić
   równoległe jezdnie, zjazd, wiadukt, parking i wyjazd poza obszar danych.

**Kryterium odbioru** — na znanym przejeździe ocenić liczbę błędnych wyborów
drogi i udział fragmentów bez dopasowania. Kursor nadal pokazuje pomiar
z właściwej chwili. Nie obiecywać rozpoznawania pasa ruchu.

## 0.7 — Ten sam odcinek w obie strony · 4/5

Porównujemy wspólną część drogi, nawet jeśli początki i końce tras są inne.
Najtrudniejsze jest rozpoznanie odpowiadających sobie jezdni i nawrotów.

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

## 1 — Pomiary 0–100 km/h · 3/5

Pierwsza wersja wykrywa próby po przejeździe. Przy interwale GPS 1 s głównym
ograniczeniem jest dokładność czasu startu i przekroczenia progu. Wariant
o wyższej precyzji wymaga osobnej oceny sprzętu i kosztu energetycznego.

1. [ ] Wykorzystać prędkość, jej dokładność i czas monotoniczny z `GpsSample`.
   Ustalić próg spoczynku oraz wymagany czas stabilnego zatrzymania.
2. [ ] Wykryć ruszenie ze spoczynku i pierwsze wiarygodne osiągnięcie
   100 km/h. Odrzucić start w ruchu, skok GPS, brak prędkości i lukę w próbie.
   Po kolejnym zatrzymaniu dopuścić następną próbę.
3. [ ] Wyznaczyć przedział czasu z próbek otaczających oba zdarzenia.
   Dolna granica to czas ostatniej próbki poniżej 100 minus czas pierwszej
   próbki ruchu, górna to czas pierwszej próbki od 100 minus czas ostatniej
   próbki postoju. Oznaczyć ograniczenia GPS i nie podawać setnych sekundy.
4. [ ] Dodać listę prób w szczegółach, przejście do fragmentu wykresu
   i powód odrzucenia. Porównać wyniki z zapisem referencyjnym z zamkniętego toru.

**Kryterium odbioru** — poprawna próba ma zakres czasu i wskazane próbki
graniczne. Zwykłe przyspieszenie z 30 do 100 km/h nie tworzy wyniku.
Zakres opisuje odstępy próbkowania, bez gwarancji dokładności odbiornika.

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
