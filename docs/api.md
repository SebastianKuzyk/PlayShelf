# API w PlayShelf

## Katalog i okładki: Steam

Główne źródło gier to publiczne JSON sklepu Steam, bez klucza:

- wyszukiwanie: `https://store.steampowered.com/api/storesearch/?term=…&l=polish&cc=PL`
- półki na starcie: `https://store.steampowered.com/api/featuredcategories/?l=polish&cc=PL` (bestsellery, wyprzedaż, nowości, nadchodzące)
- opis, gatunki, zrzuty: `https://store.steampowered.com/api/appdetails?appids=…&l=polish`
- plakat pionowy: `https://cdn.cloudflare.steamstatic.com/steam/apps/{appid}/library_600x900.jpg`

Kapsuła z odpowiedzi API jest zapasowym zdjęciem, gdy pionowa okładka nie istnieje. Dzięki temu siatka pokazuje zdjęcia gry, a nie sam tytuł, i nie trzeba żadnego klucza.

| | Steam Store | RAWG | IGDB |
|---|---|---|---|
| Szukanie | tak, bez klucza | tak, ale z kluczem | tak, zapytanie Apicalypse |
| Okładki | tak, od razu (kapsuła, header, plakat 600×900, zrzuty) | tak, dopiero po kluczu | tak, portrety, ale po OAuth Twitch |
| Odkrywanie | bestsellery, wyprzedaż, nowości, nadchodzące | sortowanie i daty | tak |
| Ceny | cena PLN w sklepie Steam, nie porównywarka | nie | nie |
| Klucz | żaden | `RAWG_API_KEY` | Client ID, sekret i token Twitch |

RAWG był pierwszym wyborem, bo jedno GET-owe API pokrywa szukanie, szczegóły i listy. Bez klucza nie zwraca jednak ani opisu, ani obrazka, więc półka zostawała przy literach na kolorowym tle. Steam oddaje zdjęcia od razu. IGDB ma ładniejsze okładki, ale dokłada aplikację Twitch, sekret i odnawianie tokenu.

Ceneo jest w tytule briefu jako porównywarka. Aplikacja go nie scrapuje i nie obchodzi zabezpieczeń sklepów.

## Ceny: CheapShark

Ceny i okazje nadal idą z [CheapShark](https://apidocs.cheapshark.com/), baza `https://www.cheapshark.com/api/1.0/`.

- Bez klucza.
- Okazje: `/deals`. Szukanie tytułu: `/games?title=`. Oferty jednej gry: `/games?id=`. Nazwy sklepów: `/stores`.
- Link do oferty zawsze przez `https://www.cheapshark.com/redirect?dealID=…`.
- Ceny w USD, sklepy cyfrowe PC. To nie są ceny z Ceneo, Media Expert ani x-kom.
- Nagłówek User-Agent jest wymagany. Aplikacja wysyła `PlayShelf/0.1.0 (Android student project)`.

## Konto

Logowanie jest lokalne. Room trzyma e-mail, nick i skrót hasła (PBKDF2-SHA256 z solą). Hasło nie jest zapisywane otwartym tekstem. Sesja siedzi w SharedPreferences na tym telefonie. Kolekcja, opinie i tierlisty są przypisane do konta. Nie ma serwera, więc nie ma wspólnych profili znajomych.

## Co z briefu pokrywa które źródło

- Biblioteka i statusy (gram, ukończone, backlog, porzucone, lista życzeń) — Room, osobno dla każdego konta.
- Opinie, oceny, tierlisty — Room.
- Porównywarka i lista życzeń — CheapShark, dopasowanie po tytule.
- Gorące promocje — CheapShark plus wyprzedaż Steam na półce startowej. W aplikacji, bez powiadomień push.
- Odkrywanie, wyszukiwanie, szczegóły, okładki — Steam.
- Profile znajomych — żadne z tych źródeł tego nie daje. Konto jest tylko na telefonie.

## Klucz

Katalog Steam i ceny CheapShark nie potrzebują klucza. Pole `RAWG_API_KEY` w `local.properties` nie jest już używane. Nie commituj `local.properties`.
