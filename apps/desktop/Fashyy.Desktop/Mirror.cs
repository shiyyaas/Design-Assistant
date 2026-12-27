using Windows.Devices.Enumeration;
using Windows.Media.Capture;
using Windows.Media.Capture.Frames;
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
    private void CameraSetup()
    {
        if (selected == null || !Eligible(selected.Garment))
        {
            Show("Choose a verified top or outerwear piece.", true);
            return;
        }
        Page("Camera permission & device selection", Mirror);
        Body.Children.Add(Text("Allow webcam access for a local placement preview. Frames are never uploaded or saved."));
        Body.Children.Add(Text("Fixed overlay demonstration · tracking and fit assessment unavailable."));
        var picker = new ComboBox { Header = "Webcam" };
        Body.Children.Add(picker);
        var devices = new List<DeviceInformation>();
        Body.Children.Add(Button("Refresh cameras", () => Work(async ct =>
        {
            var found = await DeviceInformation.FindAllAsync(DeviceClass.VideoCapture);
            ct.ThrowIfCancellationRequested();
            devices.Clear();
            devices.AddRange(found);
            picker.ItemsSource = devices.Select(d => d.Name).ToArray();
            if (devices.Count == 0) throw new IOException("No webcam detected. Connect a camera and retry.");
            picker.SelectedIndex = 0;
        })));
        Body.Children.Add(Button("Allow webcam and calibrate", () =>
        {
            if (picker.SelectedIndex < 0) Show("Refresh cameras and select a webcam.", true);
            else Calibrate(devices[picker.SelectedIndex]);
        }, true));
        Body.Children.Add(Button("Camera settings", async () => await Windows.System.Launcher.LaunchUriAsync(new Uri("ms-settings:privacy-webcam"))));
    }

    private void Calibrate(DeviceInformation device)
    {
        Page("Body tracking calibration", CameraSetup);
        Body.Children.Add(Text(device.Name));
        Body.Children.Add(Text("Stand centered with shoulders level. Keep the waist in view and use even lighting."));
        Body.Children.Add(Text("Check alignment manually before starting. No automated tracking is active."));
        Body.Children.Add(Button("Start live preview", () => Live(device), true));
    }

    private void Live(DeviceInformation device)
    {
        Page("Live Mirror", Mirror);
        Body.Children.Add(Button("Stop", Mirror, true));
        Body.Children.Add(Text("Placement preview · fixed overlay · processed on this device"));
        Work(async ct =>
        {
            var capture = new MediaCapture();
            MediaPlayer? player = null;
            cleanup = () => { player?.Dispose(); capture.Dispose(); };
            await capture.InitializeAsync(new MediaCaptureInitializationSettings
            {
                VideoDeviceId = device.Id, StreamingCaptureMode = StreamingCaptureMode.Video,
                SharingMode = MediaCaptureSharingMode.SharedReadOnly
            });
            ct.ThrowIfCancellationRequested();
            var source = capture.FrameSources.Values.FirstOrDefault(s => s.Info.SourceKind == MediaFrameSourceKind.Color)
                ?? throw new IOException("This webcam has no color preview.");
            player = new MediaPlayer { Source = MediaSource.CreateFromMediaFrameSource(source) };
            var element = new MediaPlayerElement { Height = 450 };
            element.SetMediaPlayer(player);
            var preview = new Grid();
            preview.Children.Add(element);
            var overlay = new Image { Height = 260, Source = selected!.Image, Opacity = .8 };
            preview.Children.Add(overlay);
            Body.Children.Add(preview);
            foreach (var card in cards.Where(c => Eligible(c.Garment)))
                Body.Children.Add(Button(NameOf(card), () => { selected = card; overlay.Source = card.Image; }));
            player.Play();
        });
    }
}
