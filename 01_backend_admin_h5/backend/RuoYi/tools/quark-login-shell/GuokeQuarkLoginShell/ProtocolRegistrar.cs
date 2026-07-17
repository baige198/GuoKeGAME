using Microsoft.Win32;

namespace GuokeQuarkLoginShell;

internal static class ProtocolRegistrar
{
    private const string ProtocolName = "guokequarklogin";

    public static void EnsureRegistered()
    {
        try
        {
            var exePath = Environment.ProcessPath;
            if (string.IsNullOrWhiteSpace(exePath))
            {
                return;
            }

            using var root = Registry.CurrentUser.CreateSubKey($@"Software\Classes\{ProtocolName}");
            root?.SetValue("", "URL:Guoke Quark Login");
            root?.SetValue("URL Protocol", "");

            using var icon = root?.CreateSubKey("DefaultIcon");
            icon?.SetValue("", $"\"{exePath}\",0");

            using var command = root?.CreateSubKey(@"shell\open\command");
            command?.SetValue("", $"\"{exePath}\" \"%1\"");
        }
        catch
        {
        }
    }
}
