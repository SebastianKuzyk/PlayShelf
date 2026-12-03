# PlayShelf

Półka gracza w stylu Trakt: plakaty, statusy, opinie, tierlisty i ceny. Projekt otwiera się w Android Studio z katalogu głównego.

## Uruchomienie

1. Otwórz ten katalog w Android Studio (JDK 17 lub nowszy, Android SDK 35).
2. Zbuduj i uruchom. Katalog i okładki biorą się ze Steam i nie potrzebują klucza.
3. Przy pierwszym starcie załóż konto. Hasło zostaje na telefonie, skrócone, nie jako jawny tekst.

## Co jest na ekranach

- **Logowanie** — rejestracja i logowanie na tym urządzeniu. Wylogowanie jest w profilu.
- **Odkrywaj** — rzędy ze zdjęciami: bestsellery, wyprzedaż, nowości, nadchodzące.
- **Szukaj** — z paska na Odkrywaj, wyniki ze Steam.
- **Gra** — okładka, opis, status, ocena i opinia, porównanie cen.
- **Kolekcja** — Gram, Ukończone, Backlog, Porzucone, Lista życzeń. Osobna dla każdego konta.
- **Okazje** — darmowe gry, duże obniżki i ceny listy życzeń.
- **Listy** — własne tierlisty S–F z gier, które już śledzisz.
- **Profil** — liczniki półki i wylogowanie. Znajomi są opisani jako jeszcze niegotowi.

Statusy, opinie, tierlisty i historia cen siedzą w Room na telefonie. Architektura to MVVM: ekran, ViewModel, repozytoria.

## API

Katalog i zdjęcia: publiczne API sklepu Steam, bez klucza. Ceny: CheapShark, bez klucza, w USD, sklepy cyfrowe PC. Ceneo nie jest scrapowane. Skrót decyzji jest w `docs/api.md`.
