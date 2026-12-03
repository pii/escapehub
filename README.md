# EscapeHub

Πλατφόρμα συνεργατικών αποστολών μυστηρίου με ανοιχτά δεδομένα. Εργασία εξαμήνου για το Εργαστήριο Τεχνολογίας Λογισμικού, Χειμερινό Εξάμηνο 2026–2027.

Οι παίκτες, ατομικά ή ως ομάδα, λύνουν μη γραμμικές αποστολές τύπου escape room. Συλλέγουν στοιχεία σε κοινό ημερολόγιο, λύνουν γρίφους και ψάχνουν πληροφορίες σε πραγματικά δημόσια δεδομένα (Wikidata, Open Library).

> **Κατάσταση:** Sprint 0. Υπάρχει project skeleton και τεκμηρίωση σχεδιασμού.

## Τεχνολογίες

| Περιοχή | Επιλογή |
|---------|---------|
| Backend | Java 25, Spring Boot 4.1 |
| Build | Maven (με Maven Wrapper) |
| Βάση δεδομένων | PostgreSQL 18, migrations με Flyway |
| Έλεγχοι | JUnit 5, Mockito, Spring Boot Test, Testcontainers, PIT |
| CI/CD | GitHub Actions, Docker, GitHub Container Registry |

## Εκτέλεση

Απαιτούνται:

- **JDK 25**. Το Maven δεν χρειάζεται να είναι εγκατεστημένο, γιατί το project έχει Maven Wrapper.
- **Docker** (π.χ. Docker Desktop), για την PostgreSQL.

```bash
./mvnw spring-boot:run        # Linux / macOS
.\mvnw.cmd spring-boot:run    # Windows
```

Το `spring-boot:run` ξεκινά αυτόματα την PostgreSQL από το `compose.dev.yaml` και τη σταματά όταν σταματήσει η εφαρμογή. Τα δεδομένα μένουν μέχρι να σβηστεί η βάση με `docker compose -f compose.dev.yaml down`. Οι πίνακες δημιουργούνται από τις migrations του Flyway (`src/main/resources/db/migration`).

Η εφαρμογή ξεκινά στο <http://localhost:8080>.

| Endpoint | Περιγραφή |
|----------|-----------|
| `GET /` | Αρχική σελίδα. Χωρίς όνομα παίκτη ανακατευθύνει στο `/player`. |
| `GET`, `POST /player` | Σελίδα όπου ο παίκτης δίνει μοναδικό όνομα |
| `POST /api/players` | Δημιουργία παίκτη (JSON `{"name": "..."}`). Στέλνει το cookie που τον αναγνωρίζει. |
| `GET /api/players/me` | Ο τρέχων παίκτης, ή 401 |
| `GET /teams` | Σελίδα «Οι ομάδες μου»: λίστα ομάδων, δημιουργία ομάδας, συμμετοχή με κωδικό πρόσκλησης |
| `GET /teams/{id}` | Σελίδα ομάδας με κωδικό πρόσκλησης και μέλη. Τη βλέπουν μόνο τα μέλη. |
| `POST /api/teams` | Δημιουργία ομάδας (JSON `{"name": "..."}`), με τον τρέχοντα παίκτη ως δημιουργό |
| `POST /api/teams/join` | Συμμετοχή σε ομάδα (JSON `{"inviteCode": "..."}`). 404 για άκυρο κωδικό. |
| `GET /api/teams` | Οι ομάδες του τρέχοντος παίκτη |
| `GET /api/teams/{id}` | Ομάδα με μέλη, ή 404 για όσους δεν είναι μέλη |
| `GET /missions` | Σελίδα «Αποστολές»: κατάλογος με την κατάσταση για την επιλεγμένη ομάδα (`?team=`), έναρξη, συνέχεια ή ατομικό παιχνίδι |
| `GET /playthroughs/{id}` | Σελίδα της αποστολής σε εξέλιξη: τίτλος, ομάδα, χρόνος έναρξης, διαδρομές. Μόνο για τα μέλη της ομάδας. |
| `GET /api/missions` | Οι αποστολές. Με `?teamId=` και η κατάσταση (`NOT_STARTED`, `IN_PROGRESS`, `COMPLETED`) για την ομάδα. |
| `POST /api/playthroughs` | Έναρξη αποστολής (JSON `{"missionId": "...", "teamId": 1}` ή `{"missionId": "...", "solo": true}`). 201 για νέο, 200 αν η ομάδα έχει ήδη ενεργό, 403 αν δεν είσαι ο δημιουργός. |
| `GET /api/playthroughs/{id}` | Ένα playthrough, ή 403 για όσους δεν είναι μέλη της ομάδας |
| `POST /playthroughs/{id}/journal` | Εξέταση αντικειμένου από τη σελίδα της αποστολής: το στοιχείο μπαίνει στο κοινό ημερολόγιο |
| `GET /api/playthroughs/{id}/journal` | Το κοινό ημερολόγιο, με τα νεότερα πρώτα (στοιχείο, ποιος το βρήκε, πότε). 403 για όσους δεν είναι μέλη. |
| `POST /api/playthroughs/{id}/journal` | Προσθήκη στοιχείου (JSON `{"evidenceId": "..."}`). 201 για νέο, 200 αν υπάρχει ήδη, 409 αν δεν έχει αποκαλυφθεί. |
| `POST /playthroughs/{id}/puzzles/{puzzleId}/attempts` | Απόπειρα σε γρίφο από τη σελίδα της αποστολής |
| `GET /api/playthroughs/{id}/puzzles` | Οι γρίφοι με την κατάστασή τους (`LOCKED`, `OPEN`, `SOLVED`) και την πρόοδο της ομάδας, χωρίς τις απαντήσεις. 403 για όσους δεν είναι μέλη. |
| `POST /api/playthroughs/{id}/puzzles/{puzzleId}/attempts` | Απόπειρα (JSON `{"answer": "...", "action": "...", "fields": {...}}`). Απαντά με το αποτέλεσμα (`SOLVED`, `INCORRECT`, `PROGRESS`) και τα στοιχεία που μπήκαν στο ημερολόγιο. 400 για απόπειρα που δεν ταιριάζει στον γρίφο (π.χ. άγνωστη ενέργεια), 404 για άγνωστο γρίφο, 409 για κλειδωμένο ή λυμένο γρίφο ή τύπο που δεν υλοποιήθηκε ακόμη. |
| `GET /api/hello?name=...` | Δοκιμαστικό endpoint του skeleton |
| `GET /swagger-ui.html` | Τεκμηρίωση του REST API (Swagger UI) |
| `GET /v3/api-docs` | Η περιγραφή OpenAPI του `/api/**` σε JSON |
| `GET /actuator/health` | Κατάσταση της εφαρμογής |
| `GET /actuator/info` | Έκδοση (`build.version`) και commit (`git.commit.id`) της εφαρμογής |

## Εκτέλεση με Docker

Κάθε tag `vX.Y.Z` δημοσιεύει αυτόματα το image `ghcr.io/pii/escapehub:X.Y.Z`. Για να τρέξει μια συγκεκριμένη έκδοση μαζί με PostgreSQL, χωρίς build από τον κώδικα:

```bash
ESCAPEHUB_VERSION=0.1.0 docker compose up
```

Για build του image από τον τοπικό κώδικα και εκτέλεση με τη βάση:

```bash
docker build -t ghcr.io/pii/escapehub:local .
ESCAPEHUB_VERSION=local docker compose up
```

## Έλεγχοι

```bash
./mvnw verify
```

Οι έλεγχοι με βάση δεδομένων (`@IntegrationTest`) χρησιμοποιούν PostgreSQL σε container (Testcontainers) και χρειάζονται Docker. Χωρίς Docker παραλείπονται τοπικά και εμφανίζονται ως skipped. Στο CI τρέχουν πάντα.

## Τεκμηρίωση

| Έγγραφο | Περιεχόμενο |
|---------|-------------|
| [Ομάδα ανάπτυξης](docs/team.md) | Μέλη, ρόλοι, πρόγραμμα εναλλαγής Scrum Master |
| [Definition of Done](docs/definition-of-done.md) | Πότε θεωρείται ολοκληρωμένη μια story ή ένα sprint |
| [Product backlog](docs/product-backlog.md) | Ιεραρχημένες user stories με εκτιμήσεις |
| [Αναφορά APIs](docs/api-research.md) | Wikidata και Open Library: δυνατότητες, όρια, μορφή αποκρίσεων |
| [Αρχιτεκτονική](docs/architecture.md) | Modules, μοντέλο δεδομένων, ροές, έλεγχοι, CI/CD |
| [ADRs](docs/adr/README.md) | Καταγραφή τεχνικών αποφάσεων |
| [Μορφή αρχείου αποστολής](docs/mission-format.md) | Πώς περιγράφεται μια αποστολή σε YAML και τι ελέγχεται στην εκκίνηση |
| [AI-usage log](docs/ai-usage-log.md) | Χρήση εργαλείων AI ανά sprint |
| [Sprint 0](docs/sprints/sprint-0.md) | Στόχος, παραδοτέα, review, retrospective |
| [Οδηγός συνεισφοράς](CONTRIBUTING.md) | Git workflow, pull requests, reviews, εκδόσεις |
| [Changelog](CHANGELOG.md) | Αλλαγές ανά έκδοση |
