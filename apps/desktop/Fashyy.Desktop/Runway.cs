using Windows.Media.Core;
using Windows.Media.Playback;
using Fashyy.Desktop.Core;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Windows.Storage;

namespace Fashyy.Desktop;

public sealed partial class MainWindow
{
    private IEnumerable<string> History() => Directory.EnumerateFiles(data, "*.run")
        .OrderByDescending(File.GetCreationTimeUtc).Select(path => Path.GetFileNameWithoutExtension(path));

    private void Runs()
    {
        Page("Runway");
        Body.Children.Add(Button("Upload video", UploadVideo, true));
        Body.Children.Add(Text("Clips delete after seven days."));
        if (!History().Any()) Body.Children.Add(Text("No practice sessions yet. Upload a full-body walk."));
        foreach (var id in History())
        {
            var created = File.GetCreationTime(FileFor(id, ".run"));
            var session = Section(created.ToString("g"));
            if (created.AddDays(7) <= DateTime.Now)
            {
                session.Children.Add(Text("Expired"));
                if (local)
                {
                    File.Delete(FileFor(id, ".mp4"));
                    File.Delete(FileFor(id, ".run"));
                    File.Delete(FileFor(id, ".unseen"));
                    continue;
                }
            }
            else session.Children.Add(Button("Open review", () => Review(id)));
            session.Children.Add(Button("Delete now", () => DeleteClip(id)));
        }
    }

    private void UploadVideo()
    {
        Page("Upload runway video", Runs);
        Body.Children.Add(Text("Use a fixed camera. Keep one person in frame from head to toe through the turn."));
        Body.Children.Add(Text("MP4 or MOV · 200 MB · 120 seconds maximum"));
        Body.Children.Add(Button("Browse files", () => Work(async ct =>
        {
            var file = await Pick(true);
            if (file == null) return;
            var properties = await file.Properties.GetVideoPropertiesAsync();
            if (properties.Duration.TotalSeconds is <= 0 or > 120 || new FileInfo(file.Path).Length > 200 * 1048576)
                throw new IOException("Choose a valid video up to 120 seconds and 200 MB.");
            Page("Upload runway video", Runs);
            Body.Children.Add(Text(file.Name));
            Body.Children.Add(Button(local ? "Save clip" : "Start analysis", () => Analyze(file), true));
            Body.Children.Add(Button("Choose another video", UploadVideo));
        })));
    }

    private void Analyze(StorageFile file)
    {
        Page(local ? "Saving clip" : "Analyzing walk", Runs);
        Body.Children.Add(new ProgressBar { IsIndeterminate = true });
        Body.Children.Add(Text(file.Name));
        var cancel = Button("Cancel", Runs, cancel: true);
        Body.Children.Add(cancel);
        Body.Children.Add(Button("Retry", () => Analyze(file)));
        Work(async ct =>
        {
            string id;
            if (api == null)
            {
                id = Guid.NewGuid().ToString("N");
                File.Copy(file.Path, FileFor(id, ".mp4"));
            }
            else
            {
                using var stream = await file.OpenStreamForReadAsync();
                var result = await api.AnalyzeRunwayAsync(stream, file.Name, cancellationToken: ct);
                id = result.Id ?? throw new IOException("Missing analysis ID.");
            }
            ct.ThrowIfCancellationRequested();
            File.WriteAllText(FileFor(id, ".run"), file.Name);
            Page("Runway", Runs);
            Review(id);
        });
    }

    private void DeleteClip(string id) => Confirm("Delete clip?", "Remove this clip and its analysis?", () => Work(async ct =>
    {
        await RemoveClip(id, ct);
        Runs();
    }));

    private async Task RemoveClip(string id, CancellationToken ct)
    {
        if (api != null)
        {
            try { await api.DeleteRunwayAsync(id, ct); }
            catch (ApiException ex) when (ex.StatusCode == System.Net.HttpStatusCode.NotFound) { }
        }
        File.Delete(FileFor(id, ".mp4"));
        File.Delete(FileFor(id, ".run"));
        File.Delete(FileFor(id, ".unseen"));
    }

    private void Review(string id)
    {
        Page("Runway review", Runs);
        Body.Children.Add(Button("Delete now", () => DeleteClip(id)));
        Body.Children.Add(Text("Clips delete after seven days."));
        Body.Children.Add(Button("Retry playback", () => Review(id)));
        Work(async ct =>
        {
            var result = api == null ? null : await api.GetRunAsync(id, ct);
            var path = FileFor(id, ".mp4");
            if (api != null) await api.DownloadRunwayVideoAsync(id, path, ct);
            var clip = await StorageFile.GetFileFromPathAsync(path);
            ct.ThrowIfCancellationRequested();
            var player = new MediaPlayer();
            var element = new MediaPlayerElement { Height = 360, AreTransportControlsEnabled = true };
            element.SetMediaPlayer(player);
            element.Source = MediaSource.CreateFromStorageFile(clip);
            var observations = new StackPanel { Spacing = 12 };
            Body.Children.Add(Split(element, observations));
            var timer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(100) };
            cleanup = () =>
            {
                timer.Stop();
                element.Source = null;
                player.Dispose();
                if (api != null) File.Delete(path);
            };
            var session = player.PlaybackSession;
            Body.Children.Add(Button("−5 seconds", () => session.Position = TimeSpan.FromSeconds(Math.Max(0,session.Position.TotalSeconds - 5))));
            Body.Children.Add(Button("+5 seconds", () => session.Position += TimeSpan.FromSeconds(5)));
            Body.Children.Add(Button("Toggle 0.75× speed", () => session.PlaybackRate = session.PlaybackRate == 1 ? .75 : 1));
            if (result?.Status != "ok")
            {
                Body.Children.Add(Text(result?.Message ?? "Local playback only. Analysis requires a processing provider."));
                return;
            }
            var events = result.Events ?? new List<RunwayEvent>();
            if (events.Count == 0) Body.Children.Add(Text("No flagged moments."));
            var file = FileFor(id, ".unseen");
            var unseen = File.Exists(file) ? File.ReadAllLines(file).ToHashSet() : new HashSet<string>();
            RunwayEvent? loop = null;
            timer.Tick += (_, _) =>
            {
                if (loop != null && session.Position.TotalSeconds >= loop.End) session.Position = TimeSpan.FromSeconds(loop.Start);
            };
            timer.Start();
            foreach (var moment in events)
            {
                var key = events.IndexOf(moment).ToString();
                var panel = Section($"{moment.Start:0.00}s · {moment.Metric.Replace('_',' ')}", observations);
                panel.Children.Add(Text(moment.Direction));
                var label = Text(unseen.Contains(key) ? "Unseen" : "Observed");
                panel.Children.Add(label);
                panel.Children.Add(Button("Seek", () => { loop = null; session.Position = TimeSpan.FromSeconds(moment.Start); }));
                panel.Children.Add(Button("Replay", () => { loop = moment; session.Position = TimeSpan.FromSeconds(moment.Start); player.Play(); }));
                panel.Children.Add(Button("Mark unseen / undo", () =>
                {
                    if (!unseen.Add(key)) unseen.Remove(key);
                    File.WriteAllLines(file, unseen);
                    label.Text = unseen.Contains(key) ? "Unseen" : "Observed";
                }));
            }
        });
    }
}
