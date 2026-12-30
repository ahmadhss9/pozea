param([string]$Apk = 'app/build/outputs/apk/release/POZEA-v0.1.0.apk')
$ErrorActionPreference='Stop'
$zip=[IO.Compression.ZipFile]::OpenRead((Resolve-Path $Apk).Path)
try {
    $catalog=$zip.GetEntry('assets/catalog.json')
    $reader=[IO.StreamReader]::new($catalog.Open())
    try { $poses=ConvertFrom-Json -InputObject $reader.ReadToEnd() } finally { $reader.Dispose() }
    $seen=[Collections.Generic.HashSet[string]]::new()
    $angles=@('front','high','low','side','diag')
    if($poses.Count -ne 288) { throw 'Unexpected pose count' }
    foreach($pose in $poses) {
        for($i=0;$i -lt 5;$i++) {
            $file=$pose[4][$i]
            if(!$file -and $pose[0] -eq 'P-GL-018' -and $i -eq 2) {continue}
            if(!$file -or !$file.EndsWith('_'+$angles[$i]+'.webp') -or !$seen.Add($file)) {throw "Unexpected angle $file"}
            $entry=$zip.GetEntry("assets/poses/$file")
            $stream=$entry.Open()
            try { $actual=(Get-FileHash -InputStream $stream).Hash } finally { $stream.Dispose() }
            if($actual -ne (Get-FileHash -LiteralPath "app/src/main/assets/poses/$file").Hash) {throw "Mismatch $file"}
        }
    }
    if($seen.Count -ne 1439) {throw 'Incorrect image count'}
    Write-Output 'Verified 288 poses, 1439 unique 2D images and all available angle hashes.'
} finally { $zip.Dispose() }
