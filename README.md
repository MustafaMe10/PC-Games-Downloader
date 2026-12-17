# PC Games Downloader

An independent Android companion for discovering PC games and downloading authorized Windows game files to a phone before transferring them to a PC.

## Current MVP
- Search the public Steam Store catalog for game names and App IDs.
- Start a download flow from each game card without opening the Steam store page.
- Accept a direct HTTPS file URL for the selected game or paste/share a link in the general downloader.
- Download authorized files into Android Downloads.
- Build a debug APK with GitHub Actions.

## Important limitation
The Steam Store catalog and SteamDB provide game metadata, not public hosting for complete Windows game files. A Steam App ID cannot be used to retrieve the full game files from this app. The in-app download flow therefore requires a direct HTTPS file URL from a source that authorizes the download. This app does not bypass Steam ownership checks, authentication, or download restrictions.

## Build
Open GitHub Actions, run Build Android APK, then download the pc-games-downloader-debug artifact.
