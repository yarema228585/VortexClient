$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.UTF8Encoding]::new($false)
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]
$convert = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.IsGenericMethod -and $_.GetGenericArguments().Count -eq 1 -and
    $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
} | Select-Object -First 1
function Wait-VortexMedia($operation, $type) {
    $task=$convert.MakeGenericMethod($type).Invoke($null,@($operation))
    if (!$task.Wait(4000)) { throw 'timeout' }
    return $task.Result
}
$manager=Wait-VortexMedia ($managerType::RequestAsync()) $managerType
$action=$env:VORTEX_MEDIA_ACTION
if ($action -eq 'link') {
    $current=$manager.GetCurrentSession()
    if (!$current) { 'empty'; exit }
    $id=$current.SourceAppUserModelId
    if ($id -notmatch 'spotify|chrome|msedge|firefox|brave|opera|microsoftedge|vivaldi') { 'empty'; exit }
    'link:' + $id
    exit
}
$sessions=@($manager.GetSessions() | Where-Object {
    if ($env:VORTEX_MEDIA_ID) { $_.SourceAppUserModelId -eq $env:VORTEX_MEDIA_ID }
    else { $_.SourceAppUserModelId -match 'Spotify' }
})
if (!$sessions.Count) { 'empty'; exit }
if ($sessions.Count -gt 1) { 'many'; exit }
$s=$sessions[0]
if ($action -eq 'status') {
    $info=Wait-VortexMedia ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime])
    'track:' + $info.Artist + ' - ' + $info.Title
    exit
}
$op=switch ($action) {
    'play' { $s.TryPlayAsync() }
    'pause' { $s.TryPauseAsync() }
    'next' { $s.TrySkipNextAsync() }
    'prev' { $s.TrySkipPreviousAsync() }
    default { throw 'unknown command' }
}
if (Wait-VortexMedia $op ([bool])) { 'ok' } else { 'unsupported' }
