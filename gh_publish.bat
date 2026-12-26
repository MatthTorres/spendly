@echo off
"C:\Program Files\GitHub CLI\gh.exe" release upload v3.3.0 "C:\Users\juanc\FinanzasApp\app\build\outputs\apk\release\app-release.apk" --repo MatthTorres/spendly --clobber > C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
"C:\Program Files\GitHub CLI\gh.exe" release edit v3.3.0 --repo MatthTorres/spendly --draft=false >> C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
