# PC Games Downloader

An independent Android companion for discovering PC games and collecting authorized Windows game files on a phone before transferring them to a PC.

## Current MVP
- Search the public Steam Store catalog for game names and App IDs.
- Open official Steam store pages.
- Accept HTTPS links shared from a browser or pasted into the app.
- Download authorized files into Android Downloads.
- Build a debug APK with GitHub Actions.

## Important distinction
SteamDB and the Steam Store provide game metadata, not public hosting for complete Windows game files. This app does not bypass Steam ownership checks, authentication, or download restrictions. Use official backups or direct links from sources that authorize the download.

## Build
Open GitHub Actions, run Build Android APK, then download the pc-games-downloader-debug artifact.
