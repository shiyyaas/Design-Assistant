namespace Fashyy.Desktop.Core;

public sealed record AppSettings(Uri ApiBaseUrl, string? ApiToken)
{
    public const string ApiUrlVariable = "FASHYY_API_BASE_URL";
    public const string TokenVariable = "FASHYY_API_TOKEN";
    public const string DefaultApiUrl = "http://127.0.0.1:8000";

    public bool HasToken => ApiToken is not null;

    public static AppSettings FromEnvironment() =>
        FromValues(
            Environment.GetEnvironmentVariable(ApiUrlVariable),
            Environment.GetEnvironmentVariable(TokenVariable));

    public static AppSettings FromValues(string? apiUrl, string? apiToken)
    {
        var value = string.IsNullOrWhiteSpace(apiUrl) ? DefaultApiUrl : apiUrl.Trim();
        if (!Uri.TryCreate(value, UriKind.Absolute, out var uri) ||
            (uri.Scheme != Uri.UriSchemeHttp && uri.Scheme != Uri.UriSchemeHttps))
        {
            throw new ArgumentException(
                $"{ApiUrlVariable} must be an absolute http or https URL.",
                nameof(apiUrl));
        }

        if (uri.Scheme == Uri.UriSchemeHttp && !uri.IsLoopback)
        {
            throw new ArgumentException(
                $"{ApiUrlVariable} must use HTTPS unless it points at this machine.",
                nameof(apiUrl));
        }

        var normalized = new Uri(uri.ToString().TrimEnd('/') + "/", UriKind.Absolute);
        var token = string.IsNullOrWhiteSpace(apiToken) ? null : apiToken.Trim();
        return new AppSettings(normalized, token);
    }
}
