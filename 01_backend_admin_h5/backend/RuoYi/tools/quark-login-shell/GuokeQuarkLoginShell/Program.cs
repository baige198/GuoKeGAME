namespace GuokeQuarkLoginShell;

static class Program
{
    [STAThread]
    static void Main()
    {
        var options = LaunchOptions.Parse(Environment.GetCommandLineArgs().Skip(1).ToArray());
        ApplicationConfiguration.Initialize();
        Application.Run(new MainForm(options));
    }
}
