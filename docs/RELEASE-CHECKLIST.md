# Release checklist

Use this after downloading the APK and Windows installer or zip from the GitHub Release.
Record the result against the step in [`blueprint/PROGRESS.md`](blueprint/PROGRESS.md).

## Assets

| Asset | Expected |
| --- | --- |
| `Fashyy-<version>.apk` | Signed release APK, version matches the tag |
| `Fashyy-Setup-x64.exe` | Per-user Windows installer; currently unsigned |
| `Fashyy-Windows-x64.zip` | Windows x64 Tauri executable with embedded assets, requires WebView2 |
| `SHA256SUMS.txt` | Hashes for all three downloadable binaries |

Verify the download before installing:

```bash
sha256sum -c SHA256SUMS.txt
```

## Android

- [ ] Install the APK across the available Android device cohort (Vivo Y50/Y30 are optional examples); record OS, ABI, device profile and tested coverage gaps. Confirm native runtime loading and per-feature gates. Allow install from the file manager if Android asks.
- [ ] Set the service URL and bearer token in **Service**.
- [ ] Wardrobe: add a garment, confirm the suggested category, edit all six
      anchors, search, filter, and delete a garment.
- [ ] Runway: upload a full-body walking clip.
- [ ] Runway: the result shows a player, summary, timeline chips, and flagged
      moments.
- [ ] Tap a timeline chip or a flagged moment. The player seeks to that
      timestamp and plays.
- [ ] Upload a waist-up or feet-out clip. The app shows **No assessment** and a
      reason instead of a score.
- [ ] Delete the analysis. The result disappears and the clip is no longer
      available.
- [ ] Background the app during playback. Playback stops or releases cleanly.

## Windows

- [ ] Verify the installer and ZIP against the checksum file. Install as a standard user and launch via the Fashyy Desktop Start Menu folder. Check icon, version and WebView2 prerequisites.
- [ ] Verify the ZIP separately by launching `Fashyy.exe`. Check that personal data survives uninstall and that legacy WinUI and preview data remain intact.
- [ ] Test Local manual imports, editing, photo replacement, six anchors and deletion. Test Hosted HTTPS authentication and missing-look repair.
- [ ] Upload a clip, seek, replay, mark unseen, reopen and delete it. Check seven-day expiry and abstention messages.
- [ ] Check permission denial, webcam switching, calibration, fixed overlay and camera release. Verify 3D example rotation, zoom and photo fallback.
- [ ] Verify window resizing, DPI, snapping, keyboard navigation, themes, upgrade and rollback on the target laptop. See [Windows instructions](../apps/desktop-tauri/README.md).

## Known limitations

- Automated Local analysis, real tracking and garment reconstruction are pending.
- The backend uses one shared bearer token and one SQLite process.

## Report

For each platform, record:

- device or laptop name and OS version;
- whether the APK installed and launched;
- the exact runway clip used and whether the result was `ok` or `abstained`;
- whether timeline seeking worked;
- whether delete removed the clip;
- any error text or screenshot.
