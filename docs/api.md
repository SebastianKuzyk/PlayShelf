# API w PlayShelf

## Katalog gier: RAWG

Jedno główne API katalogu: [RAWG](https://rawg.io/apidocs), baza `https://api.rawg.io/api/`.

| | RAWG | IGDB | Ceneo (z briefu) |
|---|---|---|---|
| Szukanie | tak, `GET /games?search=` | tak, ale zapytanie Apicalypse (POST) | to nie jest baza gier |
| Szczegóły | opis, platformy, gatunki, Metacritic, ocena, czas gry | tak, często bogatsze (okładki portretowe, inne nazwy) | nie |
| Okładki | tak, `background_image` (kadr poziomy, w siatce przycinany do plakatu) | tak, prawdziwe okładki portretowe | nie |
| Odkrywanie | sortowanie i daty: popularne, oceny, nowości, nadchodzące | tak | nie |
| Ceny | nie, tylko linki do sklepów | nie | ceny sklepów, bez oficjalnego API użytego tutaj |
| Klucz | jeden: `RAWG_API_KEY` | Client ID i Client Secret Twitch oraz odświeżany token OAuth | nie używamy |

RAWG jest głównym źródłem, bo jeden klucz w query i zwykłe GET wystarczają na wyszukiwanie, szczegóły, obrazki i listy odkrywania. IGDB ma lepsze okładki, ale na ten projekt dokłada aplikację Twitch, 2FA, sekret i odnawianie tokenu. Da się to dołożyć później bez ruszania kolekcji w Room.

Ceneo jest w tytule briefu jako porównywarka. Aplikacja go nie scrapuje i nie obchodzi zabezpieczeń sklepów. Ceneo nie zasila danych.

## Ceny: CheapShark

Drugie źródło, tylko do cen: [CheapShark](https://apidocs.cheapshark.com/), baza `https://www.cheapshark.com/api/1.0/`.

- Bez klucza.
- Okazje: `/deals`. Szukanie tytułu: `/games?title=`. Oferty jednej gry: `/games?id=`. Nazwy sklepów: `/stores`.
- Link do oferty zawsze przez `https://www.cheapshark.com/redirect?dealID=…`. Tego wymaga CheapShark.
- Ceny w USD, sklepy cyfrowe PC (Steam, GOG, Fanatical i inne). To nie są ceny z Ceneo, Media Expert ani x-kom.
- Nagłówek User-Agent jest wymagany. Aplikacja wysyła `PlayShelf/0.1.0 (Android student project)`.

IsThereAnyDeal ma szerszą historię cen, ale chce własnego klucza. Tu wystarczy CheapShark plus lokalne snapshoty w Room: cena zapisana, gdy otworzysz grę, i „najniższa znana cena” z CheapShark.

## Co z briefu pokrywa które źródło

- Biblioteka i statusy (gram, ukończone, backlog, porzucone, lista życzeń) — Room. API daje tylko tożsamość gry.
- Opinie, oceny, tierlisty — Room.
- Porównywarka i lista życzeń — CheapShark, dopasowanie po tytule.
- Gorące promocje — CheapShark, darmowe i duże obniżki. W aplikacji, bez powiadomień push.
- Odkrywanie, wyszukiwanie, szczegóły, okładki — RAWG.
- Profile znajomych — żadne z tych API tego nie daje.

## Klucz

Plik: `local.properties` w katalogu głównym projektu. Jest w `.gitignore`. Android Studio tworzy go pod `sdk.dir`.

```
RAWG_API_KEY=
```

Wklej samą wartość, bez cudzysłowów, potem Build → Rebuild Project. Klucz trafia do `BuildConfig.RAWG_API_KEY` w czasie kompilacji. Nie commituj `local.properties`.

Skąd wziąć: konto na rawg.io, strona [rawg.io/apidocs](https://rawg.io/apidocs). Wzór bez sekretu: `local.properties.example`.

Klucz CheapShark: żaden.

## Co działa bez klucza

- Aplikacja się buduje i uruchamia.
- Przykładowy katalog (kilkanaście gier i kolorowe plakaty, bez sieci RAWG), statusy, opinie, tierlisty, profil.
- Ceny i okazje z CheapShark, jeśli jest sieć.
- Gry dodane wcześniej z RAWG zostają w bazie. Bez klucza widać tytuł i zapisany status. Opis z RAWG jest wtedy niedostępny.

Bez klucza nie ma żywego katalogu RAWG: wyszukiwania sieciowego, list popularnych, nowości, nadchodzących, zrzutów i podobnych gier.

## Zasady RAWG

Darmowy plan jest do projektów niekomercyjnych, z limitem zapytań i z podaniem źródła. W aplikacji jest link „Dane gier: RAWG”. Klucz w aplikacji klienckiej da się wyciągnąć z APK. Na publikację lepiej podstawić własne proxy. Na zaliczenie lokalny `BuildConfig` wystarcza.
