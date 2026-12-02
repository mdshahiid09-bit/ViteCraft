# ViteCraft — Mobile React + Vite Localhost IDE

**ViteCraft** (`dev.vitecraft.ide`) is a native Android IDE (Kotlin + Jetpack Compose) that lets developers create, edit, and preview **React + Tailwind CSS** websites directly on their phone with a **built-in localhost HTTP server** — no Termux or PC required.

## Key Features
- **Zero-Termux Localhost Server:** Embedded Kotlin HTTP server (`http://127.0.0.1:8080`, configurable port) backed by a Foreground Service so previews stay live in both the In-App WebView and **Google Chrome**.
- **Production-Ready In-App File Tree:** Slide-out VS Code-style explorer with unlimited nested folders, file-type icons, unsaved dots, Create/Rename/Duplicate/Delete/Copy-Path, instant search, and Collapse All.
- **Power Mobile Code Editor:** Multi-tab editor with syntax highlighting (`.jsx`, `.tsx`, `.js`, `.ts`, `.css`, `.html`, `.json`), line numbers, Undo/Redo, Find & Replace, Auto-Indent, Bracket Auto-Close, Auto-Save + Live-Reload, Quick-Symbol Bar, and 1-Tap Code Snippets (`useState`, `useEffect`, `rafce`).
- **3 Built-in Starter Templates:**
  1. React JS + Tailwind CSS (Vite Structure)
  2. React TypeScript (`.tsx`) + Tailwind CSS
  3. React + Router Multi-Page Starter
- **Fullscreen Preview & DevTools:** Mobile / Tablet / Desktop viewport switcher, Live JS Console & Error Viewer, In-App DOM/HTML Element Inspector, and 1-Tap **Open in Chrome**.
- **ZIP Export, Import & Full Workspace Backup:** Share single projects or back up/restore your entire workspace in one `.zip` file.
- **Customizable IDE Theme:** VS Code Dark + Electric Cyan & Violet default, plus AMOLED Black and Midnight Violet themes, adjustable editor font size, tab width, word wrap, and port.

## Build Automatically with GitHub Actions
1. Create a new GitHub repository and push all files from this folder to `main`.
2. Open the **Actions** tab — **Build ViteCraft APK** runs automatically on every push and uploads `ViteCraft-debug.apk` as a downloadable artifact.
3. To publish a **Signed Release APK** on **GitHub Releases**:
   - Add repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
   - Push a version tag:
     ```bash
     git tag v1.0.0
     git push origin v1.0.0
     ```
   - *(If signing secrets are not configured yet, the release workflow still builds and attaches an unsigned release APK cleanly.)*

## Tech Stack
- **Language & UI:** Kotlin, Jetpack Compose, Material 3
- **Localhost Server:** NanoHTTPD + Android Foreground Service
- **Runtime Preview Engine:** In-browser `@babel/standalone` + `esm.sh` ESM Import Maps + Tailwind CSS Play CDN
- **Min SDK:** Android 8.0 (API 26) | **Target SDK:** Android 15 (API 35)

## License
MIT License — see [LICENSE](LICENSE).
