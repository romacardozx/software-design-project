# Setup rapido del entorno local para Windows (PowerShell).
# Uso: powershell -ExecutionPolicy Bypass -File scripts\setup.ps1
# Idempotente: seguro de correr varias veces sin pisar configuraciones previas.

$ErrorActionPreference = "Stop"

$RootDir = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
Set-Location $RootDir

function Write-Header($Message) {
    Write-Host ""
    Write-Host "▸ $Message" -ForegroundColor Cyan
}
function Write-Ok($Message) {
    Write-Host "  ✓ $Message" -ForegroundColor Green
}
function Write-Warn($Message) {
    Write-Host "  ⚠ $Message" -ForegroundColor Yellow
}
function Write-Fail($Message) {
    Write-Host "  ✗ $Message" -ForegroundColor Red
}

function Get-JavaMajor($JavaExe) {
    try {
        $firstLine = (& $JavaExe -version 2>&1 | Select-Object -First 1) -as [string]
        if ($firstLine -match '"(\d+)[\.\-_"]') {
            return $Matches[1]
        }
    } catch {
        return $null
    }
    return $null
}

function Find-ToolchainJdk25 {
    $tcFile = Join-Path $env:USERPROFILE ".m2\toolchains.xml"
    if (-not (Test-Path $tcFile)) { return $null }
    try {
        [xml]$xml = Get-Content -Path $tcFile -Raw
        foreach ($tc in $xml.toolchains.toolchain) {
            if ($tc.provides.version.Trim() -eq "25") {
                $homePath = $tc.configuration.jdkHome.Trim()
                if ($homePath -and (Test-Path (Join-Path $homePath "bin\java.exe"))) {
                    return $homePath
                }
            }
        }
    } catch {
        return $null
    }
    return $null
}

function Find-Jdk25 {
    $existing = Find-ToolchainJdk25
    if ($existing) { return $existing }

    if ($env:JAVA_HOME) {
        $javaExe = Join-Path $env:JAVA_HOME "bin\java.exe"
        if ((Test-Path $javaExe) -and (Get-JavaMajor $javaExe) -eq "25") {
            return $env:JAVA_HOME
        }
    }

    $patterns = @(
        "C:\Program Files\Eclipse Adoptium\jdk-25*",
        "C:\Program Files\Java\jdk-25*",
        "C:\Program Files\Microsoft\jdk-25*",
        "C:\Program Files\Amazon Corretto\jdk25*",
        "C:\Program Files\Zulu\zulu-25*",
        (Join-Path $env:LOCALAPPDATA "Programs\Eclipse Adoptium\jdk-25*"),
        (Join-Path $env:USERPROFILE ".jdks\*25*")
    )

    foreach ($pattern in $patterns) {
        foreach ($dir in (Get-Item -Path $pattern -ErrorAction SilentlyContinue)) {
            if (Test-Path (Join-Path $dir.FullName "bin\java.exe")) {
                return $dir.FullName
            }
        }
    }

    return $null
}

function Ensure-ToolchainsXml($JdkHome) {
    $m2Dir = Join-Path $env:USERPROFILE ".m2"
    $tcFile = Join-Path $m2Dir "toolchains.xml"
    if (-not (Test-Path $m2Dir)) {
        New-Item -ItemType Directory -Path $m2Dir -Force | Out-Null
    }

    if (Find-ToolchainJdk25) {
        Write-Ok "Toolchain Maven JDK 25 ya configurado ($JdkHome)"
        return
    }

    $escapedHome = [System.Security.SecurityElement]::Escape($JdkHome)
    if (-not (Test-Path $tcFile)) {
        $content = @"
<?xml version="1.0" encoding="UTF-8"?>
<toolchains>
  <toolchain>
    <type>jdk</type>
    <provides>
      <version>25</version>
    </provides>
    <configuration>
      <jdkHome>$escapedHome</jdkHome>
    </configuration>
  </toolchain>
</toolchains>
"@
        Set-Content -Path $tcFile -Value $content -Encoding UTF8
        Write-Ok "Creado $tcFile con JDK 25 ($JdkHome)"
    } else {
        $raw = Get-Content -Path $tcFile -Raw
        if ($raw -match '<version>\s*25\s*</version>') {
            Write-Warn "$tcFile ya menciona version 25 con otra ruta; revisalo manualmente."
            return
        }
        $block = @"
  <toolchain>
    <type>jdk</type>
    <provides>
      <version>25</version>
    </provides>
    <configuration>
      <jdkHome>$escapedHome</jdkHome>
    </configuration>
  </toolchain>
</toolchains>
"@
        $updated = $raw -replace '</toolchains>', $block
        Set-Content -Path $tcFile -Value $updated -Encoding UTF8
        Write-Ok "Agregado JDK 25 a $tcFile ($JdkHome)"
    }
}

$Errors = 0

# 1. JDK 25 y toolchains.xml
Write-Header "1. JDK 25 y Maven toolchains"
$Jdk25 = Find-Jdk25
if (-not $Jdk25 -and (Get-Command winget -ErrorAction SilentlyContinue)) {
    Write-Host "  JDK 25 no encontrado; intentando instalar Eclipse Temurin 25 via winget..." -ForegroundColor DarkGray
    try {
        winget install --id EclipseAdoptium.Temurin.25.JDK -e --accept-package-agreements --accept-source-agreements
        $Jdk25 = Find-Jdk25
    } catch {
        Write-Warn "No se pudo instalar JDK 25 automaticamente con winget."
    }
}

if ($Jdk25) {
    Ensure-ToolchainsXml $Jdk25
} else {
    Write-Fail "No se encontro JDK 25. Instalalo (ej. Temurin 25 desde https://adoptium.net o IntelliJ) y volve a correr este script."
    $Errors++
}

# 2. pre-commit (opcional/recomendado, nunca aborta el setup)
Write-Header "2. pre-commit (formato y hooks de Git)"
if (-not (Get-Command pre-commit -ErrorAction SilentlyContinue)) {
    $installed = $false
    if (Get-Command pipx -ErrorAction SilentlyContinue) {
        try { pipx install pre-commit; $installed = $true } catch {}
    } elseif (Get-Command pip -ErrorAction SilentlyContinue) {
        try { pip install --user pre-commit; $installed = $true } catch {}
    } elseif (Get-Command py -ErrorAction SilentlyContinue) {
        try { py -m pip install --user pre-commit; $installed = $true } catch {}
    }
    if (-not $installed -and -not (Get-Command pre-commit -ErrorAction SilentlyContinue)) {
        Write-Warn "No se pudo instalar pre-commit automaticamente (instala Python 3 + 'pip install --user pre-commit')."
    }
} else {
    Write-Ok "pre-commit ya instalado ($(pre-commit --version))"
}

if ((Get-Command pre-commit -ErrorAction SilentlyContinue) -and (Test-Path ".git")) {
    try {
        pre-commit install | Out-Null
        Write-Ok "Git hook instalado (.git\hooks\pre-commit)"
    } catch {
        Write-Warn "No se pudo instalar el hook de git con pre-commit."
    }
}

# 3. Archivo .env
Write-Header "3. Archivo de entorno (.env)"
if (Test-Path ".env") {
    Write-Ok ".env ya existe (sin cambios)"
} elseif (Test-Path ".env.example") {
    Copy-Item ".env.example" ".env"
    Write-Ok ".env creado desde .env.example (ignorado por git)"
}

# 4. Dependencias de Maven
Write-Header "4. Dependencias de Maven"
if ($Jdk25) {
    $env:JAVA_HOME = $Jdk25
    $env:PATH = (Join-Path $Jdk25 "bin") + ";" + $env:PATH
    try {
        & .\mvnw.cmd --batch-mode -q dependency:go-offline
        if ($LASTEXITCODE -eq 0) {
            Write-Ok "Dependencias de Maven descargadas"
        } else {
            Write-Warn "mvnw.cmd dependency:go-offline devolvio codigo $LASTEXITCODE"
        }
    } catch {
        Write-Warn "No se pudieron descargar dependencias Maven: $_"
    }
} else {
    Write-Warn "Saltado hasta que instales JDK 25."
}

# 5. Diagnostico final
Write-Header "Diagnostico"
if (Get-Command docker -ErrorAction SilentlyContinue) {
    try {
        $dc = docker compose version --short 2>$null
        Write-Ok "Docker Compose disponible ($dc)"
    } catch {
        Write-Warn "Docker instalado, pero falta 'docker compose' (opcional si usas perfil local con H2)"
    }
} else {
    Write-Warn "Docker no instalado (opcional si corres solo en perfil local con H2)"
}

Write-Host ""
if ($Errors -eq 0) {
    Write-Ok "Entorno Windows listo. Comandos equivalentes sin make:"
    Write-Host "    .\mvnw.cmd spring-boot:run          # levantar app local (H2)" -ForegroundColor DarkGray
    Write-Host "    .\mvnw.cmd verify                   # tests + cobertura JaCoCo" -ForegroundColor DarkGray
    Write-Host "    .\mvnw.cmd compile checkstyle:check pmd:check spotbugs:check" -ForegroundColor DarkGray
    Write-Host "    .\mvnw.cmd -Pnullaway clean compile # NullAway" -ForegroundColor DarkGray
    Write-Host "    pre-commit run --all-files          # formato y checks" -ForegroundColor DarkGray
} else {
    Write-Fail "Hay $Errors requisito(s) pendiente(s) arriba."
    exit 1
}
