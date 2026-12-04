$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $repoRoot ".env"

if (!(Test-Path -LiteralPath $envFile -PathType Leaf)) {
    throw "Repository .env file was not found."
}

foreach ($line in Get-Content -LiteralPath $envFile) {
    if ($line -match '^\s*(?:#|$)') {
        continue
    }

    if ($line -match '^\s*(?:export\s+)?([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)\s*$') {
        $name = $Matches[1]
        $value = $Matches[2].Trim()
        if (($value.StartsWith('"') -and $value.EndsWith('"')) -or
                ($value.StartsWith("'") -and $value.EndsWith("'"))) {
            $value = $value.Substring(1, $value.Length - 2)
        }

        if ([string]::IsNullOrWhiteSpace(
                [Environment]::GetEnvironmentVariable($name, "Process"))) {
            Set-Item -Path "Env:$name" -Value $value
        }
    }
}

foreach ($name in @("DB_URL", "DB_USERNAME", "DB_PASSWORD", "JWT_SECRET")) {
    if ([string]::IsNullOrWhiteSpace(
            [Environment]::GetEnvironmentVariable($name, "Process"))) {
        throw "Required environment variable $name is missing or empty."
    }
}

if ([System.Text.Encoding]::UTF8.GetByteCount($env:JWT_SECRET) -lt 32) {
    throw "JWT_SECRET must be at least 32 bytes."
}

if ($env:DB_URL -notmatch '^jdbc:postgresql://([^/:?#]+)(?::(\d+))?/([^?]+)') {
    throw "DB_URL must be a PostgreSQL JDBC URL."
}

$databaseHost = $Matches[1]
$databasePort = if ($Matches[2]) { [int]$Matches[2] } else { 5432 }
$databaseName = $Matches[3]

$tcp = [System.Net.Sockets.TcpClient]::new()
try {
    $connection = $tcp.ConnectAsync($databaseHost, $databasePort)
    if (!$connection.Wait(3000) -or !$tcp.Connected) {
        throw "PostgreSQL is not reachable at the configured DB_URL host and port."
    }
}
finally {
    $tcp.Dispose()
}

Write-Output "Required environment variables are present."
Write-Output "PostgreSQL is reachable at ${databaseHost}:${databasePort}; database ${databaseName}."

Push-Location (Join-Path $repoRoot "communityconnect-backend")
try {
    & .\mvnw.cmd spring-boot:run
    exit $LASTEXITCODE
}
finally {
    Pop-Location
}
