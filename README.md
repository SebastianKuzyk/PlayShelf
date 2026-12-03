# PlayShelf

Półka gracza w stylu Trakt: plakaty, statusy, opinie, tierlisty i ceny. Projekt otwiera się w Android Studio z katalogu głównego.

## Uruchomienie

1. Otwórz ten katalog w Android Studio (JDK 17 lub nowszy, Android SDK 35).
2. Jeśli jeszcze nie masz klucza, aplikacja i tak się buduje. Katalog RAWG zostaje przykładowy.
3. Klucz, gdy już będzie: w `local.properties` (plik jest w `.gitignore`) dopisz

```
RAWG_API_KEY=twoj_klucz
```

Samą wartość, bez cudzysłowów. Potem Build → Rebuild Project. Wzór bez sekretu jest w `local.properties.example`. Klucz bierze się z konta na [rawg.io/apidocs](https://rawg.io/apidocs).

## Co jest na ekranach

- **Odkrywaj** — rzędy plakatów (popularne, oceny, nowości, nadchodzące) albo przykładowy katalog.
- **Szukaj** — z paska na Odkrywaj.
- **Gra** — opis, status, ocena i opinia, podobne, porównanie cen.
- **Kolekcja** — Gram, Ukończone, Backlog, Porzucone, Lista życzeń.
- **Okazje** — darmowe gry, duże obniżki i ceny listy życzeń.
- **Listy** — własne tierlisty S–F z gier, które już śledzisz.
- **Profil** — liczniki półki. Znajomi są opisani jako jeszcze niegotowi.

Statusy, opinie, tierlisty i historia cen siedzą w Room na telefonie. Architektura to MVVM: ekran, ViewModel, repozytoria.

## API

Katalog: RAWG. Ceny: CheapShark, bez klucza, w USD, sklepy cyfrowe PC. Ceneo nie jest scrapowane. Skrót decyzji jest w `docs/api.md`.

Bez klucza RAWG działają: przykładowa półka, kolekcja, opinie, tierlisty, profil oraz ceny i okazje z CheapShark, o ile jest sieć.
