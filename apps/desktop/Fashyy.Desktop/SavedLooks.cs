using Fashyy.Desktop.Core;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Windows.Storage;

namespace Fashyy.Desktop;

public sealed partial class MainWindow
{
    private void SavedLooks()
    {
        Page("Saved looks", Clothes);
        if (looks.Count == 0) Body.Children.Add(Text("No saved looks yet. Create a look on Android."));
        foreach (var look in looks)
        {
            var block = Section(look.Name);
            var missing = look.Items.Count(p => cards.All(c => c.Id != p.GarmentId));
            block.Children.Add(Text($"{look.Items.Count} pieces · " + (missing == 0 ? "Ready" : $"{missing} missing")));
            block.Children.Add(Button(missing == 0 ? "Inspect" : "Resolve", () => Inspect(look), missing != 0));
        }
    }

    private void Inspect(Look look)
    {
        Page(look.Name, SavedLooks);
        var live = cards.Select(c => c.Id).ToHashSet();
        var missing = look.Items.Where(p => !live.Contains(p.GarmentId)).ToList();
        var items = look.Items.ToList();
        if (missing.Count > 0) Body.Children.Add(Text("Replace or remove missing pieces. Other garments will stay in the look."));
        foreach (var piece in look.Items)
        {
            var panel = Section(piece.Slot);
            var existing = cards.FirstOrDefault(c => c.Id == piece.GarmentId);
            if (existing != null)
            {
                panel.Children.Add(new Image { Source = existing.Image, Height = 160 });
                panel.Children.Add(Text(NameOf(existing)));
                continue;
            }
            panel.Children.Add(Text("Missing garment"));
            var candidates = cards.Where(c => look.Items.All(p => p.GarmentId != c.Id)).ToList();
            var choices = new ComboBox { PlaceholderText = "Replace piece" };
            foreach (var card in candidates) choices.Items.Add(NameOf(card));
            choices.SelectionChanged += (_, _) =>
            {
                var replacement = candidates[choices.SelectedIndex];
                if (items.Any(p => p.GarmentId == replacement.Id))
                {
                    Show("Choose a distinct garment for each slot.", true);
                    return;
                }
                items.RemoveAll(p => p.Slot == piece.Slot && !look.Items.Contains(p));
                items.Remove(piece);
                items.Add(piece with { GarmentId = replacement.Id });
            };
            panel.Children.Add(choices);
            panel.Children.Add(Button("Remove", () =>
            {
                items.RemoveAll(p => p == piece || p.Slot == piece.Slot && !look.Items.Contains(p));
                panel.Visibility = Visibility.Collapsed;
            }));
        }
        if (missing.Count > 0)
        {
            Body.Children.Add(Button("Remove all missing items", () => SaveRepair(look, look.Items.Except(missing).ToList())));
            Body.Children.Add(Button("Save repair", () => SaveRepair(look, items), true));
        }
    }

    private void SaveRepair(Look look, List<LookItem> items)
    {
        if (items.Any(item => cards.All(c => c.Id != item.GarmentId)))
        {
            Show("Resolve every missing piece before saving.", true);
            return;
        }
        Confirm("Save changes?", "Update this saved look?", () => Work(async ct =>
        {
            var next = look with { Items = items };
            if (api != null) next = await api.SaveLookAsync(next, ct);
            else File.WriteAllText(FileFor(look.Id, ".look"), System.Text.Json.JsonSerializer.Serialize(next));
            looks[looks.IndexOf(look)] = next;
            SavedLooks();
        }));
    }
}
