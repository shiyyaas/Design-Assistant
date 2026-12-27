using Fashyy.Desktop.Core;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Windows.Storage;

namespace Fashyy.Desktop;

public sealed partial class MainWindow
{
    private void Choose()
    {
        Page("Choose operating mode", state == "" ? null : Settings, true);
        Body.Children.Add(Text("Choose where Fashyy stores and processes your garments and clips. No account needed."));
        var onDevice = Section("Local");
        onDevice.Children.Add(Text("Private storage on this computer. Manual wardrobe and video playback work offline."));
        onDevice.Children.Add(Button("Continue with Local", LocalSetup, true));
        var hosted = Section("Hosted");
        hosted.Children.Add(Text("Connect to your server for garment extraction and runway analysis."));
        hosted.Children.Add(Button("Connect to server", Hosted));
        var left = (Border)Body.Children[Body.Children.Count - 2];
        var right = (Border)Body.Children[Body.Children.Count - 1];
        Body.Children.Remove(left);
        Body.Children.Remove(right);
        Body.Children.Add(Split(left, right));
        Body.Children.Add(Text("Local and Hosted data are stored separately. Switching never transfers data."));
    }

    private void LocalSetup()
    {
        Page("Local setup", Choose, true);
        var readiness = Section("Device readiness");
        readiness.Children.Add(Text("Manual wardrobe and playback available. The bundled worker and models are pending."));
        readiness.Children.Add(Text($"Free storage · {new DriveInfo(Path.GetPathRoot(folder)!).AvailableFreeSpace / 1048576} MB"));
        var packs = Section("Model packs");
        packs.Children.Add(Text("Wardrobe Cutout & Anchors · 220 MB"));
        packs.Children.Add(Text("Mirror Pose & Overlay · 240 MB · Optional"));
        packs.Children.Add(Text("Runway Walk Analysis · 180 MB · Optional"));
#if DEBUG
        packs.Children.Add(Button("Simulate setup", Download));
        packs.Children.Add(Button("Load development sample wardrobe", () =>
        {
            Activate("Local");
            SeedSamples();
            Refresh();
        }));
#endif
        Body.Children.Add(Button("Continue to wardrobe", () => Activate("Local"), true));
    }

    private void Download()
    {
        Page("Setting up Local", LocalSetup, true);
        Body.Children.Add(Text("Development simulation · no worker or models installed"));
        var progress = new ProgressBar { Maximum = 640 };
        var status = Text("Starting…");
        Body.Children.Add(progress);
        Body.Children.Add(status);
        var timer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(100) };
        var pause = Button("Pause", () => { if (timer.IsEnabled) timer.Stop(); else timer.Start(); });
        Body.Children.Add(pause);
        Body.Children.Add(Button("Cancel", LocalSetup));
        timer.Tick += (_, _) =>
        {
            progress.Value += 10;
            status.Text = $"{progress.Value} / 640 MB · simulated";
            if (progress.Value == 640)
            {
                timer.Stop();
                pause.IsEnabled = false;
                Body.Children.Add(Button("Continue to wardrobe", () => Activate("Local"), true));
            }
        };
        timer.Start();
        cleanup = timer.Stop;
    }

    private void Hosted()
    {
        Page("Hosted server", Choose, true);
        var url = new TextBox { Header = "Server URL", Text = local ? "" : state, PlaceholderText = "https://…" };
        var password = new PasswordBox { Header = "Access token · optional", Password = local ? "" : TokenStore.Load() ?? "" };
        Body.Children.Add(url);
        Body.Children.Add(password);
        var verified = Text("Test the connection before continuing.");
        AppSettings? settings = null;
        var save = Button("Connect and continue", () =>
        {
            if (settings == null) return;
            try
            {
                TokenStore.Save(settings.ApiToken);
                Activate(settings.ApiBaseUrl.ToString());
            }
            catch (Exception ex) { Show(ex.Message, true); }
        }, true);
        save.IsEnabled = false;
        void Reset()
        {
            save.IsEnabled = false;
            settings = null;
            verified.Text = "Test the connection before continuing.";
        }
        url.TextChanged += (_, _) => Reset();
        password.PasswordChanged += (_, _) => Reset();
        Body.Children.Add(Button("Test connection", () => Work(async ct =>
        {
            Reset();
            var target = AppSettings.FromValues(url.Text, password.Password);
            var uri = target.ApiBaseUrl;
            if (uri.Scheme != "https" || uri.UserInfo != "" || uri.Query != "" || uri.Fragment != "")
                throw new ArgumentException("Enter a valid HTTPS server URL.");
            using var test = new ApiClient(target);
            var health = await test.GetHealthAsync(ct);
            if (health.Status != "ok" || health.Db != "ok") throw new IOException("Server unavailable.");
            await test.GetGarmentsAsync(limit: 1, cancellationToken: ct);
            await test.GetLooksAsync(ct: ct);
            ct.ThrowIfCancellationRequested();
            if (url.Text.Trim().TrimEnd('/') != uri.ToString().TrimEnd('/') || password.Password.Trim() != (target.ApiToken ?? "")) return;
            verified.Text = "Reachable · Authentication verified · Wardrobe and Looks compatible";
            settings = target;
            save.IsEnabled = true;
        })));
        Body.Children.Add(verified);
        Body.Children.Add(save);
        Body.Children.Add(Button("Use Local", LocalSetup));
    }

    private void Activate(string mode)
    {
        state = mode;
        File.WriteAllText(config, mode);
        api?.Dispose();
        api = mode == "Local" ? null : new ApiClient(AppSettings.FromValues(mode, TokenStore.Load()));
        var key = local ? "local" : Convert.ToHexString(System.Security.Cryptography.SHA256.HashData(
            System.Text.Encoding.UTF8.GetBytes(mode)));
        data = Path.Combine(folder, key);
        Directory.CreateDirectory(data);
        cards.Clear();
        looks.Clear();
        selected = null;
        Clothes();
        Refresh();
    }

    private void Settings()
    {
        Page("Settings", Clothes);
        var mode = Section("Operating mode");
        mode.Children.Add(Text(local ? "Local · Manual wardrobe" : "Hosted · " + state));
        mode.Children.Add(Button("Manage operating mode", () =>
        {
            Page("Operating mode", Settings);
            Body.Children.Add(Text("Active mode · " + state));
            Body.Children.Add(Text("Local and Hosted collections stay separate. Switching never transfers your data."));
            Body.Children.Add(Button("Manage local models", LocalSetup));
            Body.Children.Add(Button("Test connection / edit server", Hosted));
            Body.Children.Add(Button("Switch mode", Choose, true));
        }));
        var appearance = Section("Appearance");
        var theme = new ComboBox { Header = "Theme", ItemsSource = new[] { "System", "Light", "Dark" },
            SelectedIndex = (int)Root.RequestedTheme };
        theme.SelectionChanged += (_, _) =>
        {
            Root.RequestedTheme = (ElementTheme)theme.SelectedIndex;
            File.WriteAllText(Path.Combine(folder, "theme"), Root.RequestedTheme.ToString());
        };
        appearance.Children.Add(theme);
        var privacy = Section("Camera & data privacy");
        privacy.Children.Add(Text("Mirror frames stay on this device. Runway clips delete after seven days."));
        privacy.Children.Add(Button("Camera settings", async () => await Windows.System.Launcher.LaunchUriAsync(new Uri("ms-settings:privacy-webcam"))));
        var storage = Section("Storage management");
        storage.Children.Add(Text($"{cards.Count} garments · {looks.Count} looks · {History().Count()} clips"));
        storage.Children.Add(Button("Delete all garments", () => Confirm("Delete all garments?", "Photos will be removed. Saved looks will show missing pieces.", () => Work(async ct =>
        {
            foreach (var card in cards.ToArray()) await Remove(card, ct);
            Refresh();
        }))));
        storage.Children.Add(Button("Delete all clips", () => Confirm("Delete all clips?", "Remove all clips and analyses in this history?", () => Work(async ct =>
        {
            foreach (var id in History().ToArray()) await RemoveClip(id, ct);
            Settings();
        }))));
        var about = Section("About Fashyy");
        about.Children.Add(Text("Fashyy · WinUI 3 · .NET 8"));
        about.Children.Add(Button("Open-source licenses", () =>
        {
            Page("Open-source licenses", Settings);
            foreach (var name in new[] { "inter", "jetbrains" })
                Body.Children.Add(Text(File.ReadAllText(Path.Combine(AppContext.BaseDirectory, "Assets", name + "_license.txt"))));
        }));
    }
}
