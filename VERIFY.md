# Checking the Java implementation

```mermaid
flowchart TD
  A["Command-line entry"] --> B["DataStore"]
  B["DataStore"] --> C["CSV persistence"]
```

[src/edutrack/EduTrack.java](src/edutrack/EduTrack.java) · [src/edutrack/data/DataStore.java](src/edutrack/data/DataStore.java) · [src/edutrack/data/CsvStore.java](src/edutrack/data/CsvStore.java) · [src/edutrack/data/RepositoryHardeningSelfTest.java](src/edutrack/data/RepositoryHardeningSelfTest.java)

The hardening harness includes schema checks, malformed query handling and stale worker results. Run it in a disposable checkout before opening the GUI with your own data.

## Reproduce the check

Run from the repository root after installing the project dependencies.

```sh
javac -encoding UTF-8 -d bin $(find src -name "*.java")
java -Djava.awt.headless=true -cp bin edutrack.data.RepositoryHardeningSelfTest
```

The JDK 21 compiler module compiled the source and the harness reported 44/44 checks passed. Headless checks leave interactive Swing behavior and live HTTP integration unverified.
