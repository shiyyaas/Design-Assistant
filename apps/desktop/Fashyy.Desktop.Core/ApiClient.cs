using System.Net;
using System.Net.Http.Headers;
using System.Net.Http.Json;

namespace Fashyy.Desktop.Core;

public sealed class ApiClient : IDisposable
{
    private readonly HttpClient _http;

    public ApiClient(AppSettings settings, HttpClient? httpClient = null)
    {
        Settings = settings;
        _http = httpClient ?? new HttpClient { Timeout = TimeSpan.FromSeconds(15) };
        _http.BaseAddress = settings.ApiBaseUrl;
        if (settings.ApiToken is { } token)
        {
            _http.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", token);
        }
    }

    public AppSettings Settings { get; }

    public async Task<HealthResponse> GetHealthAsync(CancellationToken cancellationToken = default)
    {
        using var response = await _http
            .GetAsync("healthz", cancellationToken)
            .ConfigureAwait(false);

        if (!response.IsSuccessStatusCode)
        {
            var body = await response.Content
                .ReadAsStringAsync(cancellationToken)
                .ConfigureAwait(false);
            throw new ApiException(response.StatusCode, body);
        }

        var health = await response.Content
            .ReadFromJsonAsync<HealthResponse>(cancellationToken: cancellationToken)
            .ConfigureAwait(false);

        return health ?? throw new ApiException(response.StatusCode, "The health response was empty.");
    }

    public void Dispose() => _http.Dispose();
}

public sealed record HealthResponse(string Status, string Db);

public sealed class ApiException : Exception
{
    public ApiException(HttpStatusCode statusCode, string message)
        : base($"API returned {(int)statusCode} {statusCode}: {message}")
    {
        StatusCode = statusCode;
    }

    public HttpStatusCode StatusCode { get; }
}
