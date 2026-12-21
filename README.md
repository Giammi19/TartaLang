# TartaLang

Compilatore per **TartaLang**, un linguaggio di *turtle graphics* in cui numeri puri (`num`), lunghezze (`length`) e angoli (`angle`) sono tipi distinti verificati a *compile-time*.

Il compilatore è scritto in **Java 17** usando **ANTLR 4** per lexer e parser, e traduce i programmi `.tarta` in **LLVM IR testuale** (`.ll`), senza librerie LLVM né MLIR. Il file `.ll` viene poi compilato con `clang` in un eseguibile che stampa comandi grafici su `stdout`, tradotti infine in **SVG** dal renderer Java `TurtleRenderer`.

---

## Architettura della compilazione

1. Analisi lessicale e sintattica (ANTLR 4) → *parse tree*
2. Costruzione dell'AST (Visitor) → AST non annotato
3. Analisi semantica, passata 1 → tabella globale funzioni `F`
4. Analisi semantica, passata 2 → *scope* e *type checking*, AST tipizzato + tabelle locali `T`
5. Analisi semantica, passata 3 → analisi dei `return` e del codice irraggiungibile
6. *Constant folding* e controlli sulle costanti → AST semplificato
7. Generazione LLVM IR → file `.ll`

Gli errori vengono stampati su `stderr` nel formato `file:riga:colonna: errore: testo` (e `errore lessicale:` per gli errori del lexer), con colonna **1-based** e codice di uscita `1` se è presente almeno un errore (`0` altrimenti).

---

## Struttura del progetto

```text
TartaLang/
├── grammar/              # Grammatica ANTLR 4 (TartaLang.g4)
├── gen/                  # File Java generati da ANTLR (ignorati da Git)
├── src/                  # Codice sorgente Java del compilatore e del renderer
│   └── Main.java
├── out/                  # File .class compilati da javac (ignorati da Git)
├── tests/                # Programmi .tarta di test
├── antlr-4-complete.jar  # ANTLR 4.13.2 complete jar (ignorato da Git)
├── mappa.md              # Appunti personali su file, classi e metodi
├── diario_AI.md          # Diario dell'uso dell'AI durante lo sviluppo
└── .gitignore
```

---

## Requisiti

- **Java 17 (JDK)** (`java` e `javac`)
- **ANTLR 4** (`antlr-4-complete.jar`, versione 4.13.2)
- **`clang`** (per compilare il file `.ll`)
- **`git`**

---

## Configurazione dell'ambiente

### 1. Scaricare ANTLR 4

Scarica `antlr-4-13.2-complete.jar` dalla pagina ufficiale [antlr.org/download.html](https://www.antlr.org/download.html) e salvalo nella radice del progetto rinominandolo `antlr-4-complete.jar`:

```zsh
curl -L -o antlr-4-complete.jar https://www.antlr.org/download/antlr-4-13.2-complete.jar
```

Verifica che funzioni:

```zsh
java -jar antlr-4-complete.jar
```

### 2. Verificare Java 17, `clang` e `git`

```zsh
java -version
javac -version
clang --version
git --version
```

Se su **macOS** sono installati più JDK e quello attivo non è il 17, puoi vedere l'elenco con:

```zsh
/usr/libexec/java_home -V
```

e attivare Java 17 solo nella sessione corrente del terminale (esempio con JDK 17 Oracle):

```zsh
export JAVA_HOME="/Library/Java/JavaVirtualMachines/jdk-17.jdk/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
```

### 3. Creare le cartelle di lavoro (se non presenti)

```zsh
mkdir -p grammar gen src out tests
```

---

## Generazione, compilazione ed esecuzione

### Generare lexer e parser da ANTLR

```zsh
java -jar antlr-4-complete.jar -visitor -no-listener -o gen -Xexact-output-dir grammar/TartaLang.g4
```

### Compilare il compilatore

```zsh
javac -cp "antlr-4-complete.jar" -d out gen/*.java src/Main.java
```

### Eseguire il compilatore (stato attuale: Fase 1)

```zsh
java -cp "out:antlr-4-complete.jar" Main tests/valido_6_1.tarta
```

*(Su Windows con prompt nativo il separatore del classpath è `;` anziché `:`; in Git Bash o WSL resta `:`.)*

### Pipeline completa prevista a fine progetto

```zsh
java -cp "out:antlr-4-complete.jar" Main disegno.tarta -o disegno.ll
clang disegno.ll -o disegno
set -o pipefail
./disegno | java -cp out TurtleRenderer > disegno.svg.tmp && mv disegno.svg.tmp disegno.svg
```
