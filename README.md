# Student Full-Stack Development Platform

This project is a web app where students can open a browser-based coding workspace and start building full-stack applications immediately.

It now includes:

- Frontend: React + Vite
- Backend: Spring Boot
- Database: MySQL

## What Is Included

- A landing dashboard for your learning platform.
- Starter templates for full-stack development.
- Standard IDE launcher for self-hosted OpenVSCode Server / code-server.
- One-click launch for a shared classroom workspace URL.
- Mobile-friendly interface for classroom use.
- Login portal (register/login) with JWT authentication.
- Real-time shared coding room for multiple students on the same project.

## Tech Stack

- React + TypeScript + Vite
- Spring Boot 3 (Web + JPA + MySQL)
- MySQL 8
- STOMP over WebSocket (real-time collaboration)

## Run Locally

### 1) Frontend Setup

1. Install dependencies:

```bash
npm install
```

2. Start the frontend app:

```bash
npm run dev
```

3. Open the URL shown in the terminal (usually `http://localhost:5173`).

### 2) Backend Setup (Spring Boot + MySQL)

1. Go to backend folder:

```bash
cd backend
```

2. Set MySQL environment variables before running Spring Boot.

Windows PowerShell:

```powershell
$env:MYSQL_URL="jdbc:mysql://localhost:3306/student_platform?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:MYSQL_USER="root"
$env:MYSQL_PASSWORD="root"
$env:APP_FRONTEND_ORIGIN="http://localhost:5173"
```

3. Run backend:

```bash
mvn spring-boot:run
```

Backend default URL: `http://localhost:8080`

Health check: `http://localhost:8080/api/health`

Optional GitHub OAuth environment variables for direct login and redirect from the app:

```powershell
$env:APP_GITHUB_CLIENT_ID="<your_github_oauth_client_id>"
$env:APP_GITHUB_CLIENT_SECRET="<your_github_oauth_client_secret>"
$env:APP_GITHUB_REDIRECT_URI="http://localhost:8080/api/auth/github/callback"
$env:APP_GITHUB_FRONTEND_CALLBACK_URL="http://localhost:5173"
```

### 3) Standard IDE Setup (OpenVSCode Server / code-server)

Configure backend properties for your IDE host in `backend/src/main/resources/application.properties`:

```properties
app.ide.base-url=http://localhost:3001
app.ide.workspace-root=/home/workspaces
```

`app.ide.base-url` should point to your running OpenVSCode Server or code-server.

Note: `app.ide.workspace-root` and `app.workspace.host-root` are still required for the live VS Code workspace host. Google Drive integration below adds cloud folder sync for classroom rooms, but does not replace the local filesystem used by OpenVSCode.

Quick start on your machine (WSL-based):

```powershell
powershell -ExecutionPolicy Bypass -File scripts/start-openvscode-wsl.ps1
```

When a student clicks **Launch Standard VS Code Workspace**, the frontend requests:

- `GET /api/workspaces/url?roomId=<room>`

The backend returns a workspace URL for that user and room, then the app opens it in an iframe and in a new tab.

### 3.1) GitHub Login + Agent Models in VS Code

Use direct GitHub login from the platform first, then open the workspace in a full tab for Agent features:

1. In the platform login card, click **Continue with GitHub**.
2. Complete GitHub auth and get redirected back to the app automatically.
3. Click **Launch Standard VS Code Workspace**.
4. Click **Open in New Tab**.
5. In VS Code Command Palette, run: `GitHub: Sign In` if needed.
6. If prompted, run: `Copilot: Sign In`.
7. Open Chat/Agent panel and choose your model.

If OAuth is not configured, **Continue with GitHub** redirects back with an error message.

### 3.2) Google Drive Connection for Classroom Rooms

You can connect each student account to Google Drive, then auto-create a matching Drive folder when launching a collaboration room.

Set these backend environment variables before starting Spring Boot:

```powershell
$env:APP_GOOGLE_CLIENT_ID="<your_google_oauth_client_id>"
$env:APP_GOOGLE_CLIENT_SECRET="<your_google_oauth_client_secret>"
$env:APP_GOOGLE_REDIRECT_URI="http://localhost:8080/api/drive/connect/callback"
$env:APP_GOOGLE_FRONTEND_CALLBACK_URL="http://localhost:5173"
$env:APP_GOOGLE_CLASSROOM_ROOT_FOLDER="Student Platform Classrooms"
```

In Google Cloud Console, add the same redirect URI:

- `http://localhost:8080/api/drive/connect/callback`

How it works:

1. Login to the platform.
2. Click **Connect Google Drive** in Session Status.
3. Complete Google consent.
4. Launch a classroom workspace; backend creates a folder in the connected Drive account.
5. Click **Open Drive Folder** from the UI to access it.

Notes:

- `scripts/start-openvscode-wsl.ps1` attempts to install GitHub and Copilot extensions.
- Some Copilot capabilities require an active GitHub Copilot subscription and extension availability.

### 4) Login + Collaboration Test

1. Open `http://localhost:5173` in two browser windows.
2. Create two different student accounts (or login with existing ones).
3. In both windows, enter the same room id in **Real-Time Classroom Collaboration**.
4. Click **Join Room** in both windows.
5. Start typing in one window and you will see updates in the other window live.

## API Endpoints

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/auth/github/start`
- `GET /api/auth/github/callback`
- `GET /api/drive/connect-url` (JWT required)
- `GET /api/drive/connect/callback` (OAuth callback)
- `GET /api/drive/status` (JWT required)
- `POST /api/drive/classrooms/folder?roomId=<room>` (JWT required)
- `GET /api/health`
- `GET /api/projects` (JWT required)
- `POST /api/projects` (JWT required)
- `GET /api/workspaces/url?roomId=<room>` (JWT required)
- WebSocket endpoint: `/ws` with STOMP app destination `/app/collab.sync`

## Build for Production

```bash
npm run build
```

## How Students Use It

1. Open your platform page.
2. Login or register.
3. Enter a project room id.
4. Click **Launch Standard VS Code Workspace**.
5. Start coding in the shared workspace.
6. Save project metadata to MongoDB using the save section.
7. Multiple students in the same room id can collaborate in real time.

## Deploy (Render + Vercel)

### A) Backend on Render (Spring Boot)

1. Create a new **Web Service** on Render using the GitHub repo.
2. Set **Root Directory** to `backend`.
3. Build Command:

```bash
mvn -DskipTests package
```

4. Start Command:

```bash
java -jar target/backend-0.0.1-SNAPSHOT.jar
```

5. Add environment variables in Render (use your Render MySQL details):

- `MYSQL_URL` (example: `jdbc:mysql://<host>:<port>/<db>?useSSL=true&serverTimezone=UTC`)
- `MYSQL_USER`
- `MYSQL_PASSWORD`
- `APP_FRONTEND_ORIGIN` (your Vercel URL)
- `APP_IDE_BASE_URL` (your OpenVSCode server URL, if using workspace launch)
- `APP_JWT_SECRET` (set a strong random value)
- Optional OAuth vars if you use GitHub/Google:
	- `APP_GITHUB_CLIENT_ID`
	- `APP_GITHUB_CLIENT_SECRET`
	- `APP_GITHUB_REDIRECT_URI` (use `https://<render-backend-url>/api/auth/github/callback`)
	- `APP_GITHUB_FRONTEND_CALLBACK_URL` (your Vercel URL)
	- `APP_GOOGLE_CLIENT_ID`
	- `APP_GOOGLE_CLIENT_SECRET`
	- `APP_GOOGLE_REDIRECT_URI` (use `https://<render-backend-url>/api/drive/connect/callback`)
	- `APP_GOOGLE_FRONTEND_CALLBACK_URL` (your Vercel URL)

### B) Frontend on Vercel (Vite)

1. Import the repo into Vercel.
2. Framework preset: **Vite**.
3. Build Command: `npm run build`
4. Output Directory: `dist`
5. Add environment variables in Vercel:

- `VITE_API_BASE_URL` (your Render backend URL)

### C) Validate

- Open the Vercel URL and confirm login and data requests work.
- Check CORS errors; if any, confirm `APP_FRONTEND_ORIGIN` matches the Vercel URL.

## Next Enhancements You Can Add

- Authentication (teacher/student accounts).
- Save and load student projects from your own database.
- Assignment and rubric workflows.
- Real-time collaborative editing.
- One-click deploy to cloud targets.
