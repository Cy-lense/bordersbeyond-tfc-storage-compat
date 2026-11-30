$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    $java = Get-Command java.exe -ErrorAction SilentlyContinue
    if (-not $java -or ((& $java.Source --version | Select-Object -First 1) -notmatch '\b21(?:\.|\s)')) {
        $jdk = Get-ChildItem "$env:ProgramFiles\Eclipse Adoptium" -Directory -Filter 'jdk-21*' |
            Sort-Object Name -Descending | Select-Object -First 1
        if (-not $jdk) { throw 'Install an Eclipse Adoptium JDK 21 or put Java 21 on PATH.' }
        $env:JAVA_HOME = $jdk.FullName
    } else {
        $env:JAVA_HOME = Split-Path (Split-Path $java.Source)
    }
    $gradle = 'C:\Gradle\gradle-8.10.2\bin\gradle.bat'
    if (-not (Test-Path -LiteralPath $gradle)) {
        $gradle = (Get-Command gradle.bat -ErrorAction Stop).Source
    }
    & $gradle --no-daemon clean build
    if ($LASTEXITCODE -ne 0) { throw "Gradle exited with code $LASTEXITCODE." }
} finally {
    Pop-Location
}
