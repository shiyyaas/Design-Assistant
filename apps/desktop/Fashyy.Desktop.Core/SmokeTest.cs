namespace Fashyy.Desktop.Core;

public static class SmokeTest
{
    public static async Task<int> RunAsync(
        string[] args,
        TextWriter output,
        CancellationToken cancellationToken = default)
    {
        try
        {
            var settings = AppSettings.FromEnvironment();
            output.WriteLine($"API base URL: {settings.ApiBaseUrl}");
            output.WriteLine($"Bearer token: {(settings.HasToken ? "configured" : "not set")}");

            using var client = new ApiClient(settings);
            if (args.Contains("--check-api", StringComparer.OrdinalIgnoreCase))
            {
                var health = await client
                    .GetHealthAsync(cancellationToken)
                    .ConfigureAwait(false);
                output.WriteLine($"Health: {health.Status}; database: {health.Db}");
            }
            else
            {
                output.WriteLine("Configuration valid. Pass --check-api to probe the service.");
            }

            return 0;
        }
        catch (Exception error)
        {
            output.WriteLine($"Smoke test failed: {error.Message}");
            return 1;
        }
    }
}
