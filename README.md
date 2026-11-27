# My School Diary

[![CI](https://img.shields.io/github/actions/workflow/status/sparetimedev-labs/myschooldiary/ci.yml?style=flat-square&logo=githubactions&logoColor=white&label=CI)](https://github.com/sparetimedev-labs/myschooldiary/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/sparetimedev-labs/myschooldiary?style=flat-square&logo=github&color=4B8BBE)](https://github.com/sparetimedev-labs/myschooldiary/releases)
![Android](https://img.shields.io/badge/Android-API%2026%2B-3DDC84?style=flat-square&logo=android&logoColor=white)
![iOS](https://img.shields.io/badge/iOS-15.0%2B-000000?style=flat-square&logo=apple&logoColor=white)
[![License](https://img.shields.io/badge/License-MIT%20%2B%20Commons%20Clause-F5A623?style=flat-square)](LICENSE)

![Kotlin](https://img.shields.io/badge/dynamic/toml?url=https%3A%2F%2Fraw.githubusercontent.com%2Fsparetimedev-labs%2Fmyschooldiary%2Fmain%2Fgradle%2Flibs.versions.toml&query=%24.versions.kotlin&label=Kotlin&color=7F52FF&style=flat-square&logo=kotlin&logoColor=white)
![ComposeMultiplatform](https://img.shields.io/badge/dynamic/toml?url=https%3A%2F%2Fraw.githubusercontent.com%2Fsparetimedev-labs%2Fmyschooldiary%2Fmain%2Fgradle%2Flibs.versions.toml&query=%24.versions.composeMultiplatform&label=Compose%20Multiplatform&color=4285F4&style=flat-square&logo=jetpackcompose&logoColor=white)
![Ktor](https://img.shields.io/badge/dynamic/toml?url=https%3A%2F%2Fraw.githubusercontent.com%2Fsparetimedev-labs%2Fmyschooldiary%2Fmain%2Fgradle%2Flibs.versions.toml&query=%24.versions.ktor&label=Ktor&color=087CFA&style=flat-square&logo=ktor&logoColor=white)
![RoomKMP](https://img.shields.io/badge/dynamic/toml?url=https%3A%2F%2Fraw.githubusercontent.com%2Fsparetimedev-labs%2Fmyschooldiary%2Fmain%2Fgradle%2Flibs.versions.toml&query=%24.versions.room&label=Room%20KMP&color=3DDC84&style=flat-square&logo=sqlite&logoColor=white)
![Offline-First](https://img.shields.io/badge/Offline--First-100%25-2EA043?style=flat-square)
![Privacy](https://img.shields.io/badge/Privacy-Zero%20Server-6E40C9?style=flat-square&logo=shield&logoColor=white)
![Pixel Art](https://img.shields.io/badge/UI-Pixel%20Art-FF6B6B?style=flat-square)

App **Android e iOS** personale, sicura e **offline-first** per consultare i compiti del registro elettronico **Argo DIDUP (Famiglia)**, con in più strumenti quotidiani come **Orario Scolastico**, **Zaino** e **Calendario**.
Ha un aspetto **Pixel Art** curato nei dettagli e nessun server di terze parti: **nessun dato personale o scolastico lascia il tuo dispositivo**.
È sviluppata con **Kotlin Multiplatform + Compose Multiplatform**: un'unica base di codice e un'unica UI per Android e iOS.

---

## Indice

- [Cos'è e cosa fa](#cosè-e-cosa-fa)
  - [Funzionalità](#funzionalità)
  - [Come vengono usate le tue credenziali](#come-vengono-usate-le-tue-credenziali)
  - [Backup e condivisione dell'orario](#backup-e-condivisione-dellorario)
- [Parte tecnica](#parte-tecnica)
  - [Architettura e Stack](#architettura-e-stack)
  - [Integrazione Argo DIDUP](#integrazione-argo-didup)
  - [Design System e Pixel Art](#design-system-e-pixel-art)
  - [Sicurezza (dettagli tecnici)](#sicurezza-dettagli-tecnici)
  - [Guida alla Build e ai Test](#guida-alla-build-e-ai-test)
  - [Build e Release iOS](#build-e-release-ios)
- [Ringraziamenti](#ringraziamenti)
- [Licenza e Note Legali](#licenza-e-note-legali)

---

## Cos'è e cosa fa

My School Diary legge i compiti assegnati dai docenti sul registro Argo e li mostra in un diario semplice e veloce. I dati vengono salvati sul telefono: anche senza connessione (o a sessione scaduta) vedi l'ultima versione sincronizzata, con un banner che te lo segnala.

### Funzionalità

- **Diario giornaliero**: si apre sui compiti di **domani** (saltando il fine settimana). Tocca un compito per segnarlo come "fatto" (compare una coccarda).
- **Vista settimanale**: riepilogo da lunedì a venerdì con l'avanzamento `fatti/totali`; toccando un giorno si apre il suo dettaglio nel Diario.
- **Calendario**: vista per giorno, mese e anno, con indicatore della presenza di compiti svolti o da svolgere in ciascun giorno.
- **Orario scolastico**: consulta e modifica l'orario settimanale (lunedì–venerdì, 6 ore), con salvataggio automatico e possibilità di condivisione con i compagni.
- **Zaino**: mostra i libri da preparare in base all'orario del giorno dopo.
- **Materie personalizzabili**: scegli icona (24 disponibili) e colore (16 tonalità) per ogni materia.
- **Alert**: segnala i compiti senza data di consegna e gli eventuali errori di sincronizzazione.
- **Impostazioni**: sincronizzazione manuale, backup e ripristino, tutorial e logout sicuro.
- **Tutorial interattivo**: un tour passo-passo con la mascotte Shiba **Haru**.
- **Accesso rapido**: dopo il primo login puoi rientrare con impronta digitale, Face ID/Touch ID o PIN/passcode del telefono.
- **Android e iOS**: stessa esperienza e stessa interfaccia pixel art su entrambe le piattaforme.

### Come vengono usate le tue credenziali

Le credenziali Argo servono solo per collegarsi al registro. Restano cifrate sul telefono (Keystore su Android, Keychain su iOS) e non passano da nessun server intermedio. Lo schema mostra come funzionano l'accesso con credenziali e quello con impronta/PIN:

```mermaid
flowchart TD
    subgraph INGRESSO ["Modalità di Accesso"]
        M1["📝 Inserimento Credenziali<br/>(Codice Scuola, Utente, Password)"]
        M2["👆 Biometria / PIN Dispositivo<br/>(Impronta, Face ID o PIN)"]
    end

    subgraph SICUREZZA ["Sicurezza Locale (Android Keystore / iOS Keychain)"]
        K1["Cifratura Password a Riposo<br/>(AES-GCM Keystore / Keychain)"]
        K2["Decifratura tramite Biometria<br/>(Sblocco Chiave Hardware)"]
    end

    subgraph ARGO ["Autenticazione & Protocollo Argo"]
        SSO["Handshake OAuth2 con PKCE<br/>(Catena SSO & Scambio Token)"]
        API["Doppio Step DIDUP Famiglia<br/>(POST /login ➔ POST /dashboard)"]
    end

    subgraph APP ["Architettura Offline-First"]
        ROOM[("📦 Room Database Locale<br/>(Compiti, Materie, Orario)")]
        UI["📱 Schermata Diario<br/>(Consultazione & Spunta Fatto)"]
    end

    %% Flusso Inserimento Credenziali
    M1 -->|Primo accesso o re-login| SSO
    M1 -.->|Memorizzazione sicura| K1

    %% Flusso Biometrico
    M2 -->|Autenticazione OS riuscita| K2
    K2 -->|Credenziali recuperate| SSO

    %% Flusso Protocollo e Persistenza
    SSO -->|Token OAuth2 validi| API
    API -->|Sincronizzazione dati| ROOM
    ROOM -->|Lettura reattiva Flow| UI
```

### Backup e condivisione dell'orario

Poiché non ci sono server né backup cloud, puoi esportare e importare i tuoi dati in un file JSON:
- **Backup completo**: compiti segnati come fatti, icone e colori delle materie, orario.
- **Solo orario**: puoi condividerlo con i compagni di classe.
- **Mai inclusi**: credenziali, sessioni, dati anagrafici e testi dei compiti (vengono sempre riscaricati da Argo).

---

# Parte tecnica

## Architettura e Stack

Il progetto è un build Gradle a due moduli più un host Xcode:

```text
myschooldiary/
├── app/        # Guscio Android sottile: MainActivity, AndroidManifest, FileProvider, firma e R8
├── shared/     # Modulo Kotlin Multiplatform + Compose Multiplatform (logica + UI condivise)
│   └── src/
│       ├── commonMain/     # Codice condiviso Android/iOS (vedi sotto)
│       ├── androidMain/    # Implementazioni Android (Keystore, BiometricPrompt, OkHttp, SAF)
│       ├── iosMain/        # Implementazioni iOS (Keychain, LocalAuthentication, Darwin, UIKit)
│       ├── commonTest/     # Test condivisi (JVM e iOS Simulator)
│       ├── androidUnitTest/ e iosTest/
└── iosApp/     # Host Xcode SwiftUI (iosApp.xcodeproj, Info.plist)
```

Package di `shared/src/commonMain/kotlin/it/sparetimedevlabs/myschooldiary/`:

```text
├── di/          # AppContainer: dependency injection manuale, nessun framework
├── model/       # Modelli dati puri Kotlin (kotlinx-datetime), normalizzazione testo, chiave sintetica deterministica SHA-256
├── didup/       # Client Ktor a 2 step, protocollo OAuth2/PKCE, parser SSO e Dashboard, gestione errori
├── data/        # Room KMP, DAO (compiti, profili, fatto, alert, sync_meta, orario), SyncManager, backup/condivisione orario
├── security/    # SecretStore, SessionStore, AuthOutcome, CryptoPrimitives (contratti expect/actual)
├── design/      # Design system: PixelPalette, PixelSprite, CatalogoSprite, faldoni e card retrò
├── tutorial/    # Motore del tutorial interattivo: TutorialHost, TutorialOverlay, HaruDialog, ManinaPuntatore, dati demo
└── ui/          # Schermate Compose Multiplatform (Login, Splash, Diario, Settimana, Calendario, Orario, Zaino, Alert, Materie, Impostazioni, Menu)
```

| Area | Tecnologia |
|---|---|
| **Linguaggio** | Kotlin 2.1.20 (JVM target 17, Java 17/21 toolchain) |
| **UI condivisa** | Compose Multiplatform 1.7.3 (Material3) su Android e iOS |
| **Database Locale** | Room KMP 2.7.1 + KSP con `BundledSQLiteDriver` (file `myschooldiary.db`) |
| **Networking** | Ktor 3.1.1 (engine `OkHttp` su Android, `Darwin` su iOS) + Kotlinx Serialization JSON 1.8.0 |
| **Date e orari** | `kotlinx-datetime` |
| **Sicurezza Android** | Android Keystore AES-256-GCM + `androidx.biometric` (`BiometricPrompt` con `CryptoObject`) |
| **Sicurezza iOS** | Keychain + `LocalAuthentication` (Face ID / Touch ID / passcode) |
| **SDK Android** | `compileSdk 36`, `minSdk 26` (Android 8.0+), `targetSdk 36` |
| **iOS** | iOS 15.0+, target `iosArm64` e `iosSimulatorArm64` |

### Stack iOS

L'app iOS **non è una riscrittura nativa**: riusa il 100% di logica e interfaccia di `:shared`.
- **UI**: Compose Multiplatform (rendering Skia), ospitata da un guscio SwiftUI minimale (`iosApp/`) che espone `MainViewController`.
- **Codice**: Kotlin/Native, compilato come framework Apple tramite `./gradlew :shared:embedAndSignAppleFrameworkForXcode`.
- **Dati e rete**: Room KMP con SQLite bundled, Ktor + `Darwin` (`NSURLSession`, redirect disabilitati per gestire manualmente la catena SSO).
- **Sicurezza**: Keychain (`kSecAttrAccessibleWhenUnlockedThisDeviceOnly` per la sessione, `WhenPasscodeSetThisDeviceOnly` + `userPresence` per la password di sblocco rapido).
- **File `.mydiary`**: apertura tramite `onOpenURL` e pickers/share UIKit.

---

## Integrazione Argo DIDUP

Tutte le costanti e gli endpoint del protocollo Argo sono centralizzati in [`ArgoConfig.kt`](shared/src/commonMain/kotlin/it/sparetimedevlabs/myschooldiary/didup/ArgoConfig.kt).

### Endpoint e Protocollo a 2 Step

| Parametro / Endpoint | Valore |
|---|---|
| **API Base** | `https://www.portaleargo.it/appfamiglia/api/rest/` |
| **Step 1 — Login Applicativo** | `POST login` (restituisce `token` profilo, `codMin` e `opzioni`) |
| **Step 2 — Dashboard** | `POST dashboard/dashboard` (invia `x-auth-token`, `x-cod-min` e `opzioni`) |
| **OAuth2 Authorize** | `https://auth.portaleargo.it/oauth2/auth` |
| **OAuth2 Token** | `https://auth.portaleargo.it/oauth2/token` |
| **SSO Login** | `https://www.portaleargo.it/auth/sso/login` |
| **Client ID** | `72fd6dea-d0ab-4bb9-8eaa-3ac24c84886c` |
| **Redirect URI** | `it.argosoft.didup.famiglia.new://login-callback` |
| **Scopes** | `openid offline profile user.roles argo` |
| **Header Versione** | `argo-client-version` (default: `1.30.3`) |
| **Header Scadenza** | `x-date-exp-auth` (formato: `yyyy-MM-dd HH:mm:ss.SSS`) |
| **Header Profilo Scuola** | `x-auth-token` e `x-cod-min` (estratti dallo step `POST login`) |

> **Nota su OAuth2 e Redirect URI**: Il `redirect_uri` appartiene allo schema custom dell'app ufficiale Argo (`it.argosoft.didup.famiglia.new`). Per questo motivo, l'autenticazione è eseguita a livello programmatico (con Ktor, redirect nativi disabilitati su OkHttp e Darwin) via form SSO con generazione di PKCE (`code_challenge` S256 e `code_verifier`), raccogliendo i cookie e seguendo manualmente la catena di redirect `Location` per estrarre il `code`.

### Override Versione Argo Client

Per proteggersi da eventuali HTTP `410 Gone` (versione client obsoleta) senza dover rilasciare un aggiornamento dell'app, è possibile configurare un override manuale locale della versione client Argo direttamente dalla schermata **Impostazioni**.  
In assenza di override manuale o dopo il suo ripristino, l'applicazione ricade in modo trasparente sul valore predefinito definito in `ArgoConfig.DEFAULT.clientVersion`.

---

## Design System e Pixel Art

Il design dell'applicazione segue regole pixel art rigorose per garantire massima nitidezza e fedeltà grafica su qualsiasi risoluzione e densità di schermo.

### Tipografia e Nitidezza Pixel

Font personalizzato **Pixelify Sans** ([licenza SIL OFL 1.1](docs/pixelify_sans_ofl.txt)) e font bitmap retrò (**m5x7**, **monogram**), condivisi come risorse Compose Multiplatform e definiti in [`PixelFont.kt`](shared/src/commonMain/kotlin/it/sparetimedevlabs/myschooldiary/design/PixelFont.kt) e applicati tramite `DiarioTheme` in [`Theme.kt`](shared/src/commonMain/kotlin/it/sparetimedevlabs/myschooldiary/design/Theme.kt).
- **`TestoPixelNitido`**: esegue il rendering dei font bitmap a multipli interi esatti di 16px senza antialiasing (`Paint` su Android, `Font` Skia con `FontEdging.ALIAS` su iOS).
- **`TestoPixelColorato`** ([`TestoPixelColorato.kt`](shared/src/commonMain/kotlin/it/sparetimedevlabs/myschooldiary/design/TestoPixelColorato.kt)): preserva i colori originali dei testi anche su dispositivi con l'impostazione di accessibilità Android *Testo ad alto contrasto* (HCT) attiva (su iOS non necessario), disegnando i contorni vettoriali dei glifi tramite `Paint.getTextPath` e mantenendo il nodo semantico per l'accessibilità.

### Geometria e Ombre

- **Ombre Dure e Bevel**: non si usa `shadowElevation` (che genera blur sfocato anti-pixel-art). Le ombre e i rilievi tridimensionali dei faldoni (`RetroFolderBox`, `RetroMultiTabFolderBox`) e dei bottoni (`PixelRetroButton`) sono disegnati al pixel tramite `Canvas` e `drawBehind`.
- **Griglia a Multipli di 8px**: dimensioni dei componenti, padding e margini scalano su multipli coerenti (8dp, 16dp, 24dp, 32dp, 48dp).

### Catalogo Sprite e Abbinamento Automatico

Tutti gli sprite sono matrici di caratteri (`PixelSprite`: `.` = trasparente, `A` = primario, `B` = secondario) definiti in [`CatalogoSprite.kt`](shared/src/commonMain/kotlin/it/sparetimedevlabs/myschooldiary/design/CatalogoSprite.kt) e scalati dinamicamente in base alla densità dello schermo tramite `geometriaIn()`:
- **Catalogo 24 materie** (matrice 8×8 con tag semantici per l'associazione automatica dal nome della materia): `matematica`, `italiano`, `inglese`, `lingua`, `storia`, `geografia`, `scienze`, `fisica`, `chimica`, `biologia`, `arte`, `musica`, `tecnologia`, `informatica`, `ed. civica`, `ed. fisica`, `laboratorio`, `scienze motorie`, `religione`, `economia`, `diritto`, `spagnolo`, `francese`, `altro`.
- **Icone UI e `SpriteVuoto`**: icone pixel art per navigazione, login e stati vuoti (`StatoVuotoCompiti`).

---

## Sicurezza (dettagli tecnici)

- **Crittografia a riposo (Android)**: sessione e metadati account sono cifrati con una chiave Android Keystore `AES/GCM/NoPadding` (IV casuale per ogni scrittura). Per il ri-login biometrico la password è cifrata con una chiave Keystore vincolata all'autenticazione utente (`BIOMETRIC_STRONG` + `DEVICE_CREDENTIAL` con `CryptoObject` da API 30; su API 26–29 `BIOMETRIC_STRONG` oppure PIN di sistema). `androidx.security:security-crypto` e Tink non sono più usati.
- **Crittografia a riposo (iOS)**: sessione e metadati sono elementi Keychain `WhenUnlockedThisDeviceOnly` (esclusi da backup iCloud/Finder); la password di sblocco rapido usa `WhenPasscodeSetThisDeviceOnly` con `kSecAccessControlUserPresence` (Face ID/Touch ID con fallback passcode) e rileva i cambi di enrollment biometrico tramite `evaluatedPolicyDomainState`.
- **Invalidazione chiavi**: cambio biometria o rimozione del blocco schermo producono l'esito `KeyInvalidated`: le credenziali salvate vengono eliminate, il database locale è preservato e si torna al login manuale.
- **Protezione schermata di login**: `FLAG_SECURE` su Android; su iOS una schermata di privacy copre il contenuto quando l'app perde il focus.
- **HTTPS only**: `ArgoConfig` accetta solo endpoint `https://` su host `*.portaleargo.it`; nessuna telemetria, analytics o crash-reporting.
- **Nessun Log Sensibile**: password, codici di autorizzazione e token sono redatti (`toString()` protetto) e non vengono mai scritti in Logcat o nei messaggi di eccezione.
- **Backup Cloud Disabilitato**: `android:allowBackup="false"` nel manifest (e item Keychain `ThisDeviceOnly` su iOS) impedisce l'estrazione non autorizzata di dati o preferenze tramite backup cloud di terze parti.

---

## Guida alla Build e ai Test

### Prerequisiti

- **JDK**: Java 21 (o JDK 17)
- **Android SDK**: Build-Tools `36.0.0`, Platform `android-36`
- **Gradle**: incluso tramite wrapper `./gradlew`
- **iOS (opzionale)**: macOS con Xcode e simulatore iOS 15+ (necessario solo per eseguire/impacchettare l'app iOS; la compilazione `.klib` iOS funziona anche su Linux)

### Esecuzione Test e Lint

```bash
# Esecuzione dei test unitari condivisi e Android (JVM)
./gradlew :shared:testDebugUnitTest :app:testDebugUnitTest

# Verifica compilazione iOS (anche su Linux)
./gradlew :shared:compileKotlinIosArm64 :shared:compileKotlinIosSimulatorArm64

# Test su iOS Simulator (solo macOS)
./gradlew :shared:iosSimulatorArm64Test

# Esecuzione dei test strumentati su emulatore o dispositivo collegato
./gradlew connectedDebugAndroidTest

# Analisi statica del codice (deve terminare con 0 errori)
./gradlew :app:lintDebug
```

### Test Strumentati in Container

Nella cartella [`ci/Dockerfile`](ci/Dockerfile) è definito l'ambiente containerizzato con JDK 21 e Android SDK 36. Se si dispone di un'immagine container con emulatore headless (`localhost/android-emulator`) e accesso a `/dev/kvm`, è possibile eseguire l'intera suite strumentata senza installare Android Studio sull'host:

```bash
docker run --rm \
  --device /dev/kvm \
  --group-add keep-groups \
  -v "$PWD:/project:z" \
  -v "$HOME/.gradle:/root/.gradle:z" \
  localhost/android-emulator \
  /usr/local/bin/start-emulator \
  ./gradlew connectedDebugAndroidTest
```

### Generazione APK

```bash
# 1. APK di Debug (firmato con app/debug.keystore condiviso, pronto all'installazione)
./gradlew assembleDebug
# File generato: app/build/outputs/apk/debug/app-debug.apk

# 2. APK di Release (ottimizzato e ridotto con R8/ProGuard)
./gradlew assembleRelease
# File generato: app/build/outputs/apk/release/app-release-unsigned.apk
```

### Build e Release iOS

Su macOS, apri `iosApp/iosApp.xcodeproj` in Xcode (la build phase *Compile Kotlin Framework* compila `:shared` in automatico) oppure da terminale:

```bash
# Simulator
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Release -sdk iphonesimulator ARCHS=arm64 CODE_SIGNING_ALLOWED=NO

# Dispositivo, senza firma (per sideloading con AltStore/SideStore)
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Release -sdk iphoneos CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO
```

La pipeline GitHub Actions ([`ci.yml`](.github/workflows/ci.yml)) esegue su Linux test, lint e APK, su `macos-latest` i test iOS e il packaging. Sui tag `v*` pubblica nella GitHub Release: APK + `.sha256`, `.app.zip` per Simulator e `.ipa` (**unsigned** di default; firmato se sono configurati i secret Apple `APPLE_CERTIFICATE_BASE64`, `APPLE_CERTIFICATE_PASSWORD`, `APPLE_PROVISIONING_PROFILE_BASE64`).

### Esecuzione su Emulatore e Dispositivo USB

#### Su Emulatore Android

```bash
# Installazione diretta tramite Gradle
./gradlew :app:installDebug

# Avvio dell'applicazione
adb -e shell am start -n it.sparetimedevlabs.myschooldiary.debug/it.sparetimedevlabs.myschooldiary.MainActivity

# Log dell'applicazione
adb -e logcat -s MySchoolDiary
```

#### Su Dispositivo Fisico USB

1. Abilita **Opzioni Sviluppatore** e **Debug USB** sullo smartphone Android.
2. Collega il cavo USB e autorizza l'impronta RSA del computer.
3. Esegui i comandi:

```bash
# Verifica dispositivo collegato
adb devices

# Installazione APK (il flag -d seleziona il dispositivo USB)
adb -d install -r app/build/outputs/apk/debug/app-debug.apk

# Avvio applicazione
adb -d shell am start -n it.sparetimedevlabs.myschooldiary.debug/it.sparetimedevlabs.myschooldiary.MainActivity

# Logcat del telefono
adb -d logcat | grep "it.sparetimedevlabs.myschooldiary"
```

---

## Ringraziamenti

Un ringraziamento speciale all'artista [**risha-artist**](https://github.com/risha-artist) per aver gentilmente concesso il permesso di utilizzare elementi del suo lavoro **shibasgarden** all'interno dell'app.

*Special thanks to the artist [**risha-artist**](https://github.com/risha-artist) for kindly granting permission to use elements from their work **shibasgarden** in this app.*

---

## Licenza e Note Legali

Questo software è distribuito sotto **MIT License with Commons Clause Restriction** (vedi [`LICENSE`](LICENSE)).
Sei libero di usare, modificare e distribuire questo software gratuitamente ma ne è proibita la vendita o offrirlo come servizio a pagamento.

Questo software è un progetto indipendente, **non ufficiale** e privo di qualunque scopo di lucro o affiliazione commerciale.  
Non è approvato, sponsorizzato o supportato da **Argo Software S.r.l.**  
I marchi *Argo*, *DiDUP* e *Argo Famiglia* appartengono ai rispettivi proprietari. L'utilizzo di tali denominazioni è unicamente a scopo descrittivo e identificativo della compatibilità del servizio.
