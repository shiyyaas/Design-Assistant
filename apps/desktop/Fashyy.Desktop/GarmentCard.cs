using System.ComponentModel;
using Fashyy.Desktop.Core;
using Microsoft.UI.Xaml.Media.Imaging;

namespace Fashyy.Desktop;

public sealed class GarmentCard : INotifyPropertyChanged
{
    private BitmapImage? _image;
    private Garment _garment;

    public GarmentCard(Garment garment)
    {
        _garment = garment;
    }

    public Garment Garment => _garment;

    public string Id => _garment.Id;

    public string Title => _garment.Category.Replace('_', ' ');

    public string Subtitle =>
        _garment.AnchorsVerified ? "Anchors verified" : "Needs anchors";

    public void UpdateGarment(Garment garment)
    {
        _garment = garment;
        PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(nameof(Garment)));
        PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(nameof(Id)));
        PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(nameof(Title)));
        PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(nameof(Subtitle)));
    }

    public BitmapImage? Image
    {
        get => _image;
        set
        {
            _image = value;
            PropertyChanged?.Invoke(this, new PropertyChangedEventArgs(nameof(Image)));
        }
    }

    public bool Matches(string query)
    {
        if (string.IsNullOrWhiteSpace(query))
        {
            return true;
        }
        return _garment.Category.Contains(query, StringComparison.OrdinalIgnoreCase)
            || _garment.Id.Contains(query, StringComparison.OrdinalIgnoreCase);
    }

    public event PropertyChangedEventHandler? PropertyChanged;
}
