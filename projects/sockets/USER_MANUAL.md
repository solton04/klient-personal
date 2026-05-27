# Uživatelská příručka - Piškvorky (Gomoku)

## Požadavky
* Java 21 nebo novější

## Spuštění Serveru
1. Spusťte server pomocí vygenerovaného JAR souboru:
   `java -jar server-1.0.0-SNAPSHOT.jar`
2. Server automaticky naslouchá na portu `8080`.
3. Informace o připojování hráčů a zakládání místností se logují do souboru (via Logback/SLF4J) a vypisují na standardní výstup.

## Spuštění Klienta
1. Spusťte klienta pomocí vygenerovaného JAR souboru (klient má grafické rozhraní JavaFX):
   `java -jar client-1.0.0-SNAPSHOT.jar`
2. Objeví se úvodní přihlašovací obrazovka.

## Přihlášení do hry
* **IP Adresa:** Zadejte adresu serveru (pro lokální testování `127.0.0.1`).
* **Port:** Port serveru (výchozí `8080`).
* **Přezdívka:** Zvolte si unikátní jméno (pouze písmena/číslice).
* **Místnost:** Zadejte název herní místnosti (např. `M1`). Pokud místnost neexistuje, vytvoří se.

Po vyplnění klikněte na **Připojit a hrát**.

## Průběh Hry
1. Jakmile se připojíte, uvidíte herní plochu o velikosti 15x15.
2. Pokud v místnosti nikdo jiný není, uvidíte stav **"Čekejte na soupeře..."**.
3. Když se připojí druhý hráč (se stejným jménem místnosti), hra se automaticky spustí. Jeden z vás dostane křížky (`X`) a druhý kolečka (`O`).
4. Ve chvíli, kdy je na vás řada, zobrazí se nápis **"Jste na tahu!"**.
5. Klikněte na libovolné volné pole na mřížce. Tím pole zaberete. Následně hraje soupeř.

## Konec Hry
* **Výhra:** Pokud se vám podaří spojit 5 vašich symbolů v řadě (horizontálně, vertikálně nebo diagonálně), vyhráváte a hra skončí.
* **Remíza:** Pokud dojde k zaplnění všech 225 políček bez vítěze.
* V každém z těchto případů se zobrazí dialogové okno oznamující konec hry. Můžete poté kliknout na tlačítko **Odejít**, které vás vrátí na přihlašovací obrazovku.
