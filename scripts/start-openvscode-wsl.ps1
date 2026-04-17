$ErrorActionPreference = 'Stop'

$workspaceWin = "C:/Users/ggowt/Documents/student-platform"
$workspaceWsl = "/mnt/c/Users/ggowt/Documents/student-platform"
$installRoot = "\$HOME/.openvscode-server"
$archivePath = "/tmp/openvscode-server.tar.gz"
$releaseUrl = "https://github.com/gitpod-io/openvscode-server/releases/download/openvscode-server-v1.109.5/openvscode-server-v1.109.5-linux-x64.tar.gz"

$wslScript = @"
set -e
mkdir -p $installRoot
if [ ! -x $installRoot/bin/openvscode-server ]; then
  curl -L "$releaseUrl" -o $archivePath
  tar -xzf $archivePath -C $installRoot --strip-components=1
fi

# Install useful extensions. Some proprietary extensions may require separate licensing.
$installRoot/bin/openvscode-server --install-extension GitHub.vscode-pull-request-github || true
$installRoot/bin/openvscode-server --install-extension GitHub.copilot || true
$installRoot/bin/openvscode-server --install-extension GitHub.copilot-chat || true

$installRoot/bin/openvscode-server \
  --host 0.0.0.0 \
  --port 3001 \
  --without-connection-token \
  --workspace-folder $workspaceWsl
"@

wsl -d Ubuntu -e bash -lc $wslScript
