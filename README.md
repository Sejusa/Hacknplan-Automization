# HacknPlan Feedback

Android app to jot down feedback during a playtest and turn it into HacknPlan tasks.

## Install

Requires Android 8 or later.

1. On your phone, sign in to GitHub and download the `.apk` from the
   [latest release](https://github.com/Sejusa/Hacknplan-Automization/releases/latest). The repository is private: if you
   get a 404 error, ask for access.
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
