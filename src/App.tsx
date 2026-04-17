import { Client } from '@stomp/stompjs'
import { useEffect, useRef, useState } from 'react'
import './App.css'

type Project = Record<string, unknown>

type Starter = {
  id: string
  name: string
  summary: string
  stack: string
  openFile: string
  project: Project
}

type SavedProject = {
  id: string
  title: string
  ownerId?: string
  starterId?: string
  description?: string
  updatedAt?: string
}

type AuthResponse = {
  token: string
  userId: string
  name: string
  email: string
}

type AuthMode = 'login' | 'register'

type CollabMessage = {
  projectId: string
  sender: string
  content: string
  clientTimestamp: number
}

type WorkspaceFileListResponse = {
  roomId: string
  files: string[]
}

type UploadFolderResponse = {
  message: string
  uploadedFiles: number
  roomId: string
  uploadedFolders?: string[]
}

type DriveStatusResponse = {
  connected: boolean
  email?: string
}

type RoomAccessResponse = {
  roomId: string
  folderPath?: string
  message?: string
}

const starters: Starter[] = [
  {
    id: 'express-js',
    name: 'Express + Vanilla Client',
    summary:
      'Fast starter for REST APIs with a simple frontend that calls your backend.',
    stack: 'Node.js, Express, Browser Fetch API',
    openFile: 'server.js',
    project: {
      title: 'Student Full-Stack Starter',
      description:
        'A full-stack starter that serves static files and REST APIs from Express.',
      template: 'node',
      files: {
        'package.json': JSON.stringify(
          {
            name: 'student-fullstack-starter',
            private: true,
            version: '1.0.0',
            scripts: {
              start: 'node server.js',
            },
            dependencies: {
              express: '^4.21.2',
            },
          },
          null,
          2,
        ),
        'server.js': `const path = require('path')
const express = require('express')

const app = express()
app.use(express.json())

const users = [{ id: 1, name: 'Ada' }, { id: 2, name: 'Linus' }]

app.get('/api/health', (_req, res) => {
  res.json({ ok: true, message: 'API is running' })
})

app.get('/api/users', (_req, res) => {
  res.json(users)
})

app.post('/api/users', (req, res) => {
  const user = {
    id: Date.now(),
    name: req.body?.name || 'New Student',
  }
  users.push(user)
  res.status(201).json(user)
})

app.use(express.static(path.join(__dirname, 'public')))

app.get('*', (_req, res) => {
  res.sendFile(path.join(__dirname, 'public/index.html'))
})

const port = process.env.PORT || 3000
app.listen(port, () => {
  console.log('Server running on http://localhost:' + port)
})
`,
        'public/index.html': `<!doctype html>
<html lang="en">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>Student Full-Stack Starter</title>
    <link rel="stylesheet" href="styles.css" />
  </head>
  <body>
    <main>
      <h1>Build Your App</h1>
      <p>Frontend and backend are both editable in this workspace.</p>
      <button id="loadUsers">Load users from API</button>
      <ul id="users"></ul>
    </main>
    <script src="app.js"></script>
  </body>
</html>
`,
        'public/styles.css': `body {
  margin: 0;
  min-height: 100vh;
  display: grid;
  place-items: center;
  background: radial-gradient(circle at top, #fce7f3, #f8fafc 50%, #ecfeff);
  font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
}

main {
  width: min(560px, 92vw);
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 20px 45px rgba(15, 23, 42, 0.12);
}

button {
  margin-top: 12px;
  border: 0;
  border-radius: 10px;
  padding: 10px 16px;
  background: #0ea5e9;
  color: #f8fafc;
  font-weight: 700;
  cursor: pointer;
}

ul {
  margin-top: 14px;
  padding-left: 20px;
}
`,
        'public/app.js': `const usersList = document.querySelector('#users')
const loadButton = document.querySelector('#loadUsers')

loadButton.addEventListener('click', async () => {
  const response = await fetch('/api/users')
  const users = await response.json()

  usersList.innerHTML = users
    .map((user) => '<li>' + user.name + ' (ID: ' + user.id + ')</li>')
    .join('')
})
`,
      },
    },
  },
  {
    id: 'mern-style',
    name: 'MERN-Style Starter (Mock DB)',
    summary:
      'A project structure inspired by MERN with separate client and server folders.',
    stack: 'Node.js, Express, HTML/CSS/JS, Mock Data Layer',
    openFile: 'server/index.js',
    project: {
      title: 'MERN-Style Student Starter',
      description:
        'A full-stack structure with separated server and client folders for students.',
      template: 'node',
      files: {
        'package.json': JSON.stringify(
          {
            name: 'mern-style-starter',
            private: true,
            version: '1.0.0',
            scripts: {
              start: 'node server/index.js',
            },
            dependencies: {
              express: '^4.21.2',
            },
          },
          null,
          2,
        ),
        'server/index.js': `const express = require('express')
const path = require('path')
const app = express()

const tasks = [{ id: 1, text: 'Build login route' }]

app.use(express.json())

app.get('/api/tasks', (_req, res) => {
  res.json(tasks)
})

app.post('/api/tasks', (req, res) => {
  const task = { id: Date.now(), text: req.body?.text || 'New task' }
  tasks.push(task)
  res.status(201).json(task)
})

app.use(express.static(path.join(__dirname, '../client')))

app.get('*', (_req, res) => {
  res.sendFile(path.join(__dirname, '../client/index.html'))
})

app.listen(3000, () => {
  console.log('MERN-style starter running at http://localhost:3000')
})
`,
        'client/index.html': `<!doctype html>
<html lang="en">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>MERN-Style Starter</title>
    <link rel="stylesheet" href="styles.css" />
  </head>
  <body>
    <main>
      <h1>MERN-Style Starter</h1>
      <p>Use this as a base for React + API + database projects.</p>
      <button id="loadTasks">Load Tasks</button>
      <ul id="tasks"></ul>
    </main>
    <script src="app.js"></script>
  </body>
</html>
`,
        'client/styles.css': `body {
  margin: 0;
  min-height: 100vh;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, #fef3c7, #ecfccb, #cffafe);
  font-family: Verdana, Geneva, Tahoma, sans-serif;
}

main {
  width: min(600px, 92vw);
  border-radius: 20px;
  background: #ffffff;
  border: 1px solid #d4d4d8;
  padding: 24px;
  box-shadow: 0 16px 28px rgba(15, 23, 42, 0.16);
}

button {
  border: none;
  border-radius: 10px;
  padding: 10px 16px;
  font-weight: 700;
  color: #082f49;
  background: #7dd3fc;
  cursor: pointer;
}
`,
        'client/app.js': `const taskList = document.querySelector('#tasks')

document.querySelector('#loadTasks').addEventListener('click', async () => {
  const response = await fetch('/api/tasks')
  const tasks = await response.json()

  taskList.innerHTML = tasks
    .map((task) => '<li>' + task.text + '</li>')
    .join('')
})
`,
      },
    },
  },
  {
    id: 'spring-mysql',
    name: 'Java Starter (Spring Boot + MySQL)',
    summary:
      'Java full-stack starter with MySQL configuration.',
    stack: 'Java 21, Spring Boot, Maven, MySQL',
    openFile: 'src/main/java/com/student/demo/DemoApplication.java',
    project: {
      title: 'Spring Boot MySQL Classroom Starter',
      description:
        'A Spring Boot starter with MySQL datasource properties and starter REST endpoint.',
      template: 'java',
      files: {
        'pom.xml': `<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <groupId>com.student</groupId>
  <artifactId>demo-mysql</artifactId>
  <version>0.0.1-SNAPSHOT</version>
  <name>demo-mysql</name>

  <properties>
    <java.version>21</java.version>
    <spring-boot.version>3.4.5</spring-boot.version>
  </properties>

  <dependencyManagement>
    <dependencies>
      <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-dependencies</artifactId>
        <version>${'{'}spring-boot.version{'}'}</version>
        <type>pom</type>
        <scope>import</scope>
      </dependency>
    </dependencies>
  </dependencyManagement>

  <dependencies>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>
    <dependency>
      <groupId>com.mysql</groupId>
      <artifactId>mysql-connector-j</artifactId>
      <scope>runtime</scope>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-test</artifactId>
      <scope>test</scope>
    </dependency>
  </dependencies>

  <build>
    <plugins>
      <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
      </plugin>
    </plugins>
  </build>
</project>
`,
        'src/main/java/com/student/demo/DemoApplication.java': `package com.student.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
public class DemoApplication {
  public static void main(String[] args) {
    SpringApplication.run(DemoApplication.class, args);
  }
}

@RestController
class HealthController {
  @GetMapping("/api/health")
  public String health() {
    return "MySQL starter running";
  }
}
`,
        'src/main/resources/application.properties': `spring.application.name=demo-mysql
server.port=8081

spring.datasource.url=jdbc:mysql://localhost:3306/student_demo
spring.datasource.username=root
spring.datasource.password=your_password
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
`,
      },
    },
  },
  {
    id: 'spring-postgresql',
    name: 'Java Starter (Spring Boot + PostgreSQL)',
    summary:
      'Java full-stack starter with PostgreSQL configuration.',
    stack: 'Java 21, Spring Boot, Maven, PostgreSQL',
    openFile: 'src/main/java/com/student/demo/DemoApplication.java',
    project: {
      title: 'Spring Boot PostgreSQL Classroom Starter',
      description:
        'A Spring Boot starter with PostgreSQL datasource properties and starter REST endpoint.',
      template: 'java',
      files: {
        'pom.xml': `<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <groupId>com.student</groupId>
  <artifactId>demo-postgresql</artifactId>
  <version>0.0.1-SNAPSHOT</version>
  <name>demo-postgresql</name>

  <properties>
    <java.version>21</java.version>
    <spring-boot.version>3.4.5</spring-boot.version>
  </properties>

  <dependencyManagement>
    <dependencies>
      <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-dependencies</artifactId>
        <version>${'{'}spring-boot.version{'}'}</version>
        <type>pom</type>
        <scope>import</scope>
      </dependency>
    </dependencies>
  </dependencyManagement>

  <dependencies>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>
    <dependency>
      <groupId>org.postgresql</groupId>
      <artifactId>postgresql</artifactId>
      <scope>runtime</scope>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-test</artifactId>
      <scope>test</scope>
    </dependency>
  </dependencies>

  <build>
    <plugins>
      <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
      </plugin>
    </plugins>
  </build>
</project>
`,
        'src/main/java/com/student/demo/DemoApplication.java': `package com.student.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
public class DemoApplication {
  public static void main(String[] args) {
    SpringApplication.run(DemoApplication.class, args);
  }
}

@RestController
class HealthController {
  @GetMapping("/api/health")
  public String health() {
    return "PostgreSQL starter running";
  }
}
`,
        'src/main/resources/application.properties': `spring.application.name=demo-postgresql
server.port=8081

spring.datasource.url=jdbc:postgresql://localhost:5432/student_demo
spring.datasource.username=postgres
spring.datasource.password=your_password
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
`,
      },
    },
  },
]

function App() {
  const [activeStarterId, setActiveStarterId] = useState(starters[0].id)
  const [workspaceReady, setWorkspaceReady] = useState(false)
  const [isLaunching, setIsLaunching] = useState(false)
  const [authMode, setAuthMode] = useState<AuthMode>('login')
  const [authName, setAuthName] = useState('')
  const [authEmail, setAuthEmail] = useState('')
  const [authPassword, setAuthPassword] = useState('')
  const [authLoading, setAuthLoading] = useState(false)
  const [authMessage, setAuthMessage] = useState('')
  const [authToken, setAuthToken] = useState(localStorage.getItem('sp_token') || '')
  const [userName, setUserName] = useState(localStorage.getItem('sp_name') || '')
  const [projectTitle, setProjectTitle] = useState('My First Full-Stack App')
  const [projectDescription, setProjectDescription] = useState('')
  const [savedProjects, setSavedProjects] = useState<SavedProject[]>([])
  const [isSaving, setIsSaving] = useState(false)
  const [projectMessage, setProjectMessage] = useState('')
  const [collabProjectId, setCollabProjectId] = useState('shared-classroom-project')
  const [roomPassword, setRoomPassword] = useState('')
  const [roomFolderPath, setRoomFolderPath] = useState('')
  const [roomMessage, setRoomMessage] = useState('')
  const [roomLoading, setRoomLoading] = useState(false)
  const [sharedCode, setSharedCode] = useState(
    '// Start collaborating in real time\nfunction hello() {\n  return "Hello classroom"\n}\n',
  )
  const [collabStatus, setCollabStatus] = useState('Disconnected')
  const [collabConnected, setCollabConnected] = useState(false)
  const [workspaceUrl, setWorkspaceUrl] = useState('')
  const [workspaceFiles, setWorkspaceFiles] = useState<string[]>([])
  const [uploadedFolders, setUploadedFolders] = useState<string[]>([])
  const [filePathInput, setFilePathInput] = useState('src/index.js')
  const [fileContentInput, setFileContentInput] = useState('')
  const [fileMessage, setFileMessage] = useState('')
  const [fileActionLoading, setFileActionLoading] = useState(false)
  const [driveConnected, setDriveConnected] = useState(false)
  const [driveEmail, setDriveEmail] = useState('')
  const [driveMessage, setDriveMessage] = useState('')
  const [driveFolderLink, setDriveFolderLink] = useState('')
  const [driveLoading, setDriveLoading] = useState(false)
  const stompClientRef = useRef<Client | null>(null)
  const folderUploadInputRef = useRef<HTMLInputElement | null>(null)
  const apiBaseUrl =
    import.meta.env.VITE_API_BASE_URL?.trim() || 'http://localhost:8080'

  const activeStarter =
    starters.find((starter) => starter.id === activeStarterId) ?? starters[0]

  const normalizeRoomSegment = (value: string) =>
    value
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-+|-+$/g, '')

  const buildPersonalRoomId = (base: string) => {
    const normalizedBase = normalizeRoomSegment(base) || 'project'
    const identitySource = authEmail.split('@')[0] || userName || 'student'
    const normalizedIdentity = normalizeRoomSegment(identitySource) || 'student'
    return `${normalizedBase}-${normalizedIdentity}-room`
  }

  const createAuthHeaders = (): Record<string, string> => {
    if (!authToken) {
      return {}
    }

    return {
      Authorization: `Bearer ${authToken}`,
    }
  }

  const extractUploadedFolderNames = (files: string[]) => {
    const folderNames = new Set<string>()

    files.forEach((filePath) => {
      const normalized = filePath.trim().replace(/\\/g, '/')
      const firstSlash = normalized.indexOf('/')
      if (firstSlash > 0) {
        folderNames.add(normalized.slice(0, firstSlash))
      }
    })

    return Array.from(folderNames).sort((a, b) => a.localeCompare(b))
  }

  const loadSavedProjects = async () => {
    if (!authToken) {
      setSavedProjects([])
      return
    }

    try {
      const response = await fetch(`${apiBaseUrl}/api/projects`, {
        headers: createAuthHeaders(),
      })
      if (!response.ok) {
        throw new Error('Unable to load projects')
      }
      const projects = (await response.json()) as SavedProject[]
      setSavedProjects(projects)
    } catch {
      setProjectMessage(
        'Could not load projects. Ensure backend is running and login is successful.',
      )
    }
  }

  const loadDriveStatus = async () => {
    if (!authToken) {
      setDriveConnected(false)
      setDriveEmail('')
      return
    }

    try {
      const response = await fetch(`${apiBaseUrl}/api/drive/status`, {
        headers: createAuthHeaders(),
      })

      if (!response.ok) {
        throw new Error('Unable to load Google Drive status')
      }

      const data = (await response.json()) as DriveStatusResponse
      setDriveConnected(Boolean(data.connected))
      setDriveEmail(data.email || '')
    } catch {
      setDriveConnected(false)
    }
  }

  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const driveStatus = params.get('drive')
    const driveError = params.get('drive_error')
    const connectedEmail = params.get('drive_email')

    if (!driveStatus && !driveError) {
      return
    }

    if (driveStatus === 'connected') {
      setDriveConnected(true)
      if (connectedEmail) {
        setDriveEmail(connectedEmail)
      }
      setDriveMessage('Google Drive connected successfully.')
    } else {
      setDriveMessage(`Google Drive connection failed: ${driveError || 'Unknown error'}`)
    }

    params.delete('drive')
    params.delete('drive_error')
    params.delete('drive_email')
    const remainingParams = params.toString()
    const cleanUrl = `${window.location.pathname}${remainingParams ? `?${remainingParams}` : ''}${window.location.hash}`
    window.history.replaceState({}, document.title, cleanUrl)
  }, [])

  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const oauthToken = params.get('token')
    const oauthError = params.get('error')

    if (oauthError) {
      setAuthMessage(`GitHub login failed: ${oauthError}`)
      params.delete('error')
      const remainingParams = params.toString()
      const cleanUrl = `${window.location.pathname}${remainingParams ? `?${remainingParams}` : ''}${window.location.hash}`
      window.history.replaceState({}, document.title, cleanUrl)
      return
    }

    if (!oauthToken) {
      return
    }

    const oauthName = params.get('name') || 'Student'
    const oauthEmail = params.get('email') || ''

    localStorage.setItem('sp_token', oauthToken)
    localStorage.setItem('sp_name', oauthName)
    setAuthToken(oauthToken)
    setUserName(oauthName)
    setAuthEmail(oauthEmail)
    setAuthPassword('')
    setAuthMessage(`GitHub login successful. Welcome, ${oauthName}.`)

    params.delete('token')
    params.delete('name')
    params.delete('email')
    const remainingParams = params.toString()
    const cleanUrl = `${window.location.pathname}${remainingParams ? `?${remainingParams}` : ''}${window.location.hash}`
    window.history.replaceState({}, document.title, cleanUrl)
  }, [])

  useEffect(() => {
    loadSavedProjects()
    loadDriveStatus()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [authToken])

  useEffect(() => {
    if (!collabProjectId.trim() || collabProjectId === 'shared-classroom-project') {
      setCollabProjectId(buildPersonalRoomId(activeStarter.id))
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [authEmail, userName, activeStarter.id])

  useEffect(() => {
    return () => {
      stompClientRef.current?.deactivate()
    }
  }, [])

  useEffect(() => {
    if (!folderUploadInputRef.current) {
      return
    }

    folderUploadInputRef.current.setAttribute('webkitdirectory', '')
    folderUploadInputRef.current.setAttribute('directory', '')
  }, [])

  const launchWorkspaceByPath = async (
    endpointPath: string,
    successMessage: string,
    roomIdOverride?: string,
    openInTopLevelTab = false,
  ) => {
    if (!authToken) {
      setProjectMessage('Login first to launch the shared workspace.')
      return
    }

    setIsLaunching(true)

    try {
      const preferredRoomId =
        roomIdOverride?.trim() || collabProjectId.trim() || buildPersonalRoomId(activeStarter.id)
      const defaultRoomId = buildPersonalRoomId(activeStarter.id)

      const requestWorkspaceUrl = async (roomId: string) => {
        const response = await fetch(
          `${apiBaseUrl}${endpointPath}?roomId=${encodeURIComponent(roomId)}`,
          {
            headers: createAuthHeaders(),
          },
        )

        return { roomId, response }
      }

      let { roomId, response } = await requestWorkspaceUrl(preferredRoomId)

      if (response.status === 403 && preferredRoomId !== defaultRoomId) {
        ;({ roomId, response } = await requestWorkspaceUrl(defaultRoomId))
      }

      if (!response.ok) {
        if (response.status === 401) {
          setAuthToken('')
          setProjectMessage(
            'Your session is not valid for workspace access. Please login again and retry.',
          )
          return
        }

        if (response.status === 403) {
          setProjectMessage(
            'Workspace room access denied. Use your own room ID or create/join a room first.',
          )
          return
        }

        throw new Error('Unable to create workspace URL')
      }

      const data = (await response.json()) as { url: string }
      setWorkspaceUrl(data.url)
      setCollabProjectId(roomId)
      setProjectMessage(successMessage)
      setWorkspaceReady(!openInTopLevelTab)

      if (openInTopLevelTab && data.url) {
        window.open(data.url, '_blank', 'noopener,noreferrer')
      }

      await refreshWorkspaceFiles(roomId)
    } catch {
      setProjectMessage(
        'Workspace launch failed. Ensure backend is running and IDE server base-url is configured.',
      )
    } finally {
      setIsLaunching(false)
    }
  }

  const launchWorkspace = async (roomIdOverride?: string) => {
    await launchWorkspaceByPath(
      '/api/workspaces/url',
      'Standard shared VS Code workspace launched.',
      roomIdOverride,
      false,
    )
  }

  const createSecureRoom = async () => {
    if (!authToken) {
      setRoomMessage('Login first to create a room.')
      return
    }

    const roomId = collabProjectId.trim()
    const password = roomPassword.trim()
    const folderPath = roomFolderPath.trim()

    if (!roomId || !password) {
      setRoomMessage('Room ID and password are required to create a room.')
      return
    }

    setRoomLoading(true)
    setRoomMessage('')

    try {
      const response = await fetch(`${apiBaseUrl}/api/classrooms`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...createAuthHeaders(),
        },
        body: JSON.stringify({
          roomId,
          password,
          folderPath,
        }),
      })

      if (!response.ok) {
        const errorText = await response.text()
        throw new Error(errorText || 'Unable to create room')
      }

      const data = (await response.json()) as RoomAccessResponse
      setCollabProjectId(data.roomId)
      setRoomFolderPath(data.folderPath || folderPath)
      setRoomMessage(`Room created: ${data.roomId}`)
      await launchWorkspace(data.roomId)
      startCollaborationSocket(data.roomId)
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Unable to create room'
      setRoomMessage(message)
    } finally {
      setRoomLoading(false)
    }
  }

  const joinSecureRoom = async () => {
    if (!authToken) {
      setRoomMessage('Login first to join a room.')
      return
    }

    const roomId = collabProjectId.trim()
    const password = roomPassword.trim()

    if (!roomId || !password) {
      setRoomMessage('Room ID and password are required to join.')
      return
    }

    setRoomLoading(true)
    setRoomMessage('')

    try {
      const response = await fetch(`${apiBaseUrl}/api/classrooms/join`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...createAuthHeaders(),
        },
        body: JSON.stringify({
          roomId,
          password,
        }),
      })

      if (!response.ok) {
        const errorText = await response.text()
        throw new Error(errorText || 'Unable to join room')
      }

      const data = (await response.json()) as RoomAccessResponse
      setCollabProjectId(data.roomId)
      setRoomFolderPath(data.folderPath || '')
      setRoomMessage(`Joined room: ${data.roomId}`)
      await launchWorkspace(data.roomId)
      startCollaborationSocket(data.roomId)
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Unable to join room'
      setRoomMessage(message)
      setCollabStatus('Unable to join room. Check room ID and password.')
    } finally {
      setRoomLoading(false)
    }
  }

  const connectGoogleDrive = async () => {
    if (!authToken) {
      setDriveMessage('Login first to connect Google Drive.')
      return
    }

    setDriveLoading(true)
    setDriveMessage('')

    try {
      const response = await fetch(`${apiBaseUrl}/api/drive/connect-url`, {
        headers: createAuthHeaders(),
      })

      if (!response.ok) {
        let message = 'Unable to start Google Drive login'
        try {
          const json = (await response.json()) as { error?: string; message?: string }
          message = json.error || json.message || message
        } catch {
          const text = await response.text()
          if (text.trim()) {
            message = text
          }
        }
        throw new Error(message)
      }

      const data = (await response.json()) as { url: string }
      if (!data.url) {
        throw new Error('Google Drive OAuth URL not found')
      }

      window.location.href = data.url
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Unable to start Google Drive login'
      setDriveMessage(message)
    } finally {
      setDriveLoading(false)
    }
  }

  const openSavedProjectInWorkspace = async (project: SavedProject) => {
    if (!authToken) {
      setProjectMessage('Login first to open saved projects in VS Code.')
      return
    }

    const starterFromProject = starters.find(
      (starter) => starter.id === project.starterId,
    )
    if (starterFromProject) {
      setActiveStarterId(starterFromProject.id)
    }

    const normalizedTitle = (project.title || 'project')
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-+|-+$/g, '')

    const roomId = buildPersonalRoomId(normalizedTitle || 'project')

    setProjectTitle(project.title || 'My First Full-Stack App')
    setCollabProjectId(roomId)
    await launchWorkspace(roomId)
  }

  const openInNewTab = () => {
    if (!workspaceUrl) {
      return
    }
    window.open(workspaceUrl, '_blank', 'noopener,noreferrer')
  }

  const refreshWorkspaceFiles = async (roomIdOverride?: string) => {
    const roomId = (roomIdOverride || collabProjectId).trim()

    if (!authToken || !roomId) {
      setWorkspaceFiles([])
      return
    }

    try {
      const response = await fetch(
        `${apiBaseUrl}/api/workspaces/files?roomId=${encodeURIComponent(roomId)}`,
        {
          headers: createAuthHeaders(),
        },
      )

      if (!response.ok) {
        throw new Error('Unable to load workspace files')
      }

      const data = (await response.json()) as WorkspaceFileListResponse
      setWorkspaceFiles(data.files)
      setUploadedFolders(extractUploadedFolderNames(data.files))
    } catch {
      setFileMessage('Unable to load workspace file list right now.')
    }
  }

  const createFolder = async () => {
    const roomId = collabProjectId.trim()
    const path = filePathInput.trim()

    if (!authToken) {
      setFileMessage('Login first to manage files.')
      return
    }

    if (!roomId || !path) {
      setFileMessage('Room id and folder path are required.')
      return
    }

    setFileActionLoading(true)

    try {
      const response = await fetch(`${apiBaseUrl}/api/workspaces/folders`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...createAuthHeaders(),
        },
        body: JSON.stringify({
          roomId,
          path,
        }),
      })

      if (!response.ok) {
        throw new Error('Unable to create folder')
      }

      setFileMessage(`Folder created: ${path}`)
      await refreshWorkspaceFiles(roomId)
    } catch {
      setFileMessage('Folder creation failed. Check path and try again.')
    } finally {
      setFileActionLoading(false)
    }
  }

  const createFile = async () => {
    const roomId = collabProjectId.trim()
    const path = filePathInput.trim()

    if (!authToken) {
      setFileMessage('Login first to manage files.')
      return
    }

    if (!roomId || !path) {
      setFileMessage('Room id and file path are required.')
      return
    }

    setFileActionLoading(true)

    try {
      const response = await fetch(`${apiBaseUrl}/api/workspaces/files`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...createAuthHeaders(),
        },
        body: JSON.stringify({
          roomId,
          path,
          content: fileContentInput,
        }),
      })

      if (!response.ok) {
        throw new Error('Unable to create file')
      }

      setFileMessage(`File created: ${path}`)
      await refreshWorkspaceFiles(roomId)
      await openFileInWorkspace(path)
    } catch {
      setFileMessage('File creation failed. Check path and try again.')
    } finally {
      setFileActionLoading(false)
    }
  }

  const uploadFolder = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const selectedFiles = Array.from(event.target.files || [])
    const roomId = collabProjectId.trim()

    if (!authToken) {
      setFileMessage('Login first to upload folders.')
      event.target.value = ''
      return
    }

    if (!roomId) {
      setFileMessage('Room id is required to upload a folder.')
      event.target.value = ''
      return
    }

    if (selectedFiles.length === 0) {
      event.target.value = ''
      return
    }

    setFileActionLoading(true)

    try {
      const formData = new FormData()
      formData.append('roomId', roomId)

      selectedFiles.forEach((file) => {
        const relativePath =
          (file as File & { webkitRelativePath?: string }).webkitRelativePath ||
          file.name
        formData.append('files', file, relativePath)
      })

      const response = await fetch(`${apiBaseUrl}/api/workspaces/upload-folder`, {
        method: 'POST',
        headers: createAuthHeaders(),
        body: formData,
      })

      if (!response.ok) {
        throw new Error('Unable to upload folder')
      }

      const data = (await response.json()) as UploadFolderResponse
      const foldersFromUpload = (data.uploadedFolders || []).filter((folder) => folder.trim())

      if (foldersFromUpload.length > 0) {
        setUploadedFolders((existing) =>
          Array.from(new Set([...existing, ...foldersFromUpload])).sort((a, b) =>
            a.localeCompare(b),
          ),
        )
      }

      setFileMessage(`Uploaded ${selectedFiles.length} files from selected folder.`)
      await refreshWorkspaceFiles(roomId)
      await launchWorkspace(roomId)
    } catch {
      setFileMessage('Folder upload failed. Try again with a smaller folder.')
    } finally {
      setFileActionLoading(false)
      event.target.value = ''
    }
  }

  const openFileInWorkspace = async (relativePath: string) => {
    const roomId = collabProjectId.trim()

    if (!authToken || !roomId || !relativePath) {
      return
    }

    try {
      const response = await fetch(
        `${apiBaseUrl}/api/workspaces/open-url?roomId=${encodeURIComponent(roomId)}&path=${encodeURIComponent(relativePath)}`,
        {
          headers: createAuthHeaders(),
        },
      )

      if (!response.ok) {
        throw new Error('Unable to open file')
      }

      const data = (await response.json()) as { url: string }
      setWorkspaceUrl(data.url)
      setWorkspaceReady(true)
    } catch {
      setFileMessage('Unable to open this file in workspace.')
    }
  }

  const openUploadedFolderInWorkspace = async (relativeFolderPath: string) => {
    const roomId = collabProjectId.trim()

    if (!authToken || !roomId || !relativeFolderPath) {
      return
    }

    try {
      const response = await fetch(
        `${apiBaseUrl}/api/workspaces/folder-url?roomId=${encodeURIComponent(roomId)}&path=${encodeURIComponent(relativeFolderPath)}`,
        {
          headers: createAuthHeaders(),
        },
      )

      if (!response.ok) {
        throw new Error('Unable to open folder')
      }

      const data = (await response.json()) as { url: string }
      setWorkspaceUrl(data.url)
      setWorkspaceReady(true)
    } catch {
      setFileMessage('Unable to open this uploaded folder in workspace.')
    }
  }

  const saveProject = async () => {
    if (!authToken) {
      setProjectMessage('Please login first to save projects.')
      return
    }

    const title = projectTitle.trim()

    if (!title) {
      setProjectMessage('Please provide a project title before saving.')
      return
    }

    setIsSaving(true)
    setProjectMessage('')

    try {
      const headers: Record<string, string> = {
        'Content-Type': 'application/json',
        ...createAuthHeaders(),
      }

      const response = await fetch(`${apiBaseUrl}/api/projects`, {
        method: 'POST',
        headers,
        body: JSON.stringify({
          title,
          starterId: activeStarterId,
          description: projectDescription,
          codeSnapshot: `Starter selected: ${activeStarter.name}`,
        }),
      })

      if (!response.ok) {
        throw new Error('Unable to save project')
      }

      setProjectMessage('Project saved to MySQL successfully.')
      setProjectDescription('')
      await loadSavedProjects()
    } catch {
      setProjectMessage(
        'Save failed. Make sure you are logged in and backend is running.',
      )
    } finally {
      setIsSaving(false)
    }
  }

  const handleAuth = async () => {
    const email = authEmail.trim().toLowerCase()
    const password = authPassword.trim()

    if (!email || !password) {
      setAuthMessage('Email and password are required.')
      return
    }

    setAuthLoading(true)
    setAuthMessage('')

    try {
      const endpoint = authMode === 'login' ? '/api/auth/login' : '/api/auth/register'
      const response = await fetch(`${apiBaseUrl}${endpoint}`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({
          email,
          password,
          name: authName,
        }),
      })

      if (!response.ok) {
        const message = await response.text()
        throw new Error(message || 'Authentication failed')
      }

      const data = (await response.json()) as AuthResponse
      localStorage.setItem('sp_token', data.token)
      localStorage.setItem('sp_name', data.name)
      setAuthToken(data.token)
      setUserName(data.name)
      setAuthPassword('')
      setAuthMessage(
        authMode === 'login'
          ? `Welcome back, ${data.name}.`
          : `Account created. Welcome, ${data.name}.`,
      )
    } catch (error) {
      const message = error instanceof Error ? error.message : 'Authentication failed'
      setAuthMessage(message)
    } finally {
      setAuthLoading(false)
    }
  }

  const loginWithGithub = () => {
    window.location.href = `${apiBaseUrl}/api/auth/github/start`
  }

  const logout = () => {
    localStorage.removeItem('sp_token')
    localStorage.removeItem('sp_name')
    setAuthToken('')
    setUserName('')
    setSavedProjects([])
    setProjectMessage('Logged out successfully.')
    setDriveConnected(false)
    setDriveEmail('')
    setDriveMessage('')
    setDriveFolderLink('')
    stompClientRef.current?.deactivate()
    setCollabConnected(false)
    setCollabStatus('Disconnected')
  }

  const startCollaborationSocket = (roomId: string) => {
    if (!authToken) {
      setCollabStatus('Login first to join collaboration room.')
      return
    }

    if (!roomId.trim()) {
      setCollabStatus('Project room ID is required.')
      return
    }

    stompClientRef.current?.deactivate()

    const wsUrl = apiBaseUrl
      .replace('https://', 'wss://')
      .replace('http://', 'ws://')

    const client = new Client({
      brokerURL: `${wsUrl}/ws`,
      reconnectDelay: 3000,
      onConnect: () => {
        setCollabConnected(true)
        setCollabStatus(`Connected to room: ${roomId}`)
        client.subscribe(`/topic/projects/${roomId}`, (frame) => {
          const message = JSON.parse(frame.body) as CollabMessage
          if (message.sender === userName) {
            return
          }
          setSharedCode(message.content)
        })
      },
      onStompError: () => {
        setCollabStatus('Collaboration connection failed.')
      },
      onWebSocketClose: () => {
        setCollabConnected(false)
      },
    })

    client.activate()
    stompClientRef.current = client
  }

  const connectCollaboration = async () => {
    await joinSecureRoom()
  }

  const handleCodeChange = (newCode: string) => {
    setSharedCode(newCode)

    const client = stompClientRef.current
    if (!client || !client.connected || !collabConnected) {
      return
    }

    const message: CollabMessage = {
      projectId: collabProjectId,
      sender: userName || 'student',
      content: newCode,
      clientTimestamp: Date.now(),
    }

    client.publish({
      destination: '/app/collab.sync',
      body: JSON.stringify(message),
    })
  }

  return (
    <main className="platform-shell">
      <header className="hero-panel">
        <p className="eyebrow">Student Development Platform</p>
        <h1>Give students a full-stack IDE inside your web app</h1>
        <p className="hero-copy">
          Learners can build APIs, frontend pages, and deploy-ready projects from
          one browser workspace without installing anything.
        </p>
        <div className="hero-actions">
          <button
            type="button"
            className="launch"
            onClick={() => {
              void launchWorkspace()
            }}
            disabled={isLaunching}
          >
            {isLaunching
              ? 'Launching Workspace...'
              : 'Launch Standard VS Code Workspace'}
          </button>
          <button type="button" className="ghost" onClick={openInNewTab}>
            Open in New Tab
          </button>
          {authToken && (
            <button type="button" className="ghost" onClick={logout}>
              Logout ({userName})
            </button>
          )}
        </div>
      </header>

      <section className="auth-panel">
        <div className="backend-card auth-card">
          <h3>{authMode === 'login' ? 'Student Login Portal' : 'Create Student Account'}</h3>
          <p>
            Students must login before saving projects or joining real-time collaboration.
          </p>

          {authMode === 'register' && (
            <>
              <label htmlFor="auth-name">Name</label>
              <input
                id="auth-name"
                value={authName}
                onChange={(event) => setAuthName(event.target.value)}
                placeholder="Student name"
              />
            </>
          )}

          <label htmlFor="auth-email">Email</label>
          <input
            id="auth-email"
            value={authEmail}
            onChange={(event) => setAuthEmail(event.target.value)}
            placeholder="student@example.com"
          />

          <label htmlFor="auth-password">Password</label>
          <input
            id="auth-password"
            type="password"
            value={authPassword}
            onChange={(event) => setAuthPassword(event.target.value)}
            placeholder="Enter password"
          />

          <div className="backend-actions">
            <button type="button" className="save" onClick={handleAuth} disabled={authLoading}>
              {authLoading ? 'Please wait...' : authMode === 'login' ? 'Login' : 'Register'}
            </button>
            <button
              type="button"
              className="refresh"
              onClick={() => setAuthMode(authMode === 'login' ? 'register' : 'login')}
            >
              {authMode === 'login' ? 'Create account' : 'Back to login'}
            </button>
            <button
              type="button"
              className="refresh"
              onClick={loginWithGithub}
              disabled={authLoading}
            >
              Continue with GitHub
            </button>
          </div>

          {authMessage && <p className="message">{authMessage}</p>}
        </div>

        <div className="backend-card auth-state">
          <h3>Session Status</h3>
          <p>{authToken ? 'Authenticated' : 'Not logged in'}</p>
          <p>
            {authToken
              ? 'You can now save projects and join shared project rooms.'
              : 'Login to unlock project storage and collaboration.'}
          </p>

          <h3>Google Drive</h3>
          <p>{driveConnected ? `Connected (${driveEmail || 'Google account'})` : 'Not connected'}</p>
          <div className="backend-actions wrap-actions">
            <button
              type="button"
              className="refresh"
              onClick={connectGoogleDrive}
              disabled={driveLoading || !authToken}
            >
              {driveLoading ? 'Connecting...' : 'Connect Google Drive'}
            </button>
            {driveFolderLink && (
              <a className="drive-link" href={driveFolderLink} target="_blank" rel="noreferrer">
                Open Drive Folder
              </a>
            )}
          </div>
          {driveMessage && <p className="message">{driveMessage}</p>}
        </div>
      </section>

      <section className="starter-grid" aria-label="Starter templates">
        {starters.map((starter) => (
          <article
            key={starter.id}
            className={
              starter.id === activeStarterId ? 'starter active' : 'starter'
            }
          >
            <h2>{starter.name}</h2>
            <p>{starter.summary}</p>
            <p className="stack">{starter.stack}</p>
            <button
              type="button"
              className="select"
              onClick={() => setActiveStarterId(starter.id)}
            >
              {starter.id === activeStarterId ? 'Selected' : 'Use This Starter'}
            </button>
          </article>
        ))}
      </section>

      <section className="workspace-panel">
        <div className="workspace-head">
          <h3>Live Classroom Workspace</h3>
          <p>
            Selected starter: <strong>{activeStarter.name}</strong>
          </p>
          <p className="workspace-tip">
            For GitHub login and Agent model usage, use <strong>Open in New Tab</strong> after launching workspace.
          </p>
        </div>
        <div className="workspace-canvas">
          {!workspaceReady && (
            <div className="workspace-placeholder">
              <p>
                Click <strong>Launch Standard VS Code Workspace</strong> to start a full-stack
                environment for your students.
              </p>
            </div>
          )}
          {workspaceReady && workspaceUrl && (
            <iframe
              className="workspace-frame"
              title="Shared VS Code Workspace"
              src={workspaceUrl}
            />
          )}
        </div>
      </section>

      <section className="backend-panel">
        <div className="backend-card">
          <h3>GitHub Login and Agent Models</h3>
          <p>
            To use Copilot Agent and model features in the classroom workspace,
            open VS Code in a full tab, then sign in with GitHub inside that tab.
          </p>
          <ol className="simple-list">
            <li>Click Launch Standard VS Code Workspace.</li>
            <li>Click Open in New Tab.</li>
            <li>In VS Code, run "GitHub: Sign In" from Command Palette.</li>
            <li>Run "Copilot: Sign In" if prompted.</li>
            <li>Use Chat/Agent panel and select your model.</li>
          </ol>
          <p>
            If Copilot extensions are missing, start OpenVSCode with:
            <strong> scripts/start-openvscode-wsl.ps1</strong>
          </p>
        </div>
      </section>

      <section className="backend-panel">
        <div className="backend-card">
          <h3>Workspace File Manager</h3>
          <p>
            Create folders and files for this room, then open selected files in
            the VS Code workspace.
          </p>

          <label htmlFor="workspace-path">File or folder path</label>
          <input
            id="workspace-path"
            value={filePathInput}
            onChange={(event) => setFilePathInput(event.target.value)}
            placeholder="example: src/app.js or src/components"
          />

          <label htmlFor="workspace-content">New file content</label>
          <textarea
            id="workspace-content"
            value={fileContentInput}
            onChange={(event) => setFileContentInput(event.target.value)}
            rows={4}
            placeholder="Optional file content"
          />

          <div className="backend-actions wrap-actions">
            <button type="button" className="save" onClick={createFile} disabled={fileActionLoading}>
              Create File
            </button>
            <button type="button" className="refresh" onClick={createFolder} disabled={fileActionLoading}>
              Create Folder
            </button>
            <button
              type="button"
              className="refresh"
              onClick={() => folderUploadInputRef.current?.click()}
              disabled={fileActionLoading}
            >
              Upload Folder
            </button>
            <button
              type="button"
              className="refresh"
              onClick={() => refreshWorkspaceFiles()}
              disabled={fileActionLoading}
            >
              Refresh Files
            </button>
            <input
              ref={folderUploadInputRef}
              type="file"
              multiple
              hidden
              onChange={uploadFolder}
            />
          </div>

          {fileMessage && <p className="message">{fileMessage}</p>}
        </div>

        <div className="backend-card">
          <h3>Room Files</h3>
          <ul className="workspace-file-list">
            {workspaceFiles.length === 0 && (
              <li>No files found yet. Create one and refresh.</li>
            )}
            {workspaceFiles.map((filePath) => (
              <li key={filePath}>
                <span>{filePath}</span>
                <button
                  type="button"
                  className="open-file"
                  onClick={() => openFileInWorkspace(filePath)}
                >
                  Open in VS Code
                </button>
              </li>
            ))}
          </ul>
        </div>

        <div className="backend-card">
          <h3>Uploaded Folders</h3>
          <p>
            Folders uploaded for this room appear here. Open any folder in VS Code.
          </p>
          <ul className="workspace-file-list">
            {uploadedFolders.length === 0 && (
              <li>No uploaded folders yet. Use Upload Folder to add one.</li>
            )}
            {uploadedFolders.map((folderName) => (
              <li key={folderName}>
                <span>{folderName}</span>
                <div className="saved-actions">
                  <button
                    type="button"
                    className="open-file"
                    onClick={() => openUploadedFolderInWorkspace(folderName)}
                  >
                    Open in VS Code
                  </button>
                </div>
              </li>
            ))}
          </ul>
        </div>
      </section>

      <section className="backend-panel">
        <div className="backend-card">
          <h3>Save Student Projects (Spring Boot + MySQL)</h3>
          <p>
            This stores project metadata in your MySQL database through the
            Spring Boot backend.
          </p>

          <label htmlFor="project-title">Project title</label>
          <input
            id="project-title"
            value={projectTitle}
            onChange={(event) => setProjectTitle(event.target.value)}
            placeholder="Enter project name"
          />

          <label htmlFor="project-description">Description</label>
          <textarea
            id="project-description"
            value={projectDescription}
            onChange={(event) => setProjectDescription(event.target.value)}
            placeholder="What is this project about?"
            rows={3}
          />

          <div className="backend-actions">
            <button type="button" className="save" onClick={saveProject} disabled={isSaving}>
              {isSaving ? 'Saving...' : 'Save Project'}
            </button>
            <button type="button" className="refresh" onClick={loadSavedProjects}>
              Refresh List
            </button>
          </div>

          {projectMessage && <p className="message">{projectMessage}</p>}
        </div>

        <div className="backend-card">
          <h3>Saved Projects</h3>
          <ul className="saved-list">
            {savedProjects.length === 0 && (
              <li>No projects saved yet. Save one to test backend connection.</li>
            )}
            {savedProjects.map((project) => (
              <li key={project.id}>
                <strong>{project.title}</strong>
                <span>{project.description || 'No description'}</span>
                <small>
                  Starter: {project.starterId || 'N/A'} | Updated:{' '}
                  {project.updatedAt
                    ? new Date(project.updatedAt).toLocaleString()
                    : 'N/A'}
                </small>
                <div className="saved-actions">
                  <button
                    type="button"
                    className="open-file"
                    onClick={() => openSavedProjectInWorkspace(project)}
                    disabled={isLaunching}
                  >
                    {isLaunching ? 'Opening...' : 'Open in VS Code'}
                  </button>
                </div>
              </li>
            ))}
          </ul>
        </div>
      </section>

      <section className="backend-panel">
        <div className="backend-card collab-card">
          <h3>Real-Time Classroom Collaboration</h3>
          <p>
            Multiple students can type in this same room and changes appear live for everyone.
          </p>

          <label htmlFor="collab-room">Shared project room ID</label>
          <input
            id="collab-room"
            value={collabProjectId}
            onChange={(event) => setCollabProjectId(event.target.value)}
            placeholder="example: project-team-a"
          />

          <label htmlFor="collab-password">Room password</label>
          <input
            id="collab-password"
            type="password"
            value={roomPassword}
            onChange={(event) => setRoomPassword(event.target.value)}
            placeholder="Set or enter room password"
          />

          <label htmlFor="collab-folder">Folder to share (optional)</label>
          <input
            id="collab-folder"
            value={roomFolderPath}
            onChange={(event) => setRoomFolderPath(event.target.value)}
            placeholder="example: shared-notes or project-a/src"
          />

          <div className="backend-actions wrap-actions">
            <button
              type="button"
              className="save"
              onClick={createSecureRoom}
              disabled={roomLoading}
            >
              {roomLoading ? 'Please wait...' : 'Create Room'}
            </button>
            <button
              type="button"
              className="refresh"
              onClick={connectCollaboration}
              disabled={roomLoading}
            >
              Join Room
            </button>
          </div>

          {roomMessage && <p className="message">{roomMessage}</p>}

          <p className="collab-status">{collabStatus}</p>

          <label htmlFor="collab-editor">Shared code editor</label>
          <textarea
            id="collab-editor"
            className="collab-editor"
            value={sharedCode}
            onChange={(event) => handleCodeChange(event.target.value)}
            rows={14}
          />
        </div>
      </section>
    </main>
  )
}

export default App
