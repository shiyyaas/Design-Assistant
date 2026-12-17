using System.Text.Json.Serialization;

namespace Fashyy.Desktop.Core;

public sealed record AnchorPoint(double X, double Y);

public sealed record GarmentAnchors(
    [property: JsonPropertyName("shoulder_left")] AnchorPoint? ShoulderLeft,
    [property: JsonPropertyName("shoulder_right")] AnchorPoint? ShoulderRight,
    [property: JsonPropertyName("waist_left")] AnchorPoint? WaistLeft,
    [property: JsonPropertyName("waist_right")] AnchorPoint? WaistRight,
    [property: JsonPropertyName("hem_left")] AnchorPoint? HemLeft,
    [property: JsonPropertyName("hem_right")] AnchorPoint? HemRight);

public sealed record Garment(
    string Id,
    string Category,
    [property: JsonPropertyName("texture_path")] string TexturePath,
    GarmentAnchors? Anchors,
    [property: JsonPropertyName("anchors_verified")] bool AnchorsVerified);

public sealed record UploadResult(
    Garment Garment,
    string[] Flags,
    [property: JsonPropertyName("removed_skin_fraction")] double RemovedSkinFraction,
    [property: JsonPropertyName("suggested_category")] string? SuggestedCategory,
    [property: JsonPropertyName("suggested_confidence")] double? SuggestedConfidence);

public static class GarmentCategories
{
    public static readonly IReadOnlyList<string> All =
        new[] { "tops", "bottoms", "outerwear", "dresses", "other", "uncategorized" };
}
