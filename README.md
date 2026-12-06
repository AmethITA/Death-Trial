# Death Trial

**Death Trial** è una mod per Minecraft Java 26.3 con NeoForge 26.3 (Java 25).

## Meccanica
- Alla prima morte, il giocatore viene salvato e trasferito in **The Last Trial**.
- La dimensione contiene un percorso parkour sospeso, senza mob.
- Non è possibile rompere o piazzare blocchi durante la prova.
- Cadere riporta all'inizio del percorso.
- Completando il percorso, il giocatore torna alla posizione in cui è morto e riceve una seconda possibilità.
- Morire nella prova blocca l'accesso al mondo: il blocco viene salvato nei dati persistenti del giocatore e applicato anche ai successivi accessi.

Minecraft non consente a una mod di cancellare in sicurezza il file di un mondo mentre è aperto. Death Trial usa quindi un blocco persistente dell'accesso dopo il fallimento, senza rischiare di corrompere il salvataggio.

## Installazione
1. Installa Minecraft 26.3 e NeoForge 26.3.
2. Avvia il gioco una volta.
3. Copia il file deathtrial-1.0.0.jar nella cartella mods.
4. Avvia il mondo.

È richiesta Java 25.

## Compilazione
Con Gradle 9.2.1 e Java 25, esegui il comando gradle build. Il JAR viene generato in build/libs.

## Download
Dopo ogni push, GitHub Actions compila la mod e pubblica il JAR come artefatto scaricabile nella pagina Actions del repository.
