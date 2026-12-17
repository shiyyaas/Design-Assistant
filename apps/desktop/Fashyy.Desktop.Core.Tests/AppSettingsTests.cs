using System.Net;
using System.Text;
using Fashyy.Desktop.Core;
using Xunit;

namespace Fashyy.Desktop.Core.Tests;

public sealed class AppSettingsTests
{
    [Fact]
    public void Uses_loopback_default_when_url_is_missing()
    {
        var settings = AppSettings.FromValues(null, null);

        Assert.Equal("http://127.0.0.1:8000/", settings.ApiBaseUrl.ToString());
        Assert.Null(settings.ApiToken);
        Assert.False(settings.HasToken);
    }

    [Theory]
    [InlineData("http://localhost:8000")]
    [InlineData("https://example.test/api")]
    public void Accepts_absolute_http_urls(string url)
    {
        var settings = AppSettings.FromValues(url, "  token  ");

        Assert.Equal(url.TrimEnd('/') + "/", settings.ApiBaseUrl.ToString());
        Assert.Equal("token", settings.ApiToken);
        Assert.True(settings.HasToken);
    }

    [Theory]
    [InlineData("ftp://example.test")]
    [InlineData("not-a-url")]
    [InlineData("/relative")]
    public void Rejects_non_http_urls(string url)
    {
        Assert.Throws<ArgumentException>(() => AppSettings.FromValues(url, null));
    }

    [Fact]
    public void Rejects_plain_http_for_remote_hosts()
    {
        Assert.Throws<ArgumentException>(() =>
            AppSettings.FromValues("http://example.test", null));
    }
}

public sealed class ApiClientTests
{
    [Fact]
    public async Task Sends_bearer_token_and_parses_health()
    {
        var handler = new StubHandler(request =>
        {
            Assert.Equal("Bearer", request.Headers.Authorization?.Scheme);
            Assert.Equal("secret", request.Headers.Authorization?.Parameter);
            Assert.Equal("http://localhost:8000/healthz", request.RequestUri?.ToString());
            return Json(HttpStatusCode.OK, """{"status":"ok","db":"ok"}""");
        });

        using var http = new HttpClient(handler);
        using var client = new ApiClient(
            AppSettings.FromValues("http://localhost:8000", "secret"),
            http);

        var health = await client.GetHealthAsync();

        Assert.Equal("ok", health.Status);
        Assert.Equal("ok", health.Db);
    }

    [Fact]
    public async Task Surfaces_error_response_body()
    {
        var handler = new StubHandler(_ =>
            Json(HttpStatusCode.Unauthorized, """{"error":{"code":"unauthorized","message":"Token required"}}"""));

        using var http = new HttpClient(handler);
        using var client = new ApiClient(AppSettings.FromValues("http://localhost:8000", null), http);

        var error = await Assert.ThrowsAsync<ApiException>(() => client.GetHealthAsync());

        Assert.Equal(HttpStatusCode.Unauthorized, error.StatusCode);
        Assert.Contains("Token required", error.Message);
    }

    private static HttpResponseMessage Json(HttpStatusCode status, string body) =>
        new(status)
        {
            Content = new StringContent(body, Encoding.UTF8, "application/json"),
        };

    private sealed class StubHandler : HttpMessageHandler
    {
        private readonly Func<HttpRequestMessage, HttpResponseMessage> _respond;

        public StubHandler(Func<HttpRequestMessage, HttpResponseMessage> respond)
        {
            _respond = respond;
        }

        protected override Task<HttpResponseMessage> SendAsync(
            HttpRequestMessage request,
            CancellationToken cancellationToken) =>
            Task.FromResult(_respond(request));
    }
}
