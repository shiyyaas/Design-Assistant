using Fashyy.Desktop.Core;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Input;
using Windows.System;
using Windows.Storage;
using Windows.Storage.Pickers;
using WinRT.Interop;

namespace Fashyy.Desktop;

public sealed partial class MainWindow : Window
{
    private readonly string folder = Path.Combine(Environment.GetFolderPath(
        Environment.SpecialFolder.LocalApplicationData), "Fashyy");
    private string config => Path.Combine(folder, "mode");
    private string state = "";
    private string data = "";
    private ApiClient? api;
    private bool local => api == null;
    private bool compact;
    private string route = "";
    private CancellationTokenSource? operation;
    private readonly List<GarmentCard> cards = new();
    private readonly List<Look> looks = new();
    private GarmentCard? selected;
    private Action? goBack;
    private Action? cleanup;
    private readonly SolidColorBrush black = new(Microsoft.UI.Colors.Black);
    private readonly SolidColorBrush white = new(Microsoft.UI.Colors.White);
    private readonly SolidColorBrush border = new(Windows.UI.Color.FromArgb(255,229,229,229));

    public MainWindow()
    {
        InitializeComponent();
        Directory.CreateDirectory(folder);
        Root.RequestedTheme = ElementTheme.Light;
        Root.Loaded += (_, _) =>
        {
            state = File.Exists(config) ? File.ReadAllText(config) : "";
            if (state == "") Choose();
            else Activate(state);
        };
        Closed += (_, _) =>
        {
            operation?.Cancel();
            cleanup?.Invoke();
            api?.Dispose();
        };
        Key(VirtualKey.Escape, () => goBack?.Invoke());
        Key(VirtualKey.Number1, Clothes);
        Key(VirtualKey.Number2, Mirror);
        Key(VirtualKey.Number3, Runs);
        Key(VirtualKey.Number4, Settings);
    }

    private void Key(VirtualKey key, Action call)
    {
        var accelerator = new KeyboardAccelerator { Key = key,
            Modifiers = key == VirtualKey.Escape ? VirtualKeyModifiers.None : VirtualKeyModifiers.Control };
        accelerator.Invoked += (_, args) =>
        {
            if (key != VirtualKey.Escape && (Sidebar.Visibility != Visibility.Visible || operation != null)) return;
            call();
            args.Handled = true;
        };
        Root.KeyboardAccelerators.Add(accelerator);
    }

    private void Toggle_Click(object sender, RoutedEventArgs e)
    {
        compact = !compact;
        Sidebar.Width = compact ? 72 : 220;
        DrawNavigation();
    }

    private void DrawNavigation()
    {
        Navigation.Children.Clear();
        Bottom.Children.Clear();
        void Add(StackPanel panel, string label, string glyph, Action click)
        {
            var button = Button(label, click, route == label, true);
            var row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 12 };
            row.Children.Add(new FontIcon { Glyph = glyph, FontSize = 18 });
            if (!compact) row.Children.Add(Text(label, 14, true));
            button.Content = row;
            ToolTipService.SetToolTip(button, label);
            panel.Children.Add(button);
        }
        Add(Navigation, "Wardrobe", "\uE7BF", Clothes);
        Add(Navigation, "Mirror", "\uE722", Mirror);
        Add(Navigation, "Runway", "\uE768", Runs);
        if (!compact) Bottom.Children.Add(Text($"{cards.Count} PIECES · {(local ? "LOCAL" : "HOSTED")}", 12));
        Add(Bottom, "Settings", "\uE713", Settings);
    }

    private void Page(string title, Action? back = null, bool setup = false)
    {
        operation?.Cancel();
        operation = null;
        cleanup?.Invoke();
        cleanup = null;
        goBack = back;
        Notice.IsOpen = false;
        Body.Children.Clear();
        Scroll.ChangeView(null, 0, null);
        Caption.Text = title.ToUpperInvariant();
        route = title;
        Toggle.Visibility = Sidebar.Visibility = setup ? Visibility.Collapsed : Visibility.Visible;
        DrawNavigation();
        if (back != null) Body.Children.Add(Button("← Back", back));
        Body.Children.Add(Text(title.ToUpperInvariant(), 32, true));
    }

    private TextBlock Text(string value, double size = 14, bool bold = false) => new()
    {
        Text = value, FontSize = size, TextWrapping = TextWrapping.Wrap,
        FontWeight = bold ? Microsoft.UI.Text.FontWeights.Bold : Microsoft.UI.Text.FontWeights.Normal
    };

    private Button Button(string label, Action click, bool primary = false, bool cancel = false)
    {
        var button = new Button
        {
            Content = Text(label.ToUpperInvariant(), 12, true), MinHeight = 40,
            CornerRadius = new CornerRadius(8), Background = primary ? black : white,
            Foreground = primary ? white : black, BorderBrush = black, BorderThickness = new Thickness(1),
            HorizontalAlignment = HorizontalAlignment.Stretch
        };
        AutomationProperties.SetName(button, label);
        button.Click += (_, _) => { if (operation == null || cancel) click(); };
        return button;
    }

    private StackPanel Section(string title)
    {
        var panel = new StackPanel { Spacing = 12, Padding = new Thickness(16) };
        panel.Children.Add(Text(title.ToUpperInvariant(), 14, true));
        Body.Children.Add(new Border { BorderBrush = border, BorderThickness = new Thickness(1),
            CornerRadius = new CornerRadius(8), Child = panel });
        return panel;
    }

    private void Show(string message, bool error = false)
    {
        Notice.Message = message;
        Notice.Severity = error ? InfoBarSeverity.Error : InfoBarSeverity.Informational;
        Notice.IsOpen = true;
    }

    private async void Work(Func<CancellationToken, Task> action)
    {
        if (operation != null) return;
        using var job = new CancellationTokenSource();
        operation = job;
        Show("Working…");
        try
        {
            await action(job.Token);
            if (operation == job && Notice.Severity != InfoBarSeverity.Error) Notice.IsOpen = false;
        }
        catch (OperationCanceledException) when (job.IsCancellationRequested) { }
        catch (Exception error) { if (operation == job) Show(error.Message, true); }
        finally { if (operation == job) operation = null; }
    }

    private async void Confirm(string title, string message, Action action)
    {
        var dialog = new ContentDialog { XamlRoot = Root.XamlRoot, Title = title,
            Content = Text(message), PrimaryButtonText = "Confirm", CloseButtonText = "Cancel",
            DefaultButton = ContentDialogButton.Close };
        if (await dialog.ShowAsync() == ContentDialogResult.Primary) action();
    }

    private async Task<StorageFile?> Pick(bool video)
    {
        var picker = new FileOpenPicker { SuggestedStartLocation = video ? PickerLocationId.VideosLibrary : PickerLocationId.PicturesLibrary };
        foreach (var ext in video ? new[] { ".mp4", ".mov" } : new[] { ".jpg", ".jpeg", ".png", ".webp" })
            picker.FileTypeFilter.Add(ext);
        InitializeWithWindow.Initialize(picker, WindowNative.GetWindowHandle(this));
        return await picker.PickSingleFileAsync();
    }
}
