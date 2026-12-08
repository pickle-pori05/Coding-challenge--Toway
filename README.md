# Prompt Library – TwoWay Coding Challenge

A personal library for AI prompts: create, read, update and delete prompts,
filter them by tags, search them, and copy a prompt to the clipboard in one click.

**Stack:** Java 21 · Spring Boot 4 · Spring Data JPA · H2 (in-memory database) · HTML/CSS/JavaScript · JUnit 6

---

## 🚀 How to run (about 2 minutes)

### 1. Requirements
You only need **Java 21 or newer** (JDK). Maven is **not** needed: the project includes the Maven Wrapper (`mvnw`).

Check your Java version:
```bash
java -version
```
If Java is missing: macOS `brew install openjdk@21` · Windows/Linux: install from https://adoptium.net

### 2. Download the project
```bash
git clone https://github.com/pickle-pori05/Coding-challenge--Toway.git
cd Coding-challenge--Toway
```

### 3. Start the app (one command)
macOS / Linux:
```bash
./mvnw spring-boot:run
```
Windows:
```bash
mvnw.cmd spring-boot:run
```
The first start downloads the libraries (1–3 minutes). The app is ready when you see:
```
Started PromptsApplication in ... seconds
```

### 4. Open the app
👉 **http://localhost:8080**

Try:
1. **+ New prompt** → enter a title, the prompt text and tags (e.g. `e-mail, study`) → **Save**
2. **Search** (e.g. `EMAIL`; the search is case-insensitive, in title and body)
3. Click a **tag chip** to filter
4. **📋 Copy** → the prompt text is copied to the clipboard
5. **Edit** / **Delete**
6. Save with an empty title → you see the validation message

To stop the app: press **Ctrl + C** in the terminal.

### 5. Run the tests
```bash
./mvnw test        # Windows: mvnw.cmd test
```
Expected: `Tests run: ..., Failures: 0, Errors: 0` and `BUILD SUCCESS`.

---

## 🛠 Troubleshooting

| Problem | Solution |
|---------|----------|
| `permission denied: ./mvnw` | Run `chmod +x mvnw` once |
| `Port 8080 was already in use` | Stop the other program, or start on another port: `./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081` then open http://localhost:8081 |
| `release version 21 not supported` | Your Java is older than 21 → install JDK 21 or newer |
| The page shows "Whitelabel Error Page" | Make sure you opened `http://localhost:8080` (not `/api/prompts`), then reload with Cmd/Ctrl + Shift + R |

---

## 📡 REST API

All `/api` requests need the header `X-User-Id: <uuid>` (temporary, see "Current limitations").

| Method | URL | Description |
|--------|-----|-------------|
| GET | `/api/prompts?q=&tag=&page=0&size=20` | List prompts (search + tag filter + pagination) |
| GET | `/api/prompts/{id}` | Get one prompt |
| POST | `/api/prompts` | Create a prompt → `201 Created` |
| PUT | `/api/prompts/{id}` | Update a prompt |
| DELETE | `/api/prompts/{id}` | Delete a prompt → `204 No Content` |
| GET | `/api/tags` | List the user's tags (A → Z) |

Example:
```bash
curl -X POST http://localhost:8080/api/prompts \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 11111111-1111-1111-1111-111111111111" \
  -d '{"title":"Follow-up email","body":"Write a polite follow-up email","tags":["e-mail"]}'
```

---

## 📁 Project structure
```
src/main/java/com/twoway/prompts/
├── PromptsApplication.java        # app entry point
└── prompt/
    ├── Prompt.java                # data model (entity)
    ├── PromptRepository.java      # database queries (search, tag filter)
    ├── PromptService.java         # business logic + validation
    └── PromptController.java      # REST API
src/main/resources/
├── static/index.html              # frontend (served at http://localhost:8080)
└── application.properties         # configuration (H2 database)
src/test/java/com/twoway/prompts/prompt/
└── PromptSpecificationTest.java   # test cases T01–T15
```

---

## ⚠️ Current limitations (next steps)
- **Login is not implemented yet.** The user is identified by the `X-User-Id` header; the web page uses a fixed demo user. Next step: email + password login (Spring Security, BCrypt).
- **In-memory database (H2):** data is deleted when the app stops. Next step: PostgreSQL with `docker compose up`.
