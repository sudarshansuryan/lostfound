# Lost & Found AI 🔎

Reuniting people who lost their belongings with the people who found them.

| Part | Technology |
|---|---|
| Frontend | HTML, CSS, JavaScript, Bootstrap 5 (CDN) |
| Backend | Java 17 + Spring Boot 3 (REST API) |
| Database | MySQL (or H2 for a quick demo) |
| Login | Register / Login with BCrypt passwords + token |
| AI Matching | Java-based (keyword similarity + category + color + location + date) |
| Image Recognition | Free pre-trained **MobileNet** (TensorFlow.js, runs in the browser) |
| AI Chatbot | Free rule-based chatbot (`ChatbotService`) |
| Image Storage | Local `uploads/` folder |

## Team 🎓

A group project by **Sudarshan**, **Gayatri Mahashetty**, **Atulkrishna Kiran**, **Bhoomika Panchal** and **Bhavani Toran**.
Their names appear on the home page ("Meet the Team"), on `/about.html` and in the footer of every page.
To change the names, edit the `TEAM` list at the top of `src/main/resources/static/js/app.js`
(and the chatbot reply in `ChatbotService.java`).

## How to run it in VS Code

### 1. One-time setup
1. Install **JDK 17 or newer** (check with `java -version`).
2. Install **Maven** (check with `mvn -v`). The VS Code Java extension can also handle Maven for you.
3. Install the VS Code extension **Extension Pack for Java** (Microsoft). It is also recommended via `.vscode/extensions.json`.
4. In VS Code use `File > Open Folder...` and open this `lost-and-found` folder.

### 2A. Easiest: no MySQL needed (H2 demo mode)
In the terminal (`Ctrl + ~`):

```bash
mvn spring-boot:run "-Dspring-boot.run.profiles=h2"
```

> **Windows PowerShell:** keep the quotes around `-Dspring-boot.run.profiles=h2`, otherwise PowerShell splits it at the dot and Maven fails.
> Or simply double-click **`run-demo.cmd`** in this folder.
>
> If you run plain `mvn spring-boot:run` (no profile) the app tries to connect to MySQL. Without MySQL running you get
> `Communications link failure` / `Connection refused`. Use the H2 command above, or start MySQL first (step 2B).

Or in VS Code open **Run and Debug (Ctrl+Shift+D)** > **"Lost&Found (H2 demo, no MySQL)"** > Play ▶️.

> With H2 the data (user accounts and reports) is **saved in the `data/` folder**, so it is still there after a restart.
> To start fresh, stop the app and delete the `data` folder. To look at the saved tables open http://localhost:8080/h2-console
> (JDBC URL `jdbc:h2:file:./data/lostfound_db`, user `sa`, empty password).

### 2B. With MySQL (real use)
1. Start MySQL.
2. In `src/main/resources/application.properties` enter your own `spring.datasource.username` / `password`.
3. The database `lostfound_db` and all tables are **created automatically**. You don't need to run any SQL.
4. Run:

```bash
mvn spring-boot:run
```

Or **Run and Debug** > **"Lost&Found (MySQL)"**.

### 3. Open it in the browser
👉 http://localhost:8080

Click **Register** to create an account, then you can submit Lost / Found reports.

### 4. (Optional) Frontend with VS Code Live Server
If you want auto-reload while editing the frontend:
1. Install the extension **Live Server** (Ritwick Dey).
2. The backend must be running (step 2A or 2B) on port 8080.
3. Right-click `src/main/resources/static/index.html` > **Open with Live Server** (or press **Go Live** at the bottom right of VS Code).
4. The browser opens `http://localhost:5500` and the frontend calls the API at `http://localhost:8080` automatically.

`.vscode/settings.json` sets the Live Server root to the `static` folder, and CORS is enabled in the backend (`WebConfig`).
After changing Java code you must restart Spring Boot. Live Server only reloads HTML/CSS/JS.

## Pages

| URL | Purpose |
|---|---|
| `/` | Home: stats, search, recent items |
| `/about.html` | About the project, tech stack and team |
| `/register.html` | Create an account |
| `/login.html` | Login |
| `/my-items.html` | Your own reports (after login) |
| `/report.html?type=LOST` | Report a lost item (photo + AI scan), login required |
| `/report.html?type=FOUND` | Report a found item, login required |
| `/items.html` | Browse + search + filter |
| `/item.html?id=1` | Item details, contact, **AI Matches** |
| 💬 (bottom right) | AI Chatbot |

## API (for testing)

| Method | URL | Purpose |
|---|---|---|
| POST | `/api/auth/register` | `{"name","email","password"}` -> token + user |
| POST | `/api/auth/login` | `{"email","password"}` -> token + user |
| GET | `/api/auth/me` | Logged-in user (header: `Authorization: Bearer <token>`) |
| POST | `/api/auth/logout` | Deletes the token |
| GET | `/api/items/mine` | Your own reports (login required) |
| POST | `/api/items` | New item (login required, multipart form), returns AI matches |
| GET | `/api/items?type=LOST&category=Wallet&q=black&status=OPEN` | Search / filter |
| GET | `/api/items/{id}` | One item |
| GET | `/api/items/{id}/matches` | AI matches (score 0-100) |
| PATCH | `/api/items/{id}/resolve` | Item returned (owner only) |
| GET | `/api/stats` | Counts |
| POST | `/api/chat` | `{"message":"..."}` -> `{"reply":"..."}` |

## How the AI works

- **Matching** (`MatchingService.java`): compares a lost item with found items (and the other way round).
  Score = name/description keywords (50) + category (20) + color (10) + location (15) + date closeness (5).
  The top 5 matches with a score of 25+ are shown.
- **Image recognition** (`report.html`): as soon as you choose a photo, MobileNet recognises the object in it (e.g. "wallet").
  The labels are added to the description as `AI tags: ...` so matching can use them too.
  The model is downloaded the first time, so you need an **internet connection**. Without one, the report can still be submitted.
- **Chatbot** (`ChatbotService.java`): keyword based. You can plug a free LLM API in here later.

## Project structure

```
lost-and-found/
├── pom.xml
├── uploads/                      <- uploaded photos are saved here
└── src/main
    ├── java/com/lostfound
    │   ├── LostFoundApplication.java
    │   ├── config/WebConfig.java          (serves /uploads, CORS)
    │   ├── controller/                    (REST API, auth, error handling)
    │   ├── model/                         (Item, User, AuthToken, form, match result)
    │   ├── repository/                    (database access)
    │   └── service/                       (Item, Auth, Matching AI, Chatbot, File storage)
    └── resources
        ├── application.properties         (MySQL)
        ├── application-h2.properties      (demo mode)
        └── static/                        (HTML, CSS, JS)
```

## Common problems

| Problem | Solution |
|---|---|
| **`Failed to fetch`** (when submitting a report or logging in) | The request never reached the backend. 1) Is Spring Boot running? The terminal should show `Started LostFoundApplication`. 2) Open `http://localhost:8080/api/stats` in the browser: you should see JSON. 3) If you changed Java code, **restart** Spring Boot. The most reliable way is to open `http://localhost:8080` directly instead of using Live Server |
| "Please log in first" even after registering | Your login session may have expired (7 days) or you logged out. Log in again. Accounts and reports are saved in the database |
| I can't find my saved data | MySQL mode: database `lostfound_db`, tables `users` and `items`. H2 mode: `data/` folder or http://localhost:8080/h2-console |
| `Access denied for user 'root'` | Put the correct MySQL password in `application.properties` |
| `Communications link failure` | MySQL is not running. Try H2 mode (2A) |
| `Port 8080 already in use` | Set `server.port=8081` in `application.properties` |
| `release version 17 not supported` | Install JDK 17+ and point VS Code to that JDK |
| AI scan is not working | Check your internet connection (TensorFlow.js is loaded from a CDN) |

## Ideas for later
- Admin role, "forgot password" and email verification
- Show contact details only to logged-in users (the API currently shows them to everyone)
- Email/SMS notification when a new match appears
- Move images to cloud storage (Cloudinary/S3)
