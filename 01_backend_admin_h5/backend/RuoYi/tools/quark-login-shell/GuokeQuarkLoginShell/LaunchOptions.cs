namespace GuokeQuarkLoginShell;

internal sealed class LaunchOptions
{
    public string CaptureUrl { get; init; } = "";
    public string Token { get; init; } = "";
    public string LoginUrl { get; init; } = "https://pan.quark.cn/list#/list/all";

    public bool IsReady => !string.IsNullOrWhiteSpace(CaptureUrl) && !string.IsNullOrWhiteSpace(Token);

    public static LaunchOptions Parse(string[] args)
    {
        if (args.Length == 1 && args[0].StartsWith("guokequarklogin://", StringComparison.OrdinalIgnoreCase))
        {
            return ParseFromUri(args[0]);
        }

        var values = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
        for (var i = 0; i < args.Length; i++)
        {
            var arg = args[i];
            if (!arg.StartsWith("--", StringComparison.Ordinal))
            {
                continue;
            }

            var key = arg.Substring(2);
            var value = i + 1 < args.Length ? args[i + 1] : "";
            if (!value.StartsWith("--", StringComparison.Ordinal))
            {
                values[key] = value;
                i++;
            }
            else
            {
                values[key] = "true";
            }
        }

        return new LaunchOptions
        {
            CaptureUrl = Get(values, "capture-url"),
            Token = Get(values, "token"),
            LoginUrl = string.IsNullOrWhiteSpace(Get(values, "login-url")) ? "https://pan.quark.cn/list#/list/all" : Get(values, "login-url")
        };
    }

    private static LaunchOptions ParseFromUri(string rawUri)
    {
        if (!Uri.TryCreate(rawUri, UriKind.Absolute, out var uri))
        {
            return new LaunchOptions();
        }

        var query = ParseQuery(uri.Query);
        return new LaunchOptions
        {
            CaptureUrl = Get(query, "capture"),
            Token = Get(query, "token"),
            LoginUrl = string.IsNullOrWhiteSpace(Get(query, "loginUrl")) ? "https://pan.quark.cn/list#/list/all" : Get(query, "loginUrl")
        };
    }

    private static Dictionary<string, string> ParseQuery(string query)
    {
        var result = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
        var clean = query.TrimStart('?');
        if (string.IsNullOrWhiteSpace(clean))
        {
            return result;
        }

        foreach (var pair in clean.Split('&', StringSplitOptions.RemoveEmptyEntries))
        {
            var parts = pair.Split('=', 2);
            var key = Uri.UnescapeDataString(parts[0]);
            var value = parts.Length > 1 ? Uri.UnescapeDataString(parts[1]) : "";
            result[key] = value;
        }

        return result;
    }

    private static string Get(IReadOnlyDictionary<string, string> values, string key)
    {
        return values.TryGetValue(key, out var value) ? value : "";
    }
}
