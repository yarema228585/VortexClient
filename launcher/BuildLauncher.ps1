param([switch]$Stage)
$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot)
try {
    $logo='src\main\resources\assets\vortex_client\textures\vortex.png'
    Add-Type -AssemblyName System.Drawing
    $src=[Drawing.Image]::FromFile((Resolve-Path $logo))
    $dir=New-Item -ItemType Directory -Path 'build\launcher' -Force
    $version=[regex]::Match((Get-Content build.gradle -Raw),"(?m)^version\s*=\s*'(\d+\.\d+\.\d+)'").Groups[1].Value
    if(!$version){throw 'Expected a numeric release version in build.gradle.'}
    $target=if($Stage){'build\launcher\VortexLauncher.exe'}else{'VortexLauncher.exe'}
    @"
using System.Reflection;
[assembly: AssemblyTitle("Vortex Launcher")]
[assembly: AssemblyProduct("Vortex Launcher")]
[assembly: AssemblyVersion("$version.0")]
[assembly: AssemblyFileVersion("$version.0")]
[assembly: AssemblyInformationalVersion("$version")]
"@ | Set-Content -LiteralPath "$dir\ReleaseInfo.cs" -Encoding ASCII
    $icon=[IO.BinaryWriter]::new([IO.File]::Create("$dir\Vortex.ico"))
    try {
        $icon.Write([byte[]](0,0,1,0,1,0,0,0,0,0,1,0,32,0))
        $img=[Drawing.Bitmap]::new(256,256)
        $g=[Drawing.Graphics]::FromImage($img)
        $g.InterpolationMode=[Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $g.DrawImage($src,[Drawing.Rectangle]::new(0,0,256,256),144,160,704,704,[Drawing.GraphicsUnit]::Pixel)
        $g.Dispose()
        $buffer=[IO.MemoryStream]::new()
        $img.Save($buffer,[Drawing.Imaging.ImageFormat]::Png)
        $icon.Write([int]$buffer.Length)
        $icon.Write([int]22)
        $icon.Write($buffer.ToArray())
        $buffer.Dispose()
        $img.Dispose()
    }finally{$icon.Dispose(); $src.Dispose()}
    & "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe" /nologo /target:winexe /optimize+ "/out:$target" /win32icon:build\launcher\Vortex.ico "/resource:$logo,vortex.png" /reference:System.Drawing.dll /reference:System.Windows.Forms.dll launcher\Launcher.cs build\launcher\ReleaseInfo.cs
    if($LASTEXITCODE){throw "Compiler exit $LASTEXITCODE"}
    $info=(Get-Item -LiteralPath $target).VersionInfo
    if($info.ProductName -ne 'Vortex Launcher' -or $info.ProductVersion -ne $version){throw 'Release metadata mismatch.'}
} finally { Pop-Location }
