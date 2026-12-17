using Fashyy.Desktop.Core;
using Microsoft.UI.Xaml;

namespace Fashyy.Desktop;

public sealed partial class MainWindow : Window
{
    public MainWindow()
    {
        InitializeComponent();

        try
        {
            var settings = AppSettings.FromEnvironment();
            ApiUrlBox.Text = settings.ApiBaseUrl.ToString();
            TokenBox.Password = settings.ApiToken ?? string.Empty;
        }
        catch (Exception error)
        {
            ApiUrlBox.Text = AppSettings.DefaultApiUrl;
            StatusText.Text = error.Message;
        }
    }

    private async void CheckConnection_Click(object sender, RoutedEventArgs e)
    {
        CheckButton.IsEnabled = false;
        StatusText.Text = "Checking...";

        try
        {
            var settings = AppSettings.FromValues(ApiUrlBox.Text, TokenBox.Password);
            using var client = new ApiClient(settings);
            var health = await client.GetHealthAsync();
            StatusText.Text = $"Connected. Database: {health.Db}";
        }
        catch (Exception error)
        {
            StatusText.Text = error.Message;
        }
        finally
        {
            CheckButton.IsEnabled = true;
        }
    }
}
