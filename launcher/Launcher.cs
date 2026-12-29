using System;
using System.IO;
using System.Linq;
using System.Text;
using System.Text.RegularExpressions;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Text;
using System.Diagnostics;
using System.Windows.Forms;
using System.Threading.Tasks;

sealed class Launcher : Form {
    static readonly string Root=AppDomain.CurrentDomain.BaseDirectory;
    static readonly string Log=Path.Combine(Root,"logs","launcher.log");
    static readonly string Wrapper=Path.Combine(Root,@"gradle\wrapper\gradle-wrapper.jar");
    readonly Bitmap logo;
    readonly Button play,log;
    readonly string version,mc;
    string status="\u0413\u043e\u0442\u043e\u0432\u043e \u0434\u043e \u0437\u0430\u043f\u0443\u0441\u043a\u0443";
    bool busy,failed;
    volatile bool started;

    [STAThread]
    static void Main(){
        Application.EnableVisualStyles();
        Application.SetCompatibleTextRenderingDefault(false);
        bool first;
        using(var guard=new System.Threading.Mutex(true,@"Local\VortexClientLauncher0427",out first)){
            if(!first){MessageBox.Show("\u041b\u0430\u0443\u043d\u0447\u0435\u0440 \u0443\u0436\u0435 \u0432\u0456\u0434\u043a\u0440\u0438\u0442\u0438\u0439. \u041f\u0435\u0440\u0435\u0432\u0456\u0440 \u043f\u0430\u043d\u0435\u043b\u044c \u0437\u0430\u0432\u0434\u0430\u043d\u044c.","Vortex");return;}
            try { Application.Run(new Launcher()); }
            catch(Exception e){MessageBox.Show(e.Message,"Vortex");}
        }
    }

    static string ReadVersion(string file,string pattern){
        string path=Path.Combine(Root,file);
        return File.Exists(path)?Regex.Match(File.ReadAllText(path),pattern).Groups[1].Value:"";
    }

    public Launcher(){
        Text="Vortex Launcher";
        FormBorderStyle=FormBorderStyle.FixedSingle;
        MaximizeBox=false;
        DoubleBuffered=true;
        AutoScaleMode=AutoScaleMode.None;
        StartPosition=FormStartPosition.CenterScreen;
        ClientSize=new Size(760,498);
        BackColor=Color.FromArgb(12,10,24);
        Icon=Icon.ExtractAssociatedIcon(Application.ExecutablePath);
        using(var stream=typeof(Launcher).Assembly.GetManifestResourceStream("vortex.png"))
        using(var original=new Bitmap(stream))
            logo=original.Clone(new Rectangle(144,160,704,704),System.Drawing.Imaging.PixelFormat.Format32bppArgb);
        version=ReadVersion("build.gradle",@"(?m)^version\s*=\s*'([^']+)'");
        mc=ReadVersion("gradle.properties",@"(?m)^minecraft_version=([\d.]+)");
        play=ActionButton("\u25b6    \u0413\u0420\u0410\u0422\u0418",494,404,226,56,true);
        log=ActionButton("\u0416\u0443\u0440\u043d\u0430\u043b",365,404,114,56,false);
        log.Enabled=File.Exists(Log);
        log.Click+=delegate { try { Process.Start("notepad.exe","\""+Log+"\""); }catch(Exception e){MessageBox.Show(e.Message);} };
        play.Click+=delegate { Launch(); };
        var mods=ActionButton("\u041c\u043e\u0434\u0438",40,296,155,46,false);
        var skin=ActionButton("\u0421\u043a\u0456\u043d",209,296,155,46,false);
        var packs=ActionButton("\u0420\u0435\u0441\u0443\u0440\u0441\u043f\u0430\u043a\u0438",378,296,164,46,false);
        var worlds=ActionButton("\u0421\u0432\u0456\u0442\u0438",556,296,164,46,false);
        mods.Click+=delegate { ManageMods(); };
        skin.Click+=delegate { ManageSkin(); };
        packs.Click+=delegate { Folder("resourcepacks"); };
        worlds.Click+=delegate { Folder("saves"); };
        AcceptButton=play;
        FormClosing+=delegate(object sender,FormClosingEventArgs e){
            if(busy && e.CloseReason==CloseReason.UserClosing){
                e.Cancel=true;
                WindowState=FormWindowState.Minimized;
            }
        };
    }

    static GraphicsPath Box(Rectangle rect,int r){
        var p=new GraphicsPath();
        int d=r*2;
        p.AddArc(rect.X,rect.Y,d,d,180,90);p.AddArc(rect.Right-d,rect.Y,d,d,270,90);
        p.AddArc(rect.Right-d,rect.Bottom-d,d,d,0,90);p.AddArc(rect.X,rect.Bottom-d,d,d,90,90);
        p.CloseFigure();return p;
    }

    Button ActionButton(string text,int x,int y,int w,int h,bool primary){
        var b=new Button{Bounds=new Rectangle(x,y,w,h),Text=text,FlatStyle=FlatStyle.Flat,
            Cursor=Cursors.Hand,BackColor=BackColor,ForeColor=Color.White,AccessibleName=text};
        b.FlatAppearance.BorderSize=0;
        using(var shape=Box(b.ClientRectangle,15)) b.Region=new Region(shape);
        b.Paint+=delegate(object sender,PaintEventArgs e){
            var g=e.Graphics;
            bool hot=b.Enabled && b.ClientRectangle.Contains(b.PointToClient(Cursor.Position));
            Color a=primary&&b.Enabled?Color.FromArgb(hot?178:150,88,249):Color.FromArgb(44,39,68);
            Color z=primary&&b.Enabled?Color.FromArgb(96,76,hot?255:234):Color.FromArgb(34,30,53);
            using(var brush=new LinearGradientBrush(b.ClientRectangle,a,z,20f))g.FillRectangle(brush,b.ClientRectangle);
            using(var font=new Font("Segoe UI",primary?19:15,FontStyle.Bold,GraphicsUnit.Pixel))
                TextRenderer.DrawText(g,b.Text,font,b.ClientRectangle,b.Enabled?Color.White:Color.Silver,TextFormatFlags.HorizontalCenter|TextFormatFlags.VerticalCenter);
            if(hot||b.Focused)using(var path=Box(new Rectangle(2,2,w-5,h-5),13))
                using(var pen=new Pen(Color.FromArgb(130,240,232,255)))g.DrawPath(pen,path);
        };
        Controls.Add(b);return b;
    }

    static void LabelAt(Graphics g,string s,float x,float y,float size,Color color,bool bold=false){
        using(var font=new Font(bold?"Segoe UI Semibold":"Segoe UI",size,FontStyle.Regular,GraphicsUnit.Pixel))
        using(var brush=new SolidBrush(color))g.DrawString(s,font,brush,x,y);
    }

    protected override void OnPaint(PaintEventArgs e){
        base.OnPaint(e);
        var g=e.Graphics;
        g.SmoothingMode=SmoothingMode.AntiAlias;
        g.TextRenderingHint=TextRenderingHint.AntiAliasGridFit;
        g.InterpolationMode=InterpolationMode.HighQualityBicubic;
        Color lilac=Color.FromArgb(193,157,255), gray=Color.FromArgb(168,164,193);
        using(var circle=new GraphicsPath()){
            circle.AddEllipse(273,-162,638,625);
            using(var glow=new PathGradientBrush(circle)){
                glow.CenterColor=Color.FromArgb(107,94,47,187);glow.SurroundColors=new[]{Color.Transparent};
                g.FillPath(glow,circle);
            }
        }
        using(var pen=new Pen(Color.FromArgb(15,181,141,255))){
            for(int i=0;i<760;i+=38)g.DrawLine(pen,i,0,i,293);
            for(int i=0;i<293;i+=38)g.DrawLine(pen,0,i,760,i);
        }
        var stars=new Random(49);
        for(int i=0;i<74;i++){
            int x=stars.Next(368,760),y=stars.Next(290);
            using(var b=new SolidBrush(Color.FromArgb(stars.Next(40,185),202,169,255)))g.FillEllipse(b,x,y,2,2);
        }
        using(var pen=new Pen(Color.FromArgb(100,166,111,245),1.2f)){
            g.DrawEllipse(pen,472,27,240,240);g.DrawEllipse(pen,464,19,256,256);
        }
        using(var mask=new GraphicsPath()){
            mask.AddEllipse(478,33,228,228);
            var state=g.Save();g.SetClip(mask);
            using(var brush=new SolidBrush(Color.FromArgb(7,5,16)))g.FillPath(brush,mask);
            g.DrawImage(logo,new Rectangle(496,58,192,192));g.Restore(state);
        }
        LabelAt(g,"V O R T E X    /    L A U N C H E R",38,40,13,lilac,true);
        using(var font=new Font("Segoe UI Black",76,FontStyle.Regular,GraphicsUnit.Pixel))
        using(var b=new LinearGradientBrush(new Rectangle(32,89,350,74),Color.White,lilac,90f))
            g.DrawString("VORTEX",font,b,28,69);
        LabelAt(g,"CLIENT   /   "+version,41,170,19,lilac,true);
        LabelAt(g,"Minecraft  "+mc+"      \u2022      Fabric      \u2022      Java 27",40,232,16,Color.FromArgb(225,220,247),true);
        using(var brush=new SolidBrush(Color.FromArgb(21,18,36)))g.FillRectangle(brush,0,368,760,130);
        using(var pen=new Pen(Color.FromArgb(57,48,83)))g.DrawLine(pen,0,368,760,368);
        using(var brush=new SolidBrush(failed?Color.Salmon:busy?lilac:Color.Aquamarine))g.FillEllipse(brush,42,414,10,10);
        LabelAt(g,status,60,405,18,Color.White,true);
        LabelAt(g,failed?"\u041f\u043e\u0434\u0440\u043e\u0431\u0438\u0446\u0456 \u0432 \u0436\u0443\u0440\u043d\u0430\u043b\u0456":busy?"\u041f\u0456\u0434 \u0447\u0430\u0441 \u0433\u0440\u0438 \u043b\u0430\u0443\u043d\u0447\u0435\u0440 \u043c\u043e\u0436\u043d\u0430 \u0437\u0433\u043e\u0440\u043d\u0443\u0442\u0438":"\u041f\u0440\u0430\u0432\u0438\u0439 Shift \u0432\u0456\u0434\u043a\u0440\u0438\u0432\u0430\u0454 \u043c\u0435\u043d\u044e \u0443 \u0433\u0440\u0456",39,439,14,gray);
    }

    static string Dir(string name) {
        return Directory.CreateDirectory(Path.Combine(Root,"run",name)).FullName;
    }
    void Folder(string name) {
        try { Process.Start("explorer.exe","\""+Dir(name)+"\""); }
        catch(Exception e){ MessageBox.Show(this,e.Message); }
    }
    Form PanelWindow(string title){
        var f=new Form{Text="Vortex  /  "+title,ClientSize=new Size(598,396),
            StartPosition=FormStartPosition.CenterParent,MaximizeBox=false,MinimizeBox=false,
            FormBorderStyle=FormBorderStyle.FixedDialog,BackColor=BackColor,ForeColor=Color.White,
            Font=new Font("Segoe UI",10),Icon=Icon};
        f.Controls.Add(new Label{Text=title,Bounds=new Rectangle(22,15,550,35),Font=new Font("Segoe UI",15,FontStyle.Bold)});
        f.Controls.Add(new Label{Text="\u0417\u043c\u0456\u043d\u0438 \u0437\u0430\u0441\u0442\u043e\u0441\u0443\u044e\u0442\u044c\u0441\u044f \u043f\u0456\u0434 \u0447\u0430\u0441 \u043d\u0430\u0441\u0442\u0443\u043f\u043d\u043e\u0433\u043e \u0437\u0430\u043f\u0443\u0441\u043a\u0443 \u0433\u0440\u0438.",Bounds=new Rectangle(23,55,550,25),ForeColor=Color.Thistle});
        return f;
    }
    static Button Tool(Form f,string title,int x,int y,int w,Action action){
        var b=new Button{Text=title,Bounds=new Rectangle(x,y,w,40),BackColor=Color.FromArgb(63,45,101),
            ForeColor=Color.White,FlatStyle=FlatStyle.Flat,Cursor=Cursors.Hand};
        b.FlatAppearance.BorderSize=0;
        b.Click+=delegate{try{action();}catch(Exception ex){MessageBox.Show(f,ex.Message,"Vortex");}};
        f.Controls.Add(b);return b;
    }
    void ManageMods(){
        using(var f=PanelWindow("\u041c\u043e\u0434\u0438 Fabric  /  "+mc)){
            var list=new ListBox{Bounds=new Rectangle(24,87,550,206),BackColor=Color.FromArgb(28,24,46),
                ForeColor=Color.White,BorderStyle=BorderStyle.None,HorizontalScrollbar=true};
            f.Controls.Add(list);
            var hint=new Label{Bounds=new Rectangle(24,294,550,27),ForeColor=Color.Thistle};
            f.Controls.Add(hint);
            Action refresh=delegate{
                list.Items.Clear();
                foreach(string file in Directory.GetFiles(Dir("mods")).OrderBy(s=>s)){
                    var n=Path.GetFileName(file);
                    if(n.EndsWith(".jar",StringComparison.OrdinalIgnoreCase)||n.EndsWith(".jar.disabled",StringComparison.OrdinalIgnoreCase))list.Items.Add(n);
                }
                hint.Text=list.Items.Count==0?"\u041c\u043e\u0434\u0456\u0432 \u0449\u0435 \u043d\u0435\u043c\u0430\u0454. \u0414\u043e\u0434\u0430\u0432\u0430\u0439 JAR \u043b\u0438\u0448\u0435 \u0437 \u043d\u0430\u0434\u0456\u0439\u043d\u0438\u0445 \u0434\u0436\u0435\u0440\u0435\u043b.":"\u041f\u043e\u0437\u043d\u0430\u0447\u043a\u0430 .disabled \u043e\u0437\u043d\u0430\u0447\u0430\u0454, \u0449\u043e \u043c\u043e\u0434 \u0432\u0438\u043c\u043a\u043d\u0435\u043d\u043e.";
            };
            Tool(f,"\u0414\u043e\u0434\u0430\u0442\u0438 JAR",24,330,150,delegate{
                using(var d=new OpenFileDialog{Filter="Fabric mods (*.jar)|*.jar",Multiselect=true}){
                    if(d.ShowDialog(f)!=DialogResult.OK)return;
                    try{
                        foreach(var file in d.FileNames){
                            if(!file.EndsWith(".jar",StringComparison.OrdinalIgnoreCase))throw new IOException("\u0412\u0438\u0431\u0435\u0440\u0438 \u0444\u0430\u0439\u043b JAR.");
                            string target=Path.Combine(Dir("mods"),Path.GetFileName(file));
                            if(File.Exists(target+".disabled"))throw new IOException("\u0426\u0435\u0439 \u043c\u043e\u0434 \u0443\u0436\u0435 \u0454 \u0443 \u0441\u043f\u0438\u0441\u043a\u0443 \u0432\u0438\u043c\u043a\u043d\u0435\u043d\u0438\u0445.");
                            File.Copy(file,target,false);
                        }
                    }finally{refresh();}
                }
            });
            var toggle=Tool(f,"\u0423\u0432\u0456\u043c\u043a\u043d\u0443\u0442\u0438 / \u0432\u0438\u043c\u043a\u043d\u0443\u0442\u0438",186,330,225,delegate{
                string name=list.SelectedItem as string;
                if(name==null)return;
                string path=Path.Combine(Dir("mods"),name);
                string next=path.EndsWith(".disabled",StringComparison.OrdinalIgnoreCase)?path.Substring(0,path.Length-9):path+".disabled";
                File.Move(path,next);
                refresh();list.SelectedItem=Path.GetFileName(next);
            });
            toggle.Enabled=false;
            list.SelectedIndexChanged+=delegate{toggle.Enabled=list.SelectedIndex>=0;};
            Tool(f,"\u0412\u0456\u0434\u043a\u0440\u0438\u0442\u0438 \u043f\u0430\u043f\u043a\u0443",423,330,151,delegate{Folder("mods");});
            refresh();f.ShowDialog(this);
        }
    }
    void ManageSkin(){
        using(var f=PanelWindow("\u041b\u043e\u043a\u0430\u043b\u044c\u043d\u0438\u0439 \u0441\u043a\u0456\u043d")){
            var file=Path.Combine(Dir("config"),"vortex-skin.png");
            var model=Path.Combine(Dir("config"),"vortex-model.txt");
            var preview=new PictureBox{Bounds=new Rectangle(25,89,216,216),SizeMode=PictureBoxSizeMode.Zoom,BackColor=Color.FromArgb(33,28,52)};
            f.Controls.Add(preview);
            var slim=new CheckBox{Text="\u0422\u043e\u043d\u043a\u0456 \u0440\u0443\u043a\u0438 (Slim)",Checked=File.Exists(model)&&File.ReadAllText(model).Trim()=="slim",Bounds=new Rectangle(268,176,285,35)};
            f.Controls.Add(slim);
            f.Controls.Add(new Label{Text="PNG 64 \u00d7 64. \u0421\u043a\u0456\u043d \u0431\u0430\u0447\u0438\u0448 \u043b\u0438\u0448\u0435 \u0442\u0438. \u041f\u0440\u043e\u0444\u0456\u043b\u044c Minecraft \u043d\u0435 \u0437\u043c\u0456\u043d\u044e\u0454\u0442\u044c\u0441\u044f.",Bounds=new Rectangle(268,97,295,71)});
            Action<string> load=delegate(string path){
                using(var img=new Bitmap(path)){
                    if(img.Width!=64||img.Height!=64||img.RawFormat.Guid!=System.Drawing.Imaging.ImageFormat.Png.Guid)
                        throw new IOException("\u0412\u0438\u0431\u0435\u0440\u0438 \u0441\u043a\u0456\u043d PNG 64 \u00d7 64.");
                    if(preview.Image!=null)preview.Image.Dispose();
                    preview.Image=new Bitmap(img);
                }
            };
            if(File.Exists(file))try{load(file);}catch(Exception e){MessageBox.Show(e.Message);}
            Tool(f,"\u0412\u0438\u0431\u0440\u0430\u0442\u0438 PNG",268,233,285,delegate{
                using(var d=new OpenFileDialog{Filter="Minecraft skin (*.png)|*.png"}){
                    if(d.ShowDialog(f)==DialogResult.OK)load(d.FileName);
                }
            });
            Tool(f,"\u0417\u0430\u0441\u0442\u043e\u0441\u0443\u0432\u0430\u0442\u0438",24,330,218,delegate{
                if(preview.Image==null)throw new IOException("\u0421\u043f\u043e\u0447\u0430\u0442\u043a\u0443 \u0432\u0438\u0431\u0435\u0440\u0438 PNG.");
                preview.Image.Save(file,System.Drawing.Imaging.ImageFormat.Png);
                File.WriteAllText(model,slim.Checked?"slim":"wide");
                f.Close();
            });
            Tool(f,"\u0421\u0442\u0430\u043d\u0434\u0430\u0440\u0442\u043d\u0438\u0439 \u0441\u043a\u0456\u043d",268,330,285,delegate{
                File.WriteAllText(model,"default");f.Close();
            });
            f.ShowDialog(this);
            if(preview.Image!=null)preview.Image.Dispose();
        }
    }

    static string Java(){
        string dir=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles),"Java");
        if(Directory.Exists(dir)){
            foreach(string home in Directory.GetDirectories(dir,"jdk-27*").OrderByDescending(s=>s)){
                var exe=Path.Combine(home,"bin","java.exe");
                if(File.Exists(exe))return exe;
            }
        }
        string env=Environment.GetEnvironmentVariable("JAVA_HOME");
        if(!String.IsNullOrEmpty(env)&&File.Exists(Path.Combine(env,"bin","java.exe")))return Path.Combine(env,"bin","java.exe");
        return "java.exe";
    }

    internal static ProcessStartInfo StartInfo(){
        return new ProcessStartInfo(Java(),"-jar gradle\\wrapper\\gradle-wrapper.jar --console=plain runClient"){
            WorkingDirectory=Root,UseShellExecute=false,CreateNoWindow=true,
            RedirectStandardError=true,RedirectStandardOutput=true,
            StandardOutputEncoding=Encoding.UTF8,StandardErrorEncoding=Encoding.UTF8
        };
    }

    int RunGame(){
        Directory.CreateDirectory(Path.GetDirectoryName(Log));
        using(var writer=new StreamWriter(Log,false,Encoding.UTF8))
        using(var proc=new Process{StartInfo=StartInfo()}){
            writer.AutoFlush=true;
            try{
                if(!File.Exists(Wrapper)||!File.Exists(Path.Combine(Root,"build.gradle")))
                    throw new FileNotFoundException("\u0417\u0430\u043b\u0438\u0448 VortexLauncher.exe \u0432 \u043f\u0430\u043f\u0446\u0456 \u043f\u0440\u043e\u0454\u043a\u0442\u0443 VortexClient.");
                DataReceivedEventHandler line=delegate(object sender,DataReceivedEventArgs e){
                    if(e.Data==null)return;
                    lock(writer){
                        writer.WriteLine(e.Data);
                        if(!started && e.Data.Contains("[Render thread/INFO]")){
                            started=true;
                            BeginInvoke((Action)delegate {status="Minecraft \u0437\u0430\u043f\u0443\u0449\u0435\u043d\u043e";Invalidate();});
                        }
                    }
                };
                proc.OutputDataReceived+=line;proc.ErrorDataReceived+=line;
                proc.Start();
                proc.BeginOutputReadLine();proc.BeginErrorReadLine();
                BeginInvoke((Action)delegate{log.Enabled=true;});
                proc.WaitForExit();
                return proc.ExitCode;
            }catch(Exception ex){writer.WriteLine(ex.Message);return -1;}
        }
    }

    async void Launch(){
        if(busy)return;
        busy=true;started=false;failed=false;
        play.Enabled=false;play.Text="\u0417\u0430\u043f\u0443\u0449\u0435\u043d\u043e";
        status="\u0417\u0430\u043f\u0443\u0441\u043a Minecraft\u2026";Invalidate();
        try {failed=await Task.Run((Func<int>)RunGame)!=0;}
        catch(Exception e){failed=true;MessageBox.Show(e.Message,"Vortex");}
        busy=false;play.Enabled=true;play.Text="\u25b6    \u0413\u0420\u0410\u0422\u0418";
        log.Enabled=File.Exists(Log);
        status=failed?"\u041d\u0435 \u0432\u0434\u0430\u043b\u043e\u0441\u044f \u0437\u0430\u043f\u0443\u0441\u0442\u0438\u0442\u0438 \u0433\u0440\u0443":"\u0413\u043e\u0442\u043e\u0432\u043e \u0434\u043e \u0437\u0430\u043f\u0443\u0441\u043a\u0443";
        if(WindowState==FormWindowState.Minimized)WindowState=FormWindowState.Normal;
        Invalidate();
    }
}
