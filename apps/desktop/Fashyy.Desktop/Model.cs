using Microsoft.UI.Xaml.Shapes;
using Windows.Foundation;
using Fashyy.Desktop.Core;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Windows.Storage;

namespace Fashyy.Desktop;

public sealed partial class MainWindow
{
    private void ModelSetup()
    {
        Page("3D garment setup", Detail);
        var card = selected!;
        Body.Children.Add(new Image { Source = card.Image, Height = 260 });
        if (card.Garment.Category is not ("tops" or "outerwear" or "dresses"))
        {
            Body.Children.Add(Text("Unsupported garment. Choose a top, outerwear piece or dress."));
            return;
        }
        var template = new ComboBox { Header = "Template", ItemsSource = new[] { "Blazer", "Jacket", "Coat" }, SelectedIndex = 1 };
        Body.Children.Add(template);
        Body.Children.Add(Text("Demonstration geometry only. Photo mapping and back views require a preparation provider."));
        Body.Children.Add(Button("Prepare demo", () =>
        {
            Page("3D processing", ModelSetup);
            var progress = new ProgressBar { Maximum = 100 };
            Body.Children.Add(progress);
            Body.Children.Add(Button("Cancel", ModelSetup));
            var timer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(80) };
            timer.Tick += (_, _) =>
            {
                progress.Value += 5;
                if (progress.Value == 100) Viewer(template.SelectedIndex);
            };
            cleanup = timer.Stop;
            timer.Start();
        }, true));
    }

    private void Viewer(int template)
    {
        Page("3D garment viewer", Detail);
        Body.Children.Add(Text("Approximate demo · use the original photo for garment details."));
        var canvas = new Canvas { Height = 420, Background = new SolidColorBrush(Microsoft.UI.Colors.WhiteSmoke) };
        Body.Children.Add(canvas);
        double angle = 0, zoom = 1, x = 0, y = 0;
        void Draw()
        {
            canvas.Children.Clear();
            var radians = angle * Math.PI / 180;
            var radius = Math.Min(canvas.ActualWidth, 420) * .37 * zoom;
            var faces = new List<(double Depth, Polygon Face)>();
            for (int part = -1; part <= 1; part++)
            {
                var rings = part == 0
                    ? new[] { (-.78,.22), (-.64,.65), (-.3,.52), (.3,template == 0 ? .42 : .5), (template == 2 ? 1.15 : .76,.58) }
                    : new[] { (-.63,.15), (-.43,.19), (.12,.16), (.58,.13) };
                Point Project(int row, double theta)
                {
                    var (height, width) = rings[row];
                    var horizontal = width * Math.Cos(theta) + part * (.61 + (height + .63) * .16);
                    var depth = (part == 0 ? .23 : width) * Math.Sin(theta);
                    return new Point(canvas.ActualWidth/2 + x + radius*(horizontal*Math.Cos(radians)+depth*Math.Sin(radians)),
                        210 + y + height * radius);
                }
                for (int i = 0; i < 32; i++)
                {
                    var a = i * Math.PI / 16;
                    var b = a + Math.PI / 16;
                    var depth = Math.Sin((a+b)/2-radians) - part * 3 * Math.Sin(radians);
                    var shade = (byte)(75 - 40 * Math.Clamp(depth, -1, 1));
                    var fill = new SolidColorBrush(Windows.UI.Color.FromArgb(255, shade, shade, shade));
                    for (int row = 0; row < rings.Length - 1; row++)
                    {
                        var face = new Polygon { Fill = fill };
                        face.Points.Add(Project(row,a));
                        face.Points.Add(Project(row,b));
                        face.Points.Add(Project(row+1,b));
                        face.Points.Add(Project(row+1,a));
                        faces.Add((depth,face));
                    }
                }
            }
            foreach (var (_, face) in faces.OrderBy(f => f.Depth)) canvas.Children.Add(face);
        }
        canvas.SizeChanged += (_, _) => Draw();
        Point start = default;
        canvas.PointerPressed += (_, e) =>
        {
            start = e.GetCurrentPoint(canvas).Position;
            canvas.CapturePointer(e.Pointer);
        };
        canvas.PointerMoved += (_, e) =>
        {
            var current = e.GetCurrentPoint(canvas);
            if (!current.IsInContact) return;
            if (current.Properties.IsRightButtonPressed)
            {
                x += current.Position.X-start.X;
                y += current.Position.Y-start.Y;
            }
            else angle += current.Position.X-start.X;
            start = current.Position;
            Draw();
        };
        canvas.PointerReleased += (_, e) => canvas.ReleasePointerCapture(e.Pointer);
        canvas.PointerWheelChanged += (_, e) =>
        {
            zoom = Math.Clamp(zoom + e.GetCurrentPoint(canvas).Properties.MouseWheelDelta / 480d, .5, 3);
            Draw();
            e.Handled = true;
        };
        var controls = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 8 };
        foreach (var (name, value) in new[] { ("Front",0),("Side",90),("Back",180),("3/4",45) })
            controls.Children.Add(Button(name, () => { angle = value; Draw(); }));
        controls.Children.Add(Button("+", () => { zoom = Math.Min(3,zoom+.25); Draw(); }));
        controls.Children.Add(Button("−", () => { zoom = Math.Max(.5,zoom-.25); Draw(); }));
        controls.Children.Add(Button("Reset", () => { angle = x = y = 0; zoom = 1; Draw(); }));
        Body.Children.Add(controls);
        Body.Children.Add(Button("Original photo", Detail));
    }
}
