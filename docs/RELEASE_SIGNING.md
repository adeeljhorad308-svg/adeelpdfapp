# Release Signing Setup Guide

This guide explains how release signing is configured for Adeel PDF.

## 1. Keystore Configuration
The project uses `keystore.properties` in the root folder (which is git-ignored) to configure release signing parameters.

Create `keystore.properties` in the root directory:
```properties
storeFile=release.keystore
storePassword=YOUR_STORE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_KEY_PASSWORD
```

If `keystore.properties` or `release.keystore` is not found, the build system automatically falls back to an unsigned release build with a clear warning message during compilation.

## 2. Generating Fingerprints
Run `scripts/print_sha.ps1` in PowerShell to print SHA-1 and SHA-256 fingerprints for both debug and release keys:
```powershell
.\scripts\print_sha.ps1
```

## 3. Firebase Console Configuration
Add both Debug and Release SHA-1 & SHA-256 fingerprints to your project under **Firebase Console -> Project Settings -> Android App**.
