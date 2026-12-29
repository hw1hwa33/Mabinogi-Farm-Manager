param([string]$Destination = (Join-Path $PSScriptRoot 'portable-output'))
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$version='0.4.3'
if(Test-Path -LiteralPath $Destination){throw 'Choose a new destination directory.'}
New-Item -ItemType Directory -Path $Destination | Out-Null
$build=Join-Path $Destination 'classes'
$input=Join-Path $Destination 'input'
New-Item -ItemType Directory -Path $build,$input | Out-Null
$files=Get-ChildItem -LiteralPath (Join-Path $root 'src') -Filter '*.java' | Select-Object -ExpandProperty FullName
& javac -encoding UTF-8 --release 17 -d $build $files
if($LASTEXITCODE -ne 0){throw 'Compile failed'}
Copy-Item -LiteralPath (Join-Path $root "src/farm-icon.png") -Destination $build
& java '-Djava.awt.headless=true' -cp $build FarmTests
if($LASTEXITCODE -ne 0){throw 'Tests failed'}
& jar --create --file (Join-Path $input 'MabiFarmManager.jar') --main-class FarmManager -C $build .
if($LASTEXITCODE -ne 0){throw 'JAR build failed'}
& jpackage --type app-image --icon (Join-Path $root "src/farm-icon.ico") --name MabiFarmManager --app-version $version --input $input --main-jar MabiFarmManager.jar --main-class FarmManager --dest $Destination --jlink-options '--strip-debug --no-man-pages --no-header-files --compress=2'
if($LASTEXITCODE -ne 0){throw 'EXE packaging failed'}
$app=Join-Path $Destination 'MabiFarmManager'
Copy-Item -LiteralPath (Join-Path $root 'README.md') -Destination (Join-Path $app 'README.txt')
& (Join-Path $app 'runtime/bin/java.exe') '-Djava.awt.headless=true' -jar (Join-Path $app 'app/MabiFarmManager.jar') --test
if($LASTEXITCODE -ne 0){throw 'Packaged tests failed'}
$zip=Join-Path $Destination "MabiFarmManager-v$version-Windows-x64-portable.zip"
[IO.Compression.ZipFile]::CreateFromDirectory($app,$zip)
$hash=(Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash.ToLowerInvariant()
"$hash  $(Split-Path -Leaf $zip)" | Set-Content -LiteralPath "$zip.sha256" -Encoding ascii
Write-Output "Built $zip"











