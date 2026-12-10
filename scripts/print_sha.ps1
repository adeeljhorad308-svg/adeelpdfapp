# Script to print SHA-1 and SHA-256 fingerprints for debug and release keys
Write-Host "=== ADEEL PDF KEY FINGERPRINTS ===" -ForegroundColor Cyan

$debugKeystore = "$env:USERPROFILE\.android\debug.keystore"
if (Test-Path $debugKeystore) {
    Write-Host "`n--- Debug Keystore ($debugKeystore) ---" -ForegroundColor Yellow
    keytool -list -v -keystore $debugKeystore -alias androiddebugkey -storepass android -keypass android | Select-String "SHA1:", "SHA256:", "Valid from:"
} else {
    Write-Host "`n[!] Debug keystore not found at $debugKeystore" -ForegroundColor Red
}

$keystoreProps = "keystore.properties"
if (Test-Path $keystoreProps) {
    Write-Host "`n--- Release Keystore (from $keystoreProps) ---" -ForegroundColor Yellow
    $props = @{}
    Get-Content $keystoreProps | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#")) {
            $parts = $line.Split('=', 2)
            if ($parts.Count -eq 2) {
                $props[$parts[0].Trim()] = $parts[1].Trim()
            }
        }
    }
    $storeFile = $props["storeFile"]
    $storePass = $props["storePassword"]
    $keyAlias = $props["keyAlias"]

    if ($storeFile -and (Test-Path $storeFile)) {
        keytool -list -v -keystore $storeFile -alias $keyAlias -storepass $storePass | Select-String "SHA1:", "SHA256:", "Valid from:"
    } else {
        Write-Host "[!] Release storeFile ($storeFile) not found." -ForegroundColor Red
    }
} else {
    Write-Host "`n[!] keystore.properties not found. Release fingerprints not available." -ForegroundColor Red
}
