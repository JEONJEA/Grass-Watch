$ErrorActionPreference = 'Stop'

$backendDirectory = Split-Path -Parent $MyInvocation.MyCommand.Path
$projectDirectory = Split-Path -Parent $backendDirectory
$envPath = Join-Path $projectDirectory '.env'
$env:GRADLE_USER_HOME = Join-Path $backendDirectory '.gradle-user'

if (-not (Test-Path -LiteralPath $envPath)) {
    throw "환경 파일을 찾을 수 없습니다: $envPath"
}

foreach ($line in Get-Content -LiteralPath $envPath) {
    $trimmedLine = $line.Trim()
    if ($trimmedLine.Length -eq 0 -or $trimmedLine.StartsWith('#')) {
        continue
    }

    $separatorIndex = $trimmedLine.IndexOf('=')
    if ($separatorIndex -le 0) {
        continue
    }

    $key = $trimmedLine.Substring(0, $separatorIndex).Trim()
    $value = $trimmedLine.Substring($separatorIndex + 1).Trim()
    if ($value.Length -ge 2 -and
        (($value.StartsWith('"') -and $value.EndsWith('"')) -or
         ($value.StartsWith("'") -and $value.EndsWith("'")))) {
        $value = $value.Substring(1, $value.Length - 2)
    }

    [Environment]::SetEnvironmentVariable($key, $value, 'Process')
}

$requiredKeys = @(
    'DB_USERNAME',
    'DB_PASSWORD',
    'JWT_SECRET'
)

$missingKeys = @($requiredKeys | Where-Object {
    [string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($_, 'Process'))
})
if ($missingKeys.Count -gt 0) {
    throw "필수 환경변수가 없습니다: $($missingKeys -join ', ')"
}

$oauthProviderKeys = @{
    github = @('GITHUB_CLIENT_ID', 'GITHUB_CLIENT_SECRET')
    google = @('GOOGLE_CLIENT_ID', 'GOOGLE_CLIENT_SECRET')
    kakao = @('KAKAO_CLIENT_ID', 'KAKAO_CLIENT_SECRET')
}
$missingOAuthProviders = @($oauthProviderKeys.GetEnumerator() | Where-Object {
    $_.Value | Where-Object {
        [string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($_, 'Process'))
    }
} | ForEach-Object { $_.Key })
if ($missingOAuthProviders.Count -gt 0) {
    Write-Warning "설정되지 않은 OAuth provider: $($missingOAuthProviders -join ', ')"
}

Push-Location $backendDirectory
try {
    & .\gradlew.bat bootRun --no-daemon '--args=--spring.profiles.active=local,oauth'
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
}
finally {
    Pop-Location
}
