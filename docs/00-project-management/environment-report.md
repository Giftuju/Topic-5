# Environment Verification Report

**Date of verification:** 18 December 2026
**Machine:** Apple M1 MacBook Air, macOS 27.0 (Darwin 27.0.0, arm64), 8 GB RAM, 49 GB free disk.

Everything in this report was observed by running commands on the machine; nothing is assumed.

## 1. Before Setup (observed)

| Tool | Observation | Action taken |
|------|-------------|--------------|
| Oracle JDK 27 | `/usr/libexec/java_home` → `/Library/Java/JavaVirtualMachines/jdk-27.jdk/Contents/Home`; `java -version` → 27+35 | Kept. Verified Spring Initializr offers Java 27 with Spring Boot 4.2.x → **no Java 21 install needed** |
| Maven | `mvn: command not found` | Installed Apache Maven **3.10.3** from Maven Central (`apache-maven-3.10.3-bin.tar.gz`, SHA-512 verified) into `~/tools/`, symlinked into `/opt/homebrew/bin/mvn` |
| MySQL Server | `mysql`/`mysqld` not found; no `/opt/homebrew/opt/mysql*`; nothing listening on 3306 | Installed `mysql@8.4` (8.4.13.1) with Homebrew using the local proxy, started with `brew services start mysql@8.4`, verified `SELECT VERSION()` and port 3306 |
| MySQL Workbench | **Not installed** (not in `/Applications`, not found by Spotlight). Earlier assumption corrected. | Not required: database is managed through `mysql` CLI scripts and SQL; GUI client can be installed later if desired |
| Node.js / npm | Present at `/usr/local/bin` → **v26.15.1 / npm 11.21.3** (installed 18 Dec from `node-v26.15.1.pkg` in Downloads) | Used directly |
| Git | `git version 2.54.0 (Apple Git-157)`; no `~/.gitconfig` initially | Repository initialised (`main`); on 18 Dec 2026 the student supplied the author identity (`Giftuju <giftujunwa16@gmail.com>`), configured repo-locally, and **15 logical commits** were created with real same-day timestamps; 7 more on 19 Dec, 12 on 21 Dec (tests, slides, CR-5A/CR-5B first implementation, docs) and 11 on 22 Dec (official-document verification: instructor flow, strict scoping, tests, E2E, docs; peer-testing runbook; audit fixes: fresh `updatedAt` responses via `saveAndFlush`, UTC seed timestamps) and 3 on 23 Dec (final verification screenshots, final documentation incl. report §9.1 AI Usage Log, defence/slides) and 1 on 23 Dec evening (final 23-slide PowerPoint deck + slide references) and 3 on 24 Dec (peer-testing fix `bfeb82e`, peer-testing evidence/docs, editable draw.io ERD `CourseQ-ERD.drawio` + PNG) → **54 commits** total; repository pushed to https://github.com/Giftuju/Topic-5 |
| Homebrew | 7.0.21 at `/opt/homebrew`; Cellar was empty | Used to install MySQL |
| IntelliJ IDEA, VS Code, Chrome, draw.io, Xcode CLT | Present in `/Applications` | Used: Chrome for E2E; IDE optional |
| Python | `/usr/bin/python3` 3.9.6 | Used only for small helper scripts |
| `gh` CLI | Not installed | GitHub remote creation will be done by the student in a browser; push can use HTTPS/token or SSH |

## 2. Network Findings (observed)

| Target | Direct connection | Through local VPN proxy `127.0.0.1:7890` (iKuuuVPN) |
|--------|-------------------|------------------------------------------------------|
| `repo.maven.apache.org` (Maven Central) | ✅ 200 (~1.4–2.1 s) | ✅ 200 |
| `registry.npmjs.org` | ✅ 200 (~0.8 s) | ✅ 200 |
| `start.spring.io` | ✅ 200 | ✅ 200 |
| `gitee.com` | ✅ 200 | ✅ 200 |
| `github.com` | ❌ timeout | ✅ 200 (~0.8 s) |
| `ghcr.io` (Homebrew bottles) | ✅ reachable (401 on `/v2/` is normal) | ✅ reachable |
| `formulae.brew.sh` | ❌ DNS failure | ✅ 200 |
| `dlcdn.apache.org` | ❌ timeout | ✅ 200 |

Consequences:
* Maven and npm downloads work directly (no mirror configuration needed).
* Homebrew was run with `HTTPS_PROXY=http://127.0.0.1:7890` so formula metadata and bottles downloaded reliably.
* GitHub will require the VPN proxy when pushing: `git config --global http.https://github.com.proxy http://127.0.0.1:7890` (only applies to GitHub URLs). Gitee remains a fallback allowed by the guidelines.

## 3. Changes Made to the Machine

| Change | Detail | Reversible? |
|--------|--------|-------------|
| Maven installed | `~/tools/apache-maven-3.10.3/` + symlinks `/opt/homebrew/bin/mvn`, `mvnDebug` | Yes (`rm` symlinks/folder) |
| MySQL 8.4 installed | Homebrew `mysql@8.4`, data dir `/opt/homebrew/var/mysql`, service `sh.brew.mysql@8.4` | Yes (`brew services stop mysql@8.4 && brew uninstall mysql@8.4`) |
| `~/.zshrc` typo fixed | `export PATRH=$JAVA_HOME/bin:$PATH` → `export PATH="$JAVA_HOME/bin:$PATH"` (the old line exported a misspelled variable, so Java's bin folder was never added to `PATH`) | Yes |
| `~/.zprofile` extended | Added `export PATH="/opt/homebrew/opt/mysql@8.4/bin:$PATH"` so `mysql` works in new terminals | Yes |
| Databases created | `course_qa` (main) and `course_qa_test` (tests) + user `course_app` (DML only) | Yes (`DROP DATABASE`) |

## 4. Verified Tool Versions After Setup

```
Apache Maven 3.10.3 (4234abdc…)   Java version: 27, vendor: Oracle Corporation
mvn home: /Users/mac/tools/apache-maven-3.10.3
mysql  Ver 8.4.13 for macos27.2 on arm64 (Homebrew)
Server: 8.4.13, port 3306, charset utf8mb4, collation utf8mb4_0900_ai_ci,
        innodb_ft_min_token_size = 3 (important for retrieval design)
node v26.15.1 / npm 11.21.3
git version 2.54.0 (Apple Git-157)
Google Chrome (installed), used headless by playwright-core 1.66.1
```

## 5. Dependency Compatibility Checks Performed

| Check | Result |
|-------|--------|
| `start.spring.io/metadata/client` | Default Boot 4.2.0; supported Java versions: 17, 21, 25, **27**; dependency IDs produce `spring-boot-starter-webmvc` and granular `*-test` starters |
| Maven Central `spring-boot-starter-parent` | `4.2.0.RELEASE` → 404 (Initializr internal id); `4.2.0` and **`4.2.1`** → 200. Used 4.2.1 |
| PDFBox / POI / JJWT versions | `pdfbox 3.0.8`, `poi-ooxml 6.0.1`, `jjwt 0.13.0` all exist on Maven Central |
| npm registry latest | vue 3.5.47, vite 8.4.4, @vitejs/plugin-vue 6.1.1, vue-router 5.7.5, pinia 4.1.1, axios 1.22.0, element-plus 2.14.9, vitest 5.1.2, @vue/test-utils 2.6.0, jsdom 31.3.0 — all installed and verified by build + tests |
| Hibernate schema validation | `spring.jpa.hibernate.ddl-auto=validate` starts successfully against `database/init.sql` |
| InnoDB FULLTEXT behaviour | Verified by SQL experiment: stopwords ignored; no stemming (prefix `*` compensates); tokens shorter than 3 characters never indexed; **rows only visible to MATCH after COMMIT** |

## 6. Still Unverified / Pending

* No Git blockers remain: the remote is https://github.com/Giftuju/Topic-5 and commits are pushed after each work session (21 Dec: `8dc5bd7`; 22 Dec: after the official-document corrections, the audit fixes and the documentation updates; 23 Dec: after the final verification screenshots, final documentation and defence/slides updates, then the final 23-slide PowerPoint deck (51 commits), then the peer-testing fix and evidence updates, and the editable draw.io ERD commit (54 commits, 24 Dec) — confirmed in sync; see the daily log). Keep committing real work each day.
* MySQL Workbench installation — not present; not needed for the project.
* The student's personal ability to rebuild the project from the README on a clean terminal — to be
  practised before the defence (commands are all documented).
