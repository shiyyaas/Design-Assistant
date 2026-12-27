using Fashyy.Desktop.Core;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Windows.Storage;

namespace Fashyy.Desktop;

public sealed partial class MainWindow
{
    private string query = "";
    private string category = "All";
    private string FileFor(string id, string extension)
    {
        if (string.IsNullOrWhiteSpace(id) || id.IndexOfAny(Path.GetInvalidFileNameChars()) >= 0)
            throw new IOException("Invalid record identifier.");
        return Path.Combine(data, id + extension);
    }
    private string NameOf(GarmentCard card) => File.Exists(FileFor(card.Id, ".name"))
        ? File.ReadAllText(FileFor(card.Id, ".name")) : card.Title;
    private static bool Eligible(Garment item) => item.AnchorsVerified && item.Category is "tops" or "outerwear";

    private async Task<Microsoft.UI.Xaml.Media.Imaging.BitmapImage> Picture(byte[] bytes)
    {
        using var stream = new Windows.Storage.Streams.InMemoryRandomAccessStream();
        using var writer = new Windows.Storage.Streams.DataWriter(stream);
        writer.WriteBytes(bytes);
        await writer.StoreAsync();
        writer.DetachStream();
        stream.Seek(0);
        var image = new Microsoft.UI.Xaml.Media.Imaging.BitmapImage { DecodePixelWidth = 720 };
        await image.SetSourceAsync(stream);
        return image;
    }

#if DEBUG
    private void SeedSamples()
    {
        var items = new[] {
            ("ivory", "Ivory Shirt", "tops"), ("blazer", "Black Blazer", "outerwear"),
            ("trousers", "Tailored Trousers", "bottoms"), ("tee", "White Tee", "tops"),
            ("sweater", "Tan Sweater", "tops"), ("loafers", "Loafers", "shoes"),
            ("jeans", "Dark Jeans", "bottoms"), ("sage", "Sage Top", "tops"), ("dress", "Black Dress", "dresses")
        };
        foreach (var (id, name, category) in items)
        {
            if (File.Exists(FileFor(id, ".garment"))) continue;
            File.Copy(Path.Combine(AppContext.BaseDirectory, "Assets", id + ".webp"), FileFor(id, ".photo"), true);
            File.WriteAllText(FileFor(id, ".name"), name);
            var anchors = new GarmentAnchors(new(.3,.2), new(.7,.2), new(.34,.55), new(.66,.55), new(.3,.87), new(.7,.87));
            SaveLocal(new Garment(id, category, "", anchors, id != "blazer"));
        }
        var look = new Look("casting", "Paris Casting", new List<LookItem> {
            new("ivory", "top", true, null), new("trousers", "bottom", false, null), new("loafers", "shoes", false, null)
        });
        if (!File.Exists(FileFor(look.Id, ".look")))
            File.WriteAllText(FileFor(look.Id, ".look"), System.Text.Json.JsonSerializer.Serialize(look));
    }
#endif

    private void Refresh()
    {
        Work(async ct =>
        {
            var items = new List<Garment>();
            var saved = new List<Look>();
            if (api == null)
            {
                foreach (var path in Directory.EnumerateFiles(data, "*.garment"))
                    items.Add(System.Text.Json.JsonSerializer.Deserialize<Garment>(File.ReadAllText(path))!);
                foreach (var path in Directory.EnumerateFiles(data, "*.look"))
                    saved.Add(System.Text.Json.JsonSerializer.Deserialize<Look>(File.ReadAllText(path))!);
            }
            else
            {
                while (true)
                {
                    var page = await api.GetGarmentsAsync(limit: 200, offset: items.Count, cancellationToken: ct);
                    items.AddRange(page);
                    if (page.Count < 200) break;
                }
                while (true)
                {
                    var page = await api.GetLooksAsync(saved.Count, ct);
                    saved.AddRange(page);
                    if (page.Count < 200) break;
                }
            }
            ct.ThrowIfCancellationRequested();
            cards.Clear();
            looks.Clear();
            looks.AddRange(saved);
            foreach (var item in items)
            {
                var card = new GarmentCard(item);
                try
                {
                    var bytes = api == null ? File.ReadAllBytes(FileFor(item.Id, ".photo"))
                        : await api.GetGarmentTextureAsync(item.Id, ct);
                    card.Image = await Picture(bytes);
                }
                catch (Exception) when (!ct.IsCancellationRequested) { }
                ct.ThrowIfCancellationRequested();
                cards.Add(card);
            }
            Clothes();
        });
    }

    private void Clothes() => Catalogue(false);
    private void Mirror() => Catalogue(true);

    private void Catalogue(bool mirror)
    {
        Page(mirror ? "Mirror" : "Wardrobe");
        var tabs = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
        tabs.Children.Add(Button(mirror ? "Camera setup" : "+ Add garment", mirror ? CameraSetup : Import, true));
        tabs.Children.Add(Button("Saved looks", SavedLooks));
        tabs.Children.Add(Button("Refresh", Refresh));
        Body.Children.Add(tabs);
        var search = new TextBox { PlaceholderText = "Search wardrobe", Text = query };
        var filter = new ComboBox { ItemsSource = new[] { "All", "Needs anchors", "tops", "bottoms", "outerwear", "dresses", "shoes", "other", "uncategorized" }, SelectedItem = category };
        Body.Children.Add(search);
        Body.Children.Add(filter);
        var grid = new GridView { IsItemClickEnabled = true, SelectionMode = ListViewSelectionMode.None };
        Body.Children.Add(grid);
        var empty = Text("");
        Body.Children.Add(empty);
        void Filter()
        {
            grid.Items.Clear();
            var visible = cards.Where(c => (category == "All" || category == c.Garment.Category ||
                category == "Needs anchors" && !c.Garment.AnchorsVerified) &&
                (c.Matches(query) || NameOf(c).Contains(query, StringComparison.OrdinalIgnoreCase)));
            if (mirror) visible = visible.OrderByDescending(c => Eligible(c.Garment));
            foreach (var card in visible)
            {
                var tile = new StackPanel { Width = 180, Spacing = 6, Tag = card };
                tile.Children.Add(new Image { Source = card.Image, Height = 190, Stretch = Stretch.Uniform });
                tile.Children.Add(Text(NameOf(card), 14, true));
                tile.Children.Add(Text(card.Image == null ? "Photo unavailable" : mirror && Eligible(card.Garment) ? "Ready to preview" : card.Subtitle, 12));
                AutomationProperties.SetName(tile, NameOf(card));
                grid.Items.Add(tile);
            }
            empty.Text = grid.Items.Count > 0 ? "" : cards.Count == 0 ? "Your wardrobe is empty. Add your first garment." : "No matching pieces. Clear your search or change filters.";
        }
        search.TextChanged += (_, _) => { query = search.Text; Filter(); };
        filter.SelectionChanged += (_, _) => { category = filter.SelectedItem as string ?? "All"; Filter(); };
        grid.ItemClick += (_, args) =>
        {
            selected = (GarmentCard)((StackPanel)args.ClickedItem).Tag;
            if (mirror && Eligible(selected.Garment)) CameraSetup();
            else Detail();
        };
        Filter();
    }

    private void Detail()
    {
        var card = selected!;
        Page("Garment detail", Clothes);
        var picture = new Image { Source = card.Image, Height = 360 };
        var editor = new StackPanel { Spacing = 12 };
        Body.Children.Add(Split(picture, editor));
        editor.Children.Add(Text(NameOf(card), 24, true));
        editor.Children.Add(Text(card.Garment.Category + " · " + card.Subtitle));
        editor.Children.Add(Button("Original", () => Work(async ct =>
        {
            picture.Source = await Picture(api == null ? File.ReadAllBytes(FileFor(card.Id, ".photo"))
                : await api.GetOriginalAsync(card.Id, ct));
        })));
        editor.Children.Add(Button("Cutout", () => picture.Source = card.Image));
        editor.Children.Add(Button("Edit garment", () => Edit(card, false), true));
        editor.Children.Add(Button("Edit anchors", () => Anchors(card)));
        editor.Children.Add(Button("Create 3D model", ModelSetup));
        if (Eligible(card.Garment)) editor.Children.Add(Button("Preview", CameraSetup));
        else editor.Children.Add(Text("Mirror requires a verified top or outerwear piece."));
        editor.Children.Add(Button("Delete garment", () => Confirm("Delete garment?", "Remove this photo and cutout? Saved looks will show a missing item.", () => Work(async ct =>
        {
            await Remove(card, ct);
            selected = null;
            Clothes();
        }))));
    }

    private async Task Remove(GarmentCard card, CancellationToken ct)
    {
        if (api != null) await api.DeleteGarmentAsync(card.Id, ct);
        else
        {
            File.Delete(FileFor(card.Id, ".garment"));
            File.Delete(FileFor(card.Id, ".photo"));
        }
        File.Delete(FileFor(card.Id, ".name"));
        cards.Remove(card);
    }

    private void Import()
    {
        Page("Add garment", Clothes);
        StorageFile? file = null;
        var preview = new Image { Height = 260 };
        var mode = new ComboBox { Header = "Capture mode", ItemsSource = new[] { "Flat-lay", "Worn upper body", "Worn lower body", "Dress" }, SelectedIndex = 0 };
        var next = Button("Continue", () =>
        {
            if (file == null) return;
            var capture = new[] { "flat", "worn_upper", "worn_lower", "worn_full" }[mode.SelectedIndex];
            Page("Preparing garment", Import);
            Body.Children.Add(new ProgressBar { IsIndeterminate = true });
            var cancel = Button("Cancel", Import, cancel: true);
            Body.Children.Add(cancel);
            Work(async ct =>
            {
                Garment item;
                if (api == null)
                {
                    var id = Guid.NewGuid().ToString("N");
                    File.Copy(file.Path, FileFor(id, ".photo"));
                    item = new Garment(id, "uncategorized", "", null, false);
                    SaveLocal(item);
                }
                else
                {
                    using var stream = await file.OpenStreamForReadAsync();
                    var result = await api.UploadGarmentAsync(stream, file.Name, capture, cancellationToken: ct);
                    item = result.Garment with { Category = result.SuggestedCategory ?? result.Garment.Category };
                }
                ct.ThrowIfCancellationRequested();
                selected = new GarmentCard(item) { Image = await Picture(api == null ? File.ReadAllBytes(file.Path) : await api.GetGarmentTextureAsync(item.Id, ct)) };
                cards.Insert(0, selected);
                Edit(selected, true);
            });
        }, true);
        next.IsEnabled = false;
        Body.Children.Add(Button("Browse files", () => Work(async ct =>
        {
            var pick = await Pick(false);
            if (pick == null) return;
            if (new FileInfo(pick.Path).Length > 20 * 1048576) throw new IOException("Choose a photo up to 20 MB.");
            preview.Source = await Picture(File.ReadAllBytes(pick.Path));
            file = pick;
            next.IsEnabled = true;
        })));
        Body.Children.Add(preview);
        Body.Children.Add(mode);
        Body.Children.Add(Text("Use even light and a plain background. Keep the whole garment in frame."));
        Body.Children.Add(next);
    }

    private void SaveLocal(Garment item) => File.WriteAllText(FileFor(item.Id, ".garment"), System.Text.Json.JsonSerializer.Serialize(item));

    private void Edit(GarmentCard card, bool review)
    {
        Page(review ? "Import review" : "Edit garment", Detail);
        var image = new Image { Source = card.Image, Height = 280 };
        var photo = new Border { Child = image, Background = white };
        Body.Children.Add(photo);
        var display = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
        display.Children.Add(Button("Original", () => Work(async ct =>
        {
            image.Source = await Picture(api == null ? File.ReadAllBytes(FileFor(card.Id, ".photo"))
                : await api.GetOriginalAsync(card.Id, ct));
        })));
        display.Children.Add(Button("Light", () => { photo.Background = white; image.Source = card.Image; }));
        display.Children.Add(Button("Dark", () => { photo.Background = black; image.Source = card.Image; }));
        Body.Children.Add(display);
        if (!review && local)
        {
            Body.Children.Add(Button("Replace photo", () => Confirm("Replace original?", "This will reset all six anchors.", () => Work(async ct =>
            {
                var replacement = await Pick(false);
                if (replacement == null) return;
                if (new FileInfo(replacement.Path).Length > 20 * 1048576) throw new IOException("Choose a photo up to 20 MB.");
                var source = await Picture(File.ReadAllBytes(replacement.Path));
                ct.ThrowIfCancellationRequested();
                var item = card.Garment with { Anchors = null, AnchorsVerified = false };
                SaveLocal(item);
                File.Copy(replacement.Path, FileFor(card.Id, ".photo"), true);
                card.UpdateGarment(item);
                card.Image = source;
                image.Source = source;
            }))));
        }
        var name = new TextBox { Header = "Garment name", Text = NameOf(card) };
        var options = local ? GarmentCategories.All.Append("shoes").ToArray() : GarmentCategories.All;
        var categoryBox = new ComboBox { Header = "Category", ItemsSource = options, SelectedItem = card.Garment.Category };
        Body.Children.Add(name);
        Body.Children.Add(categoryBox);
        Body.Children.Add(Button("Edit anchors", () => Anchors(card)));
        if (review) Body.Children.Add(Button("Retake / replace", () => Confirm("Discard import?", "Remove this garment and choose a new photo?", () => Work(async ct =>
        {
            await Remove(card, ct);
            selected = null;
            Import();
        }))));
        Body.Children.Add(Button(review ? "Save to wardrobe" : "Save changes", () => Work(async ct =>
        {
            if (string.IsNullOrWhiteSpace(name.Text)) throw new ArgumentException("Enter a garment name.");
            var item = card.Garment with { Category = (string)categoryBox.SelectedItem };
            if (api != null) item = await api.PatchGarmentAsync(item.Id, item.Category, cancellationToken: ct);
            else SaveLocal(item);
            File.WriteAllText(FileFor(item.Id, ".name"), name.Text.Trim());
            card.UpdateGarment(item);
            Detail();
        }), true));
    }

    private void Anchors(GarmentCard card)
    {
        Page("Anchor editor", Detail);
        var a = card.Garment.Anchors;
        var points = new[] { a?.ShoulderLeft, a?.ShoulderRight, a?.WaistLeft, a?.WaistRight, a?.HemLeft, a?.HemRight };
        var labels = new[] { "Left shoulder", "Right shoulder", "Left waist", "Right waist", "Left hem", "Right hem" };
        var inputs = new List<(NumberBox X, NumberBox Y)>();
        var canvas = new Canvas { Height = 350, Background = new SolidColorBrush(Microsoft.UI.Colors.WhiteSmoke) };
        var preview = new Image { Source = card.Image, Stretch = Stretch.Fill };
        canvas.Children.Add(preview);
        var markers = new List<Button>();
        Body.Children.Add(canvas);
        Body.Children.Add(Text("Drag a point or use the coordinate fields and arrow keys."));
        void Layout()
        {
            double width = card.Image?.PixelWidth ?? 1;
            double height = card.Image?.PixelHeight ?? 1;
            if (width <= 0 || height <= 0 || canvas.ActualWidth <= 0) return;
            var scale = Math.Min(canvas.ActualWidth / width, canvas.Height / height);
            preview.Width = width * scale;
            preview.Height = height * scale;
            var left = (canvas.ActualWidth - preview.Width) / 2;
            var top = (canvas.Height - preview.Height) / 2;
            Canvas.SetLeft(preview, left);
            Canvas.SetTop(preview, top);
            for (int i = 0; i < markers.Count; i++)
            {
                if (!double.IsFinite(inputs[i].X.Value) || !double.IsFinite(inputs[i].Y.Value)) continue;
                Canvas.SetLeft(markers[i], left + inputs[i].X.Value * preview.Width - 16);
                Canvas.SetTop(markers[i], top + inputs[i].Y.Value * preview.Height - 16);
            }
        }
        canvas.SizeChanged += (_, _) => Layout();
        for (int i = 0; i < points.Length; i++)
        {
            var pair = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 12 };
            var x = new NumberBox { Header = labels[i] + " X", Minimum = 0, Maximum = 1, SmallChange = .01, Value = points[i]?.X ?? (i % 2 == 0 ? .3 : .7) };
            var y = new NumberBox { Header = labels[i] + " Y", Minimum = 0, Maximum = 1, SmallChange = .01, Value = points[i]?.Y ?? (.2 + (i / 2) * .35) };
            pair.Children.Add(x);
            pair.Children.Add(y);
            inputs.Add((x,y));
            x.ValueChanged += (_, _) => Layout();
            y.ValueChanged += (_, _) => Layout();
            var marker = new Button { Width = 32, Height = 32, CornerRadius = new CornerRadius(16),
                Background = black, BorderBrush = white, BorderThickness = new Thickness(2) };
            AutomationProperties.SetName(marker, labels[i]);
            marker.Click += (_, _) => x.Focus(FocusState.Programmatic);
            marker.AddHandler(UIElement.PointerPressedEvent, new Microsoft.UI.Xaml.Input.PointerEventHandler((_, e) =>
            {
                marker.CapturePointer(e.Pointer);
            }), true);
            marker.PointerMoved += (_, e) =>
            {
                var point = e.GetCurrentPoint(canvas);
                if (!point.IsInContact || preview.Width <= 0 || preview.Height <= 0) return;
                x.Value = Math.Clamp((point.Position.X - Canvas.GetLeft(preview))/preview.Width, 0, 1);
                y.Value = Math.Clamp((point.Position.Y - Canvas.GetTop(preview))/preview.Height, 0, 1);
            };
            markers.Add(marker);
            canvas.Children.Add(marker);
            Body.Children.Add(pair);
        }
        Body.Children.Add(Button("Reset", () =>
        {
            for (int i = 0; i < inputs.Count; i++)
            {
                inputs[i].X.Value = i % 2 == 0 ? .3 : .7;
                inputs[i].Y.Value = .2 + (i / 2) * .35;
            }
        }));
        Body.Children.Add(Button("Save anchors", () => Work(async ct =>
        {
            var p = inputs.Select(v => new AnchorPoint(v.X.Value,v.Y.Value)).ToArray();
            if (p.Any(v => !double.IsFinite(v.X) || !double.IsFinite(v.Y))) throw new ArgumentException("Enter all six points.");
            var anchors = new GarmentAnchors(p[0],p[1],p[2],p[3],p[4],p[5]);
            var item = card.Garment with { Anchors = anchors, AnchorsVerified = true };
            if (api != null) item = await api.PatchGarmentAsync(card.Id, anchors: anchors, anchorsVerified: true, cancellationToken: ct);
            else SaveLocal(item);
            card.UpdateGarment(item);
            Detail();
        }), true));
    }
}
