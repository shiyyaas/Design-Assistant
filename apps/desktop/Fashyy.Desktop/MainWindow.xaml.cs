using Fashyy.Desktop.Core;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media.Animation;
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
    private readonly FontFamily inter = new("ms-appx:///Assets/inter.ttf#Inter");
    private readonly FontFamily mono = new("ms-appx:///Assets/mono.ttf#JetBrains Mono");
    private readonly SolidColorBrush black = new(Microsoft.UI.Colors.Black);
    private readonly SolidColorBrush white = new(Microsoft.UI.Colors.White);
    private readonly SolidColorBrush border = new(Windows.UI.Color.FromArgb(255,229,229,229));
    private readonly SolidColorBrush panelSurface = new(Windows.UI.Color.FromArgb(255,247,247,247));
    private bool started;
    private bool closing;

    public MainWindow()
    {
        InitializeComponent();
        AppWindow.SetIcon(Path.Combine(AppContext.BaseDirectory, "Assets", "Fashyy.ico"));
        Directory.CreateDirectory(folder);
        Root.RequestedTheme = Enum.TryParse<ElementTheme>(File.Exists(Path.Combine(folder, "theme"))
            ? File.ReadAllText(Path.Combine(folder, "theme")) : "Default", out var theme) ? theme : ElementTheme.Default;
        Root.ActualThemeChanged += (_, _) => UpdatePalette();
        UpdatePalette();
        Root.SizeChanged += (_, e) =>
        {
            Sidebar.Width = compact || e.NewSize.Width < 850 ? 72 : 220;
            DrawNavigation();
        };
        Root.Loaded += async (_, _) =>
        {
            if (started) return;
            started = true;
            if (new Windows.UI.ViewManagement.UISettings().AnimationsEnabled)
            {
                await FadeBrand(1, 280);
                await Task.Delay(340);
                await FadeBrand(0, 260);
            }
            if (closing) return;
            Startup.Visibility = Visibility.Collapsed;
            state = File.Exists(config) ? File.ReadAllText(config) : "";
            if (state == "") Choose();
            else Activate(state);
        };
        Closed += (_, _) =>
        {
            closing = true;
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

    private Task FadeBrand(double target, int milliseconds)
    {
        var completion = new TaskCompletionSource<bool>();
        var animation = new DoubleAnimation
        {
            From = SplashBrand.Opacity, To = target, Duration = new Duration(TimeSpan.FromMilliseconds(milliseconds)),
            EnableDependentAnimation = true
        };
        Storyboard.SetTarget(animation, SplashBrand);
        Storyboard.SetTargetProperty(animation, "Opacity");
        var story = new Storyboard();
        story.Children.Add(animation);
        story.Completed += (_, _) =>
        {
            story.Stop();
            SplashBrand.Opacity = target;
            completion.TrySetResult(true);
        };
        story.Begin();
        return completion.Task;
    }

    private void UpdatePalette()
    {
        var dark = Root.ActualTheme == ElementTheme.Dark;
        border.Color = dark ? Windows.UI.Color.FromArgb(255,68,68,75)
            : Windows.UI.Color.FromArgb(255,220,220,224);
        panelSurface.Color = dark ? Windows.UI.Color.FromArgb(255,32,32,36)
            : Windows.UI.Color.FromArgb(255,247,247,248);
    }

    // Related actions share a horizontal strip. Narrow windows can scroll the strip
    // instead of clipping controls; groups of more than three start a new strip.
    private void AddAction(Panel target, Button button)
    {
        if (target is StackPanel { Orientation: Orientation.Horizontal })
        {
            target.Children.Add(button);
            return;
        }
        StackPanel row;
        if (target.Children.Count > 0 && target.Children[target.Children.Count - 1] is ScrollViewer { Tag: "action-strip", Content: StackPanel existing }
            && existing.Children.Count < 3)
            row = existing;
        else
        {
            row = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
            target.Children.Add(new ScrollViewer
            {
                Tag = "action-strip", Content = row, HorizontalScrollMode = ScrollMode.Enabled,
                HorizontalScrollBarVisibility = ScrollBarVisibility.Auto,
                VerticalScrollMode = ScrollMode.Disabled, VerticalScrollBarVisibility = ScrollBarVisibility.Disabled
            });
        }
        button.HorizontalAlignment = HorizontalAlignment.Left;
        row.Children.Add(button);
    }

    private void Key(VirtualKey key, Action call)
    {
        var accelerator = new KeyboardAccelerator { Key = key,
            Modifiers = key == VirtualKey.Escape ? VirtualKeyModifiers.None : VirtualKeyModifiers.Control };
        accelerator.Invoked += (_, args) =>
        {
            if (Startup.Visibility == Visibility.Visible) return;
            if (key != VirtualKey.Escape && (Sidebar.Visibility != Visibility.Visible || operation != null)) return;
            call();
            args.Handled = true;
        };
        Root.KeyboardAccelerators.Add(accelerator);
    }

    private void Toggle_Click(object sender, RoutedEventArgs e)
    {
        compact = !compact;
        Sidebar.Width = compact || Root.ActualWidth < 850 ? 72 : 220;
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
            if (Sidebar.Width > 72) row.Children.Add(Text(label, 14, true));
            button.Content = row;
            ToolTipService.SetToolTip(button, label);
            panel.Children.Add(button);
        }
        Add(Navigation, "Wardrobe", "\uE7BF", Clothes);
        Add(Navigation, "Mirror", "\uE722", Mirror);
        Add(Navigation, "Runway", "\uE768", Runs);
        if (Sidebar.Width > 72) Bottom.Children.Add(Text($"{cards.Count} PIECES · {(local ? "LOCAL" : "HOSTED")}", 12));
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
        var heading = Text(title.ToUpperInvariant(), Root.ActualWidth < 900 ? 28 : 40, true);
        Body.Children.Add(heading);
    }

    private TextBlock Text(string value, double size = 14, bool bold = false) => new()
    {
        Text = value, FontFamily = size == 12 && !bold ? mono : inter, FontSize = size, TextWrapping = TextWrapping.Wrap,
        FontWeight = bold ? Microsoft.UI.Text.FontWeights.Bold : Microsoft.UI.Text.FontWeights.Normal
    };

    private Button Button(string label, Action click, bool primary = false, bool cancel = false)
    {
        var button = new Button
        {
            Content = label.ToUpperInvariant(), MinHeight = 44,
            FontFamily = inter, FontSize = 12, FontWeight = Microsoft.UI.Text.FontWeights.Bold,
            CornerRadius = new CornerRadius(8), Padding = new Thickness(14, 8, 14, 8),
            HorizontalAlignment = HorizontalAlignment.Stretch
        };
        if (primary) button.Style = (Style)Application.Current.Resources["AccentButtonStyle"];
        AutomationProperties.SetName(button, label);
        button.Click += (_, _) => { if (operation == null || cancel) click(); };
        return button;
    }

    private Grid Split(FrameworkElement left, FrameworkElement right)
    {
        var grid = new Grid { ColumnSpacing = 24, RowSpacing = 16 };
        grid.ColumnDefinitions.Add(new ColumnDefinition());
        grid.ColumnDefinitions.Add(new ColumnDefinition());
        grid.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
        grid.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
        grid.Children.Add(left);
        grid.Children.Add(right);
        grid.SizeChanged += (_, args) =>
        {
            bool wide = args.NewSize.Width >= 740;
            grid.ColumnDefinitions[1].Width = new GridLength(wide ? 1 : 0, GridUnitType.Star);
            Grid.SetColumn(right, wide ? 1 : 0);
            Grid.SetRow(right, wide ? 0 : 1);
        };
        Grid.SetColumn(right, 1);
        return grid;
    }

    private StackPanel Section(string title, StackPanel? target = null)
    {
        var panel = new StackPanel { Spacing = 12, Padding = new Thickness(16) };
        panel.Children.Add(Text(title.ToUpperInvariant(), 14, true));
        (target ?? Body).Children.Add(new Border { BorderBrush = border, BorderThickness = new Thickness(1),
            CornerRadius = new CornerRadius(8), Background = panelSurface, Child = panel });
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
