# Release checklist

Use this after downloading the APK and Windows installer or zip from the GitHub Release.
Record the result against the step in [`blueprint/PROGRESS.md`](blueprint/PROGRESS.md).

## Assets

| Asset | Expected |
| --- | --- |
| `Fashyy-<version>.apk` | Signed release APK, version matches the tag |
| `Fashyy-Setup-x64.exe` | Per-user Windows installer; currently unsigned |
| `Fashyy-Windows-x64.zip` | Self-contained `win-x64` Windows companion |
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

- [ ] Install `Fashyy-Setup-x64.exe`, launch via Start Menu, verify optional desktop shortcut and normal-user permissions.
- [ ] Upgrade an earlier installer build and confirm personal wardrobe/settings remain intact; uninstall and verify app binaries/shortcuts removed while user data remains.
- [ ] Also verify the portable ZIP independently. Unzip `Fashyy-Windows-x64.zip` and run `Fashyy.Desktop.exe`.
- [ ] Set the service URL and bearer token, then connect.
- [ ] Wardrobe: add, filter, edit category and anchors, and delete a garment.
- [ ] Runway: upload a clip. The result dialog shows a player and a timeline.
- [ ] Click a timeline button. `MediaPlayerElement` seeks to that timestamp and
      plays.
- [ ] Delete the analysis from the result dialog.
- [ ] Close the app and confirm the temporary clip in `%TEMP%` is removed.

## Known limitations

- The live mirror is not part of this release; Steps 7 and 8 remain gated on
  device measurement.
- Runway replay and **Mark unseen** controls are not built yet.
- The Android and Windows runway result screens show the summary and event
  list, not a custom-drawn playhead.
- The backend uses one shared bearer token and one SQLite process.

## Report

For each platform, record:

- device or laptop name and OS version;
- whether the APK installed and launched;
- the exact runway clip used and whether the result was `ok` or `abstained`;
- whether timeline seeking worked;
- whether delete removed the clip;
- any error text or screenshot.
