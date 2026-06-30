# ============================================================================
#  Event Volunteer Management System - one-click setup & run
#  Invoked by Run.bat. Detects Java/MySQL, downloads the JDBC driver,
#  creates+seeds the database on first run, compiles, and launches the app.
# ============================================================================

# 'Continue' (not 'Stop') so that normal stderr output from native tools like
# java/javac/mysql isn't mistaken for a fatal error. We check exit codes and
# use try/catch explicitly where it matters.
$ErrorActionPreference = 'Continue'
Set-Location -Path $PSScriptRoot

$JAR_NAME = 'mysql-connector-j-8.4.0.jar'
$JAR_PATH = Join-Path 'lib' $JAR_NAME
$JAR_URL  = "https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.4.0/$JAR_NAME"

function Section($msg) { Write-Host ""; Write-Host ">> $msg" -ForegroundColor Cyan }
function Ok($msg)      { Write-Host "   [OK] $msg" -ForegroundColor Green }
function Fail($msg) {
    Write-Host ""; Write-Host "   [ERROR] $msg" -ForegroundColor Red
    Write-Host ""; Read-Host "Press Enter to close"; exit 1
}

Write-Host "==========================================================="
Write-Host "  Event Volunteer Management System - Setup & Run"
Write-Host "==========================================================="

# --- 1. Java -----------------------------------------------------------------
Section "Checking for Java"
if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Fail "Java is not installed (or not on PATH). Install JDK 8 or higher from`n   https://www.oracle.com/java/technologies/downloads/  then run this again."
}
if (-not (Get-Command javac -ErrorAction SilentlyContinue)) {
    Fail "Found 'java' but not 'javac'. You need the full JDK (not just the JRE)."
}
$javaVer = (cmd /c "java -version 2>&1" | Select-Object -First 1)
Ok "Java found: $javaVer"

# --- 2. MySQL driver jar -----------------------------------------------------
Section "Checking for the MySQL driver"
if (Test-Path $JAR_PATH) {
    Ok "Driver already present ($JAR_PATH)"
} else {
    Write-Host "   Downloading $JAR_NAME ..."
    if (-not (Test-Path 'lib')) { New-Item -ItemType Directory -Path 'lib' | Out-Null }
    try {
        Invoke-WebRequest -Uri $JAR_URL -OutFile $JAR_PATH
        Ok "Driver downloaded"
    } catch {
        Fail "Could not download the driver. Check your internet connection.`n   You can also download it manually from:`n   $JAR_URL`n   and place it in the 'lib' folder."
    }
}

# --- 3. First-time database setup -------------------------------------------
# db.properties acts as the "already set up" marker AND supplies credentials.
if (Test-Path 'db.properties') {
    Section "Database"
    Ok "Already configured (db.properties found) - skipping database setup"
} else {
    Section "Setting up the database (first run only)"

    # Locate mysql.exe
    $mysql = $null
    if (Get-Command mysql -ErrorAction SilentlyContinue) {
        $mysql = (Get-Command mysql).Source
    } else {
        $found = Get-ChildItem "C:\Program Files\MySQL" -Recurse -Filter 'mysql.exe' -ErrorAction SilentlyContinue |
                 Where-Object { $_.FullName -match '\\bin\\mysql.exe$' } | Select-Object -First 1
        if ($found) { $mysql = $found.FullName }
    }
    if (-not $mysql) {
        Fail "Could not find mysql.exe. Make sure MySQL Server is installed.`n   Expected at: C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
    }
    Ok "Using MySQL client: $mysql"

    # Ask for credentials
    Write-Host ""
    $dbUser = Read-Host "   Enter your MySQL username (press Enter for 'root')"
    if ([string]::IsNullOrWhiteSpace($dbUser)) { $dbUser = 'root' }
    $secure = Read-Host "   Enter your MySQL password (typing is hidden)" -AsSecureString
    $dbPass = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
                [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))

    # Run schema then seed, feeding the .sql files via stdin. MYSQL_PWD avoids
    # putting the password on the command line.
    $env:MYSQL_PWD = $dbPass
    try {
        Write-Host "   Creating database and tables (schema.sql) ..."
        Get-Content 'schema.sql' -Raw | & $mysql --user=$dbUser
        if ($LASTEXITCODE -ne 0) { throw "schema.sql failed" }

        Write-Host "   Loading sample data (seed.sql) ..."
        Get-Content 'seed.sql' -Raw | & $mysql --user=$dbUser event_volunteer_db
        if ($LASTEXITCODE -ne 0) { throw "seed.sql failed" }
    } catch {
        $env:MYSQL_PWD = $null
        Fail "Database setup failed - the username or password is probably wrong,`n   or MySQL Server is not running. Delete nothing and just run this again."
    }

    # Write db.properties so the app (and future runs) use these credentials.
    $url = 'jdbc:mysql://localhost:3306/event_volunteer_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
    @(
        "db.url=$url",
        "db.user=$dbUser",
        "db.password=$dbPass"
    ) | Set-Content -Path 'db.properties' -Encoding ASCII
    $env:MYSQL_PWD = $null
    Ok "Database ready and credentials saved to db.properties"
}

# --- 4. Compile --------------------------------------------------------------
Section "Compiling the application"
$sources = (Get-ChildItem -Recurse src -Filter *.java).FullName
javac -encoding UTF-8 -d out $sources
if ($LASTEXITCODE -ne 0) { Fail "Compilation failed (see messages above)." }
Ok "Compiled successfully"

# --- 5. Run ------------------------------------------------------------------
Section "Starting the application"
Write-Host "   A login window will open. Log in with:  admin / admin123" -ForegroundColor Yellow
Write-Host "   (You can close this black window after the app opens.)"
Write-Host ""
java -cp "out;$JAR_PATH" Main
