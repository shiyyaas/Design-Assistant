using System.Collections.ObjectModel;
using System.Globalization;
using System.Text;
using Fashyy.Desktop.Core;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media.Imaging;
using Windows.Media.Core;
using Windows.Media.Playback;
using Windows.Storage;
using Windows.Storage.Pickers;
using Windows.Storage.Streams;
using WinRT.Interop;

namespace Fashyy.Desktop;

public sealed partial class MainWindow : Window
{
    private readonly ObservableCollection<GarmentCard> _all = new();
    private readonly ObservableCollection<GarmentCard> _visible = new();
    private GarmentCard? _selectedCard;
    private bool _loading;

    public MainWindow()
    {
        InitializeComponent();

        GarmentGrid.ItemsSource = _visible;
        ModeBox.ItemsSource = new[] { "flat", "worn_upper", "worn_lower", "worn_full" };
        ModeBox.SelectedIndex = 0;
        CategoryBox.ItemsSource = GarmentCategories.All;
        FilterCategoryBox.ItemsSource = new[] { "All" }.Concat(GarmentCategories.All).ToArray();
        FilterCategoryBox.SelectedIndex = 0;

        try
        {
            var settings = AppSettings.FromEnvironment();
            ApiUrlBox.Text = settings.ApiBaseUrl.ToString();
            TokenBox.Password = settings.ApiToken ?? TokenStore.Load() ?? string.Empty;
        }
        catch (Exception error)
        {
            ApiUrlBox.Text = AppSettings.DefaultApiUrl;
            StatusText.Text = error.Message;
        }

        _ = RefreshAsync();
    }

    private ApiClient CreateClient() =>
        new(AppSettings.FromValues(ApiUrlBox.Text, TokenBox.Password));

    private void SetBusy(bool busy)
    {
        BusyRing.IsActive = busy;
        BusyRing.Visibility = busy ? Visibility.Visible : Visibility.Collapsed;
        CheckButton.IsEnabled = !busy;
        RefreshButton.IsEnabled = !busy;
        AddButton.IsEnabled = !busy;
        RunwayButton.IsEnabled = !busy;
        SaveCategoryButton.IsEnabled = !busy;
        SaveAnchorsButton.IsEnabled = !busy;
        DeleteButton.IsEnabled = !busy;
    }

    private async Task RefreshAsync()
    {
        if (_loading)
        {
            return;
        }

        _loading = true;
        SetBusy(true);
        StatusText.Text = "Loading wardrobe...";
        try
        {
            using var client = CreateClient();
            var garments = await client.GetGarmentsAsync(limit: 200);

            _all.Clear();
            foreach (var garment in garments)
            {
                _all.Add(new GarmentCard(garment));
            }
            _selectedCard = null;
            DetailPanel.Visibility = Visibility.Collapsed;
            ApplyFilter();

            foreach (var card in _all)
            {
                try
                {
                    var bytes = await client.GetGarmentTextureAsync(card.Id);
                    card.Image = await ToBitmapAsync(bytes);
                }
                catch
                {
                    // A missing texture must not hide the rest of the wardrobe.
                }
            }

            ConnectionText.Text = "Connected";
            TokenStore.Save(TokenBox.Password);
            StatusText.Text = _all.Count == 1 ? "1 garment." : $"{_all.Count} garments.";
        }
        catch (Exception error)
        {
            ConnectionText.Text = "Connection failed";
            StatusText.Text = Describe(error);
        }
        finally
        {
            _loading = false;
            SetBusy(false);
        }
    }

    private void ApplyFilter()
    {
        if (_visible is null)
        {
            return;
        }

        var query = SearchBox.Text ?? string.Empty;
        var category = FilterCategoryBox.SelectedItem as string ?? "All";
        _visible.Clear();
        foreach (var card in _all)
        {
            if (card.Matches(query) &&
                (category == "All" || card.Garment.Category == category))
            {
                _visible.Add(card);
            }
        }

        EmptyText.Visibility = _visible.Count == 0 && !_loading
            ? Visibility.Visible
            : Visibility.Collapsed;
    }

    private async void CheckConnection_Click(object sender, RoutedEventArgs e)
    {
        SetBusy(true);
        ConnectionText.Text = "Checking...";
        try
        {
            using var client = CreateClient();
            var health = await client.GetHealthAsync();
            ConnectionText.Text = $"Connected · database {health.Db}";
            TokenStore.Save(TokenBox.Password);
            await RefreshAsync();
        }
        catch (Exception error)
        {
            ConnectionText.Text = "Connection failed";
            StatusText.Text = Describe(error);
        }
        finally
        {
            SetBusy(false);
        }
    }

    private async void AddGarment_Click(object sender, RoutedEventArgs e)
    {
        var picker = new FileOpenPicker
        {
            SuggestedStartLocation = PickerLocationId.PicturesLibrary,
        };
        picker.FileTypeFilter.Add(".jpg");
        picker.FileTypeFilter.Add(".jpeg");
        picker.FileTypeFilter.Add(".png");
        picker.FileTypeFilter.Add(".webp");
        InitializeWithWindow.Initialize(picker, WindowNative.GetWindowHandle(this));

        var file = await picker.PickSingleFileAsync();
        if (file is null)
        {
            return;
        }

        SetBusy(true);
        StatusText.Text = "Extracting garment...";
        try
        {
            using var client = CreateClient();
            using var stream = await file.OpenStreamForReadAsync();
            var mode = ModeBox.SelectedItem as string ?? "flat";
            var result = await client.UploadGarmentAsync(stream, file.Name, mode);
            StatusText.Text = result.SuggestedCategory is { } suggestion
                ? $"Added {result.Garment.Id}. Suggested category: {suggestion}."
                : $"Added {result.Garment.Id}.";
            TokenStore.Save(TokenBox.Password);
            await RefreshAsync();
        }
        catch (Exception error)
        {
            StatusText.Text = Describe(error);
        }
        finally
        {
            SetBusy(false);
        }
    }

    private async void Refresh_Click(object sender, RoutedEventArgs e) => await RefreshAsync();

    private async void Runway_Click(object sender, RoutedEventArgs e)
    {
        var picker = new FileOpenPicker
        {
            SuggestedStartLocation = PickerLocationId.VideosLibrary,
        };
        picker.FileTypeFilter.Add(".mp4");
        picker.FileTypeFilter.Add(".mov");
        picker.FileTypeFilter.Add(".m4v");
        InitializeWithWindow.Initialize(picker, WindowNative.GetWindowHandle(this));

        var file = await picker.PickSingleFileAsync();
        if (file is null)
        {
            return;
        }

        SetBusy(true);
        StatusText.Text = "Analysing the clip...";
        MediaPlayer? player = null;
        string? videoPath = null;
        try
        {
            using var client = CreateClient();
            using var stream = await file.OpenStreamForReadAsync();
            var result = await client.AnalyzeRunwayAsync(stream, file.Name);
            TokenStore.Save(TokenBox.Password);
            StatusText.Text = result.Status == "ok"
                ? "Runway analysis ready."
                : "The clip could not be assessed.";

            var panel = new StackPanel { Spacing = 8 };
            if (result.Id is not null)
            {
                try
                {
                    videoPath = Path.Combine(Path.GetTempPath(), $"fashyy-runway-{result.Id}.mp4");
                    await client.DownloadRunwayVideoAsync(result.Id, videoPath);
                    var storageFile = await StorageFile.GetFileFromPathAsync(videoPath);
                    player = new MediaPlayer();
                    var playerElement = new MediaPlayerElement
                    {
                        AreTransportControlsEnabled = true,
                        Height = 260,
                        Source = MediaSource.CreateFromStorageFile(storageFile),
                    };
                    playerElement.SetMediaPlayer(player);
                    panel.Children.Add(playerElement);
                }
                catch (Exception playbackError)
                {
                    panel.Children.Add(new TextBlock
                    {
                        Text = $"Playback unavailable: {playbackError.Message}",
                        TextWrapping = TextWrapping.Wrap,
                    });
                }
            }

            panel.Children.Add(new TextBlock
            {
                Text = DescribeRunway(result),
                TextWrapping = TextWrapping.Wrap,
            });

            if (result.Events is { Count: > 0 } events)
            {
                panel.Children.Add(new TextBlock { Text = "Timeline: click a moment to seek" });
                foreach (var item in events)
                {
                    var button = new Button
                    {
                        Content = $"{item.Metric.Replace('_', ' ')} · {item.Start:0.00}–{item.End:0.00} s · " +
                            $"{item.Direction}",
                        HorizontalAlignment = HorizontalAlignment.Stretch,
                        HorizontalContentAlignment = HorizontalAlignment.Left,
                    };
                    button.Click += (_, _) =>
                    {
                        if (player is not null)
                        {
                            player.PlaybackSession.Position = TimeSpan.FromSeconds(item.Start);
                            player.Play();
                        }
                    };
                    panel.Children.Add(button);
                }
            }

            var dialog = new ContentDialog
            {
                Title = "Runway",
                Content = new ScrollViewer { Content = panel, MaxHeight = 640 },
                CloseButtonText = "Close",
                DefaultButton = ContentDialogButton.Close,
                XamlRoot = Content.XamlRoot,
            };
            if (result.Id is not null)
            {
                dialog.PrimaryButtonText = "Delete analysis";
            }

            var choice = await dialog.ShowAsync();
            if (choice == ContentDialogResult.Primary && result.Id is not null)
            {
                using var deleteClient = CreateClient();
                await deleteClient.DeleteRunwayAsync(result.Id);
                StatusText.Text = "Analysis deleted.";
            }
        }
        catch (Exception error)
        {
            StatusText.Text = Describe(error);
        }
        finally
        {
            player?.Dispose();
            if (videoPath is not null)
            {
                try
                {
                    File.Delete(videoPath);
                }
                catch
                {
                    // The temporary clip can be cleaned up later.
                }
            }
            SetBusy(false);
        }
    }

    private static string DescribeRunway(RunwayAnalysis result)
    {
        var text = new StringBuilder();
        text.AppendLine(result.Message ??
            (result.Status == "ok" ? "The clip was assessed." : "The clip could not be assessed."));
        if (result.Status == "ok")
        {
            text.AppendLine(
                $"{result.Mode ?? "self"} · {result.Duration:0.0} s · {result.ValidFraction:P0} visible");
        }
        else if (result.Reason is { } reason)
        {
            text.AppendLine($"Reason: {reason.Replace('_', ' ')}");
        }

        if (result.Summary is { Count: > 0 } summary)
        {
            text.AppendLine();
            text.AppendLine("Summary");
            foreach (var (name, value) in summary)
            {
                text.AppendLine(
                    $"{name.Replace('_', ' ')}: mean {value.Mean:0.###}, spread {value.Spread:0.###}");
            }
        }

        text.AppendLine();
        if (result.Events is not { Count: > 0 } events)
        {
            text.AppendLine("Unseen: no moments crossed a threshold.");
            return text.ToString();
        }

        text.AppendLine("Flagged moments");
        foreach (var item in events)
        {
            text.AppendLine(
                $"- {item.Metric.Replace('_', ' ')} {item.Start:0.00}–{item.End:0.00} s · " +
                $"{item.Direction} · {item.Confidence:P0} confidence");
        }
        return text.ToString();
    }

    private void SearchBox_TextChanged(object sender, TextChangedEventArgs e) => ApplyFilter();

    private void FilterCategory_Changed(object sender, SelectionChangedEventArgs e) => ApplyFilter();

    private void GarmentGrid_ItemClick(object sender, ItemClickEventArgs e)
    {
        if (e.ClickedItem is GarmentCard card)
        {
            ShowDetail(card);
        }
    }

    private void ShowDetail(GarmentCard card)
    {
        _selectedCard = card;
        DetailPanel.Visibility = Visibility.Visible;
        DetailTitle.Text = card.Title;
        DetailId.Text = card.Id;
        DetailImage.Source = card.Image;
        CategoryBox.SelectedItem = GarmentCategories.All.Contains(card.Garment.Category)
            ? card.Garment.Category
            : "uncategorized";
        FillAnchors(card.Garment.Anchors);
        DetailStatus.Text = string.Empty;
    }

    private void FillAnchors(GarmentAnchors? anchors)
    {
        SetAnchor(AnchorShoulderLeftX, AnchorShoulderLeftY, anchors?.ShoulderLeft);
        SetAnchor(AnchorShoulderRightX, AnchorShoulderRightY, anchors?.ShoulderRight);
        SetAnchor(AnchorWaistLeftX, AnchorWaistLeftY, anchors?.WaistLeft);
        SetAnchor(AnchorWaistRightX, AnchorWaistRightY, anchors?.WaistRight);
        SetAnchor(AnchorHemLeftX, AnchorHemLeftY, anchors?.HemLeft);
        SetAnchor(AnchorHemRightX, AnchorHemRightY, anchors?.HemRight);
    }

    private static void SetAnchor(TextBox x, TextBox y, AnchorPoint? point)
    {
        x.Text = point is null ? string.Empty : Format(point.X);
        y.Text = point is null ? string.Empty : Format(point.Y);
    }

    private static string Format(double value) =>
        value.ToString("0.###", CultureInfo.InvariantCulture);

    private async void SaveCategory_Click(object sender, RoutedEventArgs e)
    {
        if (_selectedCard is null || CategoryBox.SelectedItem is not string category)
        {
            return;
        }

        SetBusy(true);
        try
        {
            using var client = CreateClient();
            var updated = await client.PatchGarmentAsync(_selectedCard.Id, category: category);
            _selectedCard.UpdateGarment(updated);
            ShowDetail(_selectedCard);
            DetailStatus.Text = "Category saved.";
            ApplyFilter();
        }
        catch (Exception error)
        {
            DetailStatus.Text = Describe(error);
        }
        finally
        {
            SetBusy(false);
        }
    }

    private async void SaveAnchors_Click(object sender, RoutedEventArgs e)
    {
        if (_selectedCard is null)
        {
            return;
        }

        GarmentAnchors anchors;
        try
        {
            anchors = ReadAnchors();
            if (anchors.ShoulderLeft is null &&
                anchors.ShoulderRight is null &&
                anchors.WaistLeft is null &&
                anchors.WaistRight is null &&
                anchors.HemLeft is null &&
                anchors.HemRight is null)
            {
                DetailStatus.Text = "Enter at least one anchor.";
                return;
            }
        }
        catch (FormatException error)
        {
            DetailStatus.Text = error.Message;
            return;
        }

        SetBusy(true);
        try
        {
            using var client = CreateClient();
            var updated = await client.PatchGarmentAsync(
                _selectedCard.Id,
                anchors: anchors,
                anchorsVerified: true);
            _selectedCard.UpdateGarment(updated);
            ShowDetail(_selectedCard);
            DetailStatus.Text = "Anchors saved and verified.";
            ApplyFilter();
        }
        catch (Exception error)
        {
            DetailStatus.Text = Describe(error);
        }
        finally
        {
            SetBusy(false);
        }
    }

    private GarmentAnchors ReadAnchors() =>
        new(
            ReadPoint(AnchorShoulderLeftX, AnchorShoulderLeftY, "Shoulder left"),
            ReadPoint(AnchorShoulderRightX, AnchorShoulderRightY, "Shoulder right"),
            ReadPoint(AnchorWaistLeftX, AnchorWaistLeftY, "Waist left"),
            ReadPoint(AnchorWaistRightX, AnchorWaistRightY, "Waist right"),
            ReadPoint(AnchorHemLeftX, AnchorHemLeftY, "Hem left"),
            ReadPoint(AnchorHemRightX, AnchorHemRightY, "Hem right"));

    private static AnchorPoint? ReadPoint(TextBox x, TextBox y, string label)
    {
        var xText = x.Text.Trim();
        var yText = y.Text.Trim();
        if (xText.Length == 0 && yText.Length == 0)
        {
            return null;
        }
        if (!double.TryParse(xText, NumberStyles.Float, CultureInfo.InvariantCulture, out var xValue) ||
            !double.TryParse(yText, NumberStyles.Float, CultureInfo.InvariantCulture, out var yValue))
        {
            throw new FormatException($"{label} needs both x and y numbers.");
        }
        if (xValue is < 0 or > 1 || yValue is < 0 or > 1)
        {
            throw new FormatException($"{label} must be between 0 and 1.");
        }
        return new AnchorPoint(xValue, yValue);
    }

    private async void DeleteGarment_Click(object sender, RoutedEventArgs e)
    {
        if (_selectedCard is null)
        {
            return;
        }

        var dialog = new ContentDialog
        {
            Title = "Delete garment?",
            Content = "The garment leaves the wardrobe immediately. This cannot be undone.",
            PrimaryButtonText = "Delete",
            CloseButtonText = "Cancel",
            DefaultButton = ContentDialogButton.Close,
            XamlRoot = Content.XamlRoot,
        };
        if (await dialog.ShowAsync() != ContentDialogResult.Primary)
        {
            return;
        }

        SetBusy(true);
        try
        {
            using var client = CreateClient();
            await client.DeleteGarmentAsync(_selectedCard.Id);
            var deleted = _selectedCard;
            _all.Remove(deleted);
            _visible.Remove(deleted);
            _selectedCard = null;
            DetailPanel.Visibility = Visibility.Collapsed;
            ApplyFilter();
            StatusText.Text = "Garment deleted.";
        }
        catch (Exception error)
        {
            StatusText.Text = Describe(error);
        }
        finally
        {
            SetBusy(false);
        }
    }

    private static async Task<BitmapImage> ToBitmapAsync(byte[] bytes)
    {
        using var stream = new InMemoryRandomAccessStream();
        using (var writer = new DataWriter(stream))
        {
            writer.WriteBytes(bytes);
            await writer.StoreAsync();
            await writer.FlushAsync();
            writer.DetachStream();
        }

        stream.Seek(0);
        var image = new BitmapImage();
        await image.SetSourceAsync(stream);
        return image;
    }

    private static string Describe(Exception error) =>
        error is ApiException api
            ? api.ServerMessage ?? api.Message
            : error.Message;
}
