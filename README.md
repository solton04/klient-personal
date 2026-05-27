# 4IT353 2026 - Piškvorky (Gomoku)

## Název hry
Piškvorky (Gomoku)

## Tým
* Vojtěch Soldán (Klient)
* Jaromír Mondschein (Server)

## Stručný návod na kompilaci, sestavení a spuštění
1. Následující příkaz spustí sestavení celého projektu a vygeneruje tzv. fat-JAR pro server i klienta:
   ```bash
   cd projects/sockets
   mvn clean package
   ```
2. **Spuštění serveru:**
   ```bash
   java -jar server/target/server-1.0.0-SNAPSHOT.jar
   ```
3. **Spuštění klienta:**
   Otevřete nové okno terminálu a spusťte:
   ```bash
   java -jar client/target/client-1.0.0-SNAPSHOT.jar
   ```

## Seznam známých chyb
* Nejsou známy žádné kritické chyby. Pokud server spadne, klient zobrazí varování o ztrátě spojení, ale do hry je třeba se znovu přihlásit po restartu serveru.
* Uživatelské jméno musí být unikátní pro celý server, i když hráči hrají v různých místnostech.

## Popis odchylek oproti původnímu zadání
* Nebyly identifikovány žádné odchylky. Architektura plně podporuje multi-client připojení a běží přes TCP s textovým protokolem definovaným v zadání.

Další detaily k uživatelskému ovládání najdete v souboru `USER_MANUAL.md`.
