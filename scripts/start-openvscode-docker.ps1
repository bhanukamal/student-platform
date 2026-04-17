$ErrorActionPreference = 'Stop'

$workspaceWin = "C:/Users/ggowt/Documents/student-platform/.classrooms"
$containerName = "student-platform-openvscode"
$imageName = "student-platform/openvscode-tools:latest"
$dockerfilePath = "scripts/openvscode-tools.Dockerfile"
$hostPort = 3001
$containerPort = 3000
$dockerBinDir = "C:\Program Files\Docker\Docker\resources\bin"

if (Test-Path $dockerBinDir) {
  $env:PATH = "$dockerBinDir;$env:PATH"
}

$dockerCmd = "docker"
$dockerExists = Get-Command $dockerCmd -ErrorAction SilentlyContinue
if ($null -eq $dockerExists) {
  $dockerFallback = "C:\Program Files\Docker\Docker\resources\bin\docker.exe"
  if (Test-Path $dockerFallback) {
    $dockerCmd = $dockerFallback
  } else {
    Write-Error "Docker CLI not found. Install Docker Desktop and reopen PowerShell, then run this script again."
  }
}

$existing = & $dockerCmd ps -a --filter "name=$containerName" --format "{{.ID}}"
if ($existing) {
  & $dockerCmd rm -f $containerName | Out-Null
}

& $dockerCmd build -f $dockerfilePath -t $imageName . | Out-Null

$runId = & $dockerCmd run -d --name $containerName `
  --restart unless-stopped `
  -p "${hostPort}:${containerPort}" `
  -v "${workspaceWin}:/home/workspace" `
  $imageName

if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($runId)) {
  Write-Error "Failed to start OpenVSCode container. Ensure Docker Desktop is running and try again."
}

Write-Output "OpenVSCode server started at http://localhost:$hostPort"
Write-Output "Workspace root is mounted from $workspaceWin to /home/workspace"
