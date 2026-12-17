using System.Text.Json.Serialization;

namespace Fashyy.Desktop.Core;

public sealed record RunwaySummary(double Mean, double Spread, double? Tightest);

public sealed record RunwayEvent(
    string Metric,
    double Start,
    double End,
    string Direction,
    double Magnitude,
    double Confidence);

public sealed record RunwayAnalysis(
    string? Id,
    string Status,
    string? Mode,
    string? Reason,
    string? Message,
    int Frames,
    double Duration,
    [property: JsonPropertyName("valid_fraction")] double ValidFraction,
    Dictionary<string, RunwaySummary>? Summary,
    List<RunwayEvent>? Events,
    [property: JsonPropertyName("video_url")] string? VideoUrl);
