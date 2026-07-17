using System.Net.Http.Json;
using System.Text.Json;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

namespace GuokeQuarkLoginShell;

internal sealed class MainForm : Form
{
    private static readonly (string Scope, string Url)[] CookieBundleSources =
    {
        ("root", "https://quark.cn/"),
        ("pan", "https://pan.quark.cn/"),
        ("drive", "https://drive.quark.cn/"),
        ("drivePc", "https://drive-pc.quark.cn/"),
        ("uop", "https://uop.quark.cn/"),
        ("su", "https://su.quark.cn/")
    };

    private static readonly string[] WarmupUrls =
    {
        "https://pan.quark.cn/list#/list/all",
        "https://pan.quark.cn/account/info?fr=pc&platform=pc",
        "https://drive.quark.cn/",
        "https://drive-pc.quark.cn/",
        "https://drive-pc.quark.cn/1/clouddrive/file/sort?pr=ucpro&fr=pc&pdir_fid=0&_page=1&_size=1&_fetch_total=1&_fetch_sub_dirs=1"
    };

    private readonly LaunchOptions _options;
    private readonly Label _statusLabel;
    private readonly TextBox _logBox;
    private readonly Button _openLoginButton;
    private readonly Button _syncButton;
    private readonly WebView2 _webView;
    private bool _autoSyncAttempted;

    public MainForm(LaunchOptions options)
    {
        _options = options;

        Text = "果壳夸克登录壳";
        Width = 1200;
        Height = 860;
        StartPosition = FormStartPosition.CenterScreen;

        var topBar = new Panel
        {
            Dock = DockStyle.Top,
            Height = 78,
            Padding = new Padding(16, 14, 16, 12),
            BackColor = Color.FromArgb(247, 251, 250)
        };

        _statusLabel = new Label
        {
            Dock = DockStyle.Fill,
            Font = new Font("Microsoft YaHei UI", 10F, FontStyle.Bold),
            TextAlign = ContentAlignment.MiddleLeft,
            Text = _options.IsReady
                ? "请先在内嵌夸克页面完成登录，系统会自动同步更完整的网盘登录态。"
                : "当前没有收到后台授权参数，请从果壳后台重新打开登录壳。"
        };

        var buttonPanel = new FlowLayoutPanel
        {
            Dock = DockStyle.Right,
            Width = 320,
            FlowDirection = FlowDirection.LeftToRight,
            WrapContents = false
        };

        _openLoginButton = new Button
        {
            Width = 140,
            Height = 40,
            Text = "打开夸克登录"
        };
        _openLoginButton.Click += (_, _) => NavigateToLogin();

        _syncButton = new Button
        {
            Width = 140,
            Height = 40,
            Text = "同步登录态"
        };
        _syncButton.Click += async (_, _) => await SyncCookiesAsync(manual: true);

        buttonPanel.Controls.Add(_openLoginButton);
        buttonPanel.Controls.Add(_syncButton);
        topBar.Controls.Add(buttonPanel);
        topBar.Controls.Add(_statusLabel);

        _webView = new WebView2
        {
            Dock = DockStyle.Fill
        };

        _logBox = new TextBox
        {
            Dock = DockStyle.Bottom,
            Multiline = true,
            ReadOnly = true,
            Height = 180,
            ScrollBars = ScrollBars.Vertical,
            BackColor = Color.White
        };

        Controls.Add(_webView);
        Controls.Add(_logBox);
        Controls.Add(topBar);

        Shown += async (_, _) => await InitializeAsync();
    }

    private async Task InitializeAsync()
    {
        try
        {
            ProtocolRegistrar.EnsureRegistered();
            await _webView.EnsureCoreWebView2Async();
            _webView.CoreWebView2.Settings.AreDefaultContextMenusEnabled = true;
            _webView.CoreWebView2.Settings.AreDevToolsEnabled = false;
            _webView.CoreWebView2.NavigationCompleted += HandleNavigationCompletedAsync;
            NavigateToLogin();
        }
        catch (Exception ex)
        {
            SetStatus("登录壳初始化失败: " + ex.Message, true);
            AppendLog(ex.ToString());
        }
    }

    private async void HandleNavigationCompletedAsync(object? sender, CoreWebView2NavigationCompletedEventArgs args)
    {
        AppendLog($"页面已加载 success={args.IsSuccess}, url={_webView.Source}");
        if (!_options.IsReady || _autoSyncAttempted)
        {
            return;
        }

        _autoSyncAttempted = true;
        await Task.Delay(1800);
        await SyncCookiesAsync(manual: false);
    }

    private void NavigateToLogin()
    {
        try
        {
            _webView.Source = new Uri(_options.LoginUrl);
            SetStatus("已打开夸克网盘页面，请完成登录后同步登录态。", false);
        }
        catch (Exception ex)
        {
            SetStatus("打开夸克页面失败: " + ex.Message, true);
        }
    }

    private async Task SyncCookiesAsync(bool manual)
    {
        if (!_options.IsReady)
        {
            SetStatus("缺少后台授权参数，请回到果壳后台重新打开登录壳。", true);
            return;
        }

        if (_webView.CoreWebView2 is null)
        {
            SetStatus("内嵌浏览器尚未初始化完成，请稍后再试。", true);
            return;
        }

        try
        {
            ToggleSyncBusy(true);
            SetStatus("正在预热夸克登录态并同步 Cookie，请稍候...", false);
            await WarmupSessionAsync();

            var bundles = await CollectCookieBundlesAsync();
            var mergedCookie = BuildMergedCookieHeader(bundles);
            if (string.IsNullOrWhiteSpace(mergedCookie))
            {
                SetStatus(
                    manual
                        ? "当前还没有检测到夸克登录态，请先登录后再同步。"
                        : "暂未检测到夸克登录态，完成登录后可再次点击同步。",
                    true);
                return;
            }

            var userAgentJson = await _webView.CoreWebView2.ExecuteScriptAsync("navigator.userAgent");
            var userAgent = JsonSerializer.Deserialize<string>(userAgentJson) ?? string.Empty;
            var bundleJson = JsonSerializer.Serialize(bundles);

            using var client = new HttpClient();
            using var content = new FormUrlEncodedContent(new Dictionary<string, string>
            {
                ["token"] = _options.Token,
                ["cookie"] = mergedCookie,
                ["userAgent"] = userAgent,
                ["cookieBundles"] = bundleJson
            });

            using var response = await client.PostAsync(_options.CaptureUrl, content);
            response.EnsureSuccessStatusCode();
            var payload = await response.Content.ReadFromJsonAsync<CaptureResult>();
            if (payload is not null && payload.Code == 0)
            {
                SetStatus("登录态同步成功，现在可以回到后台测试解析。", false);
                AppendLog("Cookie sync completed successfully.");
                return;
            }

            SetStatus(payload?.Msg ?? "登录态同步失败，请稍后重试。", true);
        }
        catch (Exception ex)
        {
            SetStatus("同步登录态失败: " + ex.Message, true);
            AppendLog(ex.ToString());
        }
        finally
        {
            ToggleSyncBusy(false);
        }
    }

    private async Task WarmupSessionAsync()
    {
        if (_webView.CoreWebView2 is null)
        {
            return;
        }

        foreach (var url in WarmupUrls)
        {
            AppendLog("Warmup -> " + url);
            await NavigateAndWaitAsync(url, 6000);
            await Task.Delay(600);
        }
    }

    private async Task NavigateAndWaitAsync(string url, int timeoutMs)
    {
        if (_webView.CoreWebView2 is null)
        {
            return;
        }

        var completion = new TaskCompletionSource<bool>(TaskCreationOptions.RunContinuationsAsynchronously);
        EventHandler<CoreWebView2NavigationCompletedEventArgs>? handler = null;
        handler = (_, args) =>
        {
            _webView.CoreWebView2.NavigationCompleted -= handler;
            completion.TrySetResult(args.IsSuccess);
        };

        _webView.CoreWebView2.NavigationCompleted += handler;
        _webView.CoreWebView2.Navigate(url);

        var finished = await Task.WhenAny(completion.Task, Task.Delay(timeoutMs));
        if (finished != completion.Task)
        {
            _webView.CoreWebView2.NavigationCompleted -= handler;
            AppendLog("Warmup timeout -> " + url);
        }
    }

    private async Task<Dictionary<string, string>> CollectCookieBundlesAsync()
    {
        var bundles = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
        foreach (var (scope, url) in CookieBundleSources)
        {
            var cookies = await _webView.CoreWebView2.CookieManager.GetCookiesAsync(url);
            AppendLog($"采集 Cookie: {scope} -> {cookies.Count} 条");
            var unique = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
            foreach (var cookie in cookies)
            {
                if (string.IsNullOrWhiteSpace(cookie.Name) || string.IsNullOrWhiteSpace(cookie.Value))
                {
                    continue;
                }
                unique[cookie.Name] = cookie.Value;
            }

            if (unique.Count > 0)
            {
                bundles[scope] = string.Join("; ", unique.Select(item => $"{item.Key}={item.Value}"));
            }
        }

        AppendLog("Cookie 作用域: " + string.Join(", ", bundles.Keys.OrderBy(key => key, StringComparer.OrdinalIgnoreCase)));
        return bundles;
    }

    private string BuildMergedCookieHeader(Dictionary<string, string> bundles)
    {
        var merged = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
        var priority = new[]
        {
            "drive",
            "drivePc",
            "pan",
            "root",
            "uop",
            "su"
        };

        foreach (var scope in priority)
        {
            if (!bundles.TryGetValue(scope, out var cookieHeader) || string.IsNullOrWhiteSpace(cookieHeader))
            {
                continue;
            }

            foreach (var segment in cookieHeader.Split(';', StringSplitOptions.RemoveEmptyEntries))
            {
                var pair = segment.Split('=', 2);
                if (pair.Length != 2)
                {
                    continue;
                }
                var name = pair[0].Trim();
                var value = pair[1].Trim();
                if (string.IsNullOrWhiteSpace(name) || string.IsNullOrWhiteSpace(value))
                {
                    continue;
                }
                if (!merged.ContainsKey(name))
                {
                    merged[name] = value;
                }
            }
        }

        AppendLog("Merged cookie keys: " + string.Join(", ", merged.Keys.OrderBy(key => key, StringComparer.OrdinalIgnoreCase)));
        return string.Join("; ", merged.Select(item => $"{item.Key}={item.Value}"));
    }

    private void ToggleSyncBusy(bool busy)
    {
        _syncButton.Enabled = !busy;
        _openLoginButton.Enabled = !busy;
        UseWaitCursor = busy;
    }

    private void SetStatus(string message, bool isError)
    {
        _statusLabel.Text = message;
        _statusLabel.ForeColor = isError ? Color.FromArgb(204, 54, 54) : Color.FromArgb(24, 102, 88);
        AppendLog(message);
    }

    private void AppendLog(string message)
    {
        var line = $"[{DateTime.Now:HH:mm:ss}] {message}";
        if (_logBox.TextLength == 0)
        {
            _logBox.Text = line;
        }
        else
        {
            _logBox.AppendText(Environment.NewLine + line);
        }
    }
}
