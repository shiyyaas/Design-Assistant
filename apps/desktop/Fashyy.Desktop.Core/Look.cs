using System.Text.Json;
using System.Text.Json.Serialization;

namespace Fashyy.Desktop.Core;

public sealed record LookItem(
    [property: JsonPropertyName("garment_id")] string GarmentId,
    string Slot,
    bool Pinned,
    JsonElement? Position);

public sealed record Look(string Id, string Name, List<LookItem> Items);
