using System.Net;
using System.Text;
using Fashyy.Desktop.Core;
using Xunit;

namespace Fashyy.Desktop.Core.Tests;

public sealed class WardrobeApiTests
{
    [Fact]
    public async Task Lists_garments_with_query_and_anchor_names()
    {
        var handler = new StubHandler(request =>
        {
            Assert.Equal("http://localhost:8000/garments?limit=50&offset=0&category=tops&needs_anchors=true",
                request.RequestUri?.ToString());
            return Json(HttpStatusCode.OK, """
                [{
                  "id":"g1",
                  "category":"tops",
                  "texture_path":"/garments/g1/texture",
                  "anchors":{"shoulder_left":{"x":0.3,"y":0.2}},
                  "anchors_verified":true
                }]
                """);
        });

        using var http = new HttpClient(handler);
        using var client = new ApiClient(
            AppSettings.FromValues("http://localhost:8000", null),
            http);

        var garments = await client.GetGarmentsAsync("tops", needsAnchors: true);

        var garment = Assert.Single(garments);
        Assert.Equal("g1", garment.Id);
        Assert.True(garment.AnchorsVerified);
        Assert.Equal(0.3, garment.Anchors?.ShoulderLeft?.X);
        Assert.Equal(0.2, garment.Anchors?.ShoulderLeft?.Y);
        Assert.Null(garment.Anchors?.WaistLeft);
    }

    [Fact]
    public async Task Uploads_a_garment_as_multipart()
    {
        var handler = new StubHandler(request =>
        {
            Assert.Equal(HttpMethod.Post, request.Method);
            Assert.Equal("http://localhost:8000/garments", request.RequestUri?.ToString());
            var body = request.Content!.ReadAsStringAsync().GetAwaiter().GetResult();
            Assert.Contains("name=file", body);
            Assert.Contains("filename=x.jpg", body);
            Assert.Contains("name=mode", body);
            Assert.Contains("flat", body);
            return Json(HttpStatusCode.Created, """
                {
                  "garment":{
                    "id":"g2",
                    "category":"tops",
                    "texture_path":"/garments/g2/texture",
                    "anchors":null,
                    "anchors_verified":false
                  },
                  "flags":["touches_edge"],
                  "removed_skin_fraction":0.1,
                  "suggested_category":"tops",
                  "suggested_confidence":0.8
                }
                """);
        });

        using var http = new HttpClient(handler);
        using var client = new ApiClient(
            AppSettings.FromValues("http://localhost:8000", "secret"),
            http);
        using var stream = new MemoryStream(new byte[] { 1, 2, 3 });

        var result = await client.UploadGarmentAsync(stream, "x.jpg", "flat");

        Assert.Equal("g2", result.Garment.Id);
        Assert.Equal("tops", result.SuggestedCategory);
        Assert.Equal(0.8, result.SuggestedConfidence);
    }

    [Fact]
    public async Task Patches_category_and_anchors()
    {
        var handler = new StubHandler(request =>
        {
            Assert.Equal(HttpMethod.Patch, request.Method);
            Assert.Equal("http://localhost:8000/garments/g1", request.RequestUri?.ToString());
            var body = request.Content!.ReadAsStringAsync().GetAwaiter().GetResult();
            Assert.Contains("\"category\":\"dresses\"", body);
            Assert.Contains("\"shoulder_left\"", body);
            Assert.Contains("\"anchors_verified\":true", body);
            return Json(HttpStatusCode.OK, """
                {
                  "id":"g1",
                  "category":"dresses",
                  "texture_path":"/garments/g1/texture",
                  "anchors":{"shoulder_left":{"x":0.1,"y":0.2}},
                  "anchors_verified":true
                }
                """);
        });

        using var http = new HttpClient(handler);
        using var client = new ApiClient(
            AppSettings.FromValues("http://localhost:8000", null),
            http);

        var updated = await client.PatchGarmentAsync(
            "g1",
            category: "dresses",
            anchors: new GarmentAnchors(
                new AnchorPoint(0.1, 0.2),
                null,
                null,
                null,
                null,
                null),
            anchorsVerified: true);

        Assert.Equal("dresses", updated.Category);
        Assert.True(updated.AnchorsVerified);
    }

    [Fact]
    public async Task Downloads_texture_bytes()
    {
        var handler = new StubHandler(request =>
        {
            Assert.Equal("http://localhost:8000/garments/g1/texture", request.RequestUri?.ToString());
            return new HttpResponseMessage(HttpStatusCode.OK)
            {
                Content = new ByteArrayContent(new byte[] { 9, 8, 7 }),
            };
        });

        using var http = new HttpClient(handler);
        using var client = new ApiClient(
            AppSettings.FromValues("http://localhost:8000", null),
            http);

        var bytes = await client.GetGarmentTextureAsync("g1");

        Assert.Equal(new byte[] { 9, 8, 7 }, bytes);
    }

    [Fact]
    public async Task Deletes_a_garment()
    {
        var handler = new StubHandler(request =>
        {
            Assert.Equal(HttpMethod.Delete, request.Method);
            Assert.Equal("http://localhost:8000/garments/g1", request.RequestUri?.ToString());
            return new HttpResponseMessage(HttpStatusCode.NoContent);
        });

        using var http = new HttpClient(handler);
        using var client = new ApiClient(
            AppSettings.FromValues("http://localhost:8000", null),
            http);

        await client.DeleteGarmentAsync("g1");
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
