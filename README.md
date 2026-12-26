# HacknPlan Feedback

Android app to jot down feedback during a playtest and turn it into HacknPlan tasks. Unofficial: not affiliated with HacknPlan.

<p>
  <img src="screenshots/note.png" width="250" alt="New note form with board, category, title, description and coloured tags">
  <img src="screenshots/board.png" width="250" alt="Tasks in the Planned column of a board">
  <img src="screenshots/drafts.png" width="250" alt="A note kept as a draft because there was no connection">
</p>

- **Quick notes:** title, tags and send. The task is created in Planned.
- **Works offline:** unsent notes are kept as drafts, and retrying never duplicates a task.
- **Private:** your API key is encrypted on your phone with AES-GCM and Android Keystore.
- **Two styles:** the look of our game, Roninraver, or your phone's own colours. Switch under *Ajustes > Estilo*.

Built with Kotlin, Jetpack Compose, Material 3, Room and Retrofit. The interface is in Spanish.
Fonts: Pirata One and Saira Semi Condensed, both under the SIL Open Font License 1.1.

## Install

Requires Android 8 or later.

1. On your phone, download the `.apk` from the
   [latest release](https://github.com/Sejusa/hacknplan-feedback/releases/latest).
2. Open the downloaded file. Android will ask for permission to install unknown apps: allow it.
3. On the HacknPlan website, create your own API key under **your avatar > Settings > API > Create**, with the
   *Projects Read*, *Work Items Read* and *Work Items Write* scopes. Copy it right away: it is only shown once.
4. Paste it into the app and choose a project, a board and a category.

The HacknPlan project needs a tag named **Revisar** and a stage named **Planned**. The app warns you if either is missing.

**Updating:** install the new `.apk` on top, without uninstalling. Your session and drafts are kept.

## Your API key

- Everyone uses their own. It is not in the code or in the `.apk`, and you should never share it.
- It is stored encrypted on your phone, kept out of backups, and only sent over HTTPS to `api.hacknplan.com`.
- If you lose your phone, revoke it in HacknPlan under **Settings > API > Revoke**.
