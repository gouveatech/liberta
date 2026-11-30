[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [ValidatePattern('^emulator-\d+$')]
    [string]$Serial,

    [ValidateRange(0, 20)]
    [int]$RebootCycles = 0,

    [ValidateRange(0, 8)]
    [int]$SoakHours = 0,

    [string]$AndroidSdkRoot
)

$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$buildDir = Join-Path $repo 'app\build'
$apk = Join-Path $buildDir 'outputs\apk\debug\app-debug.apk'
$testApk = Join-Path $buildDir 'outputs\apk\androidTest\debug\app-debug-androidTest.apk'
$resultsDir = Join-Path $buildDir 'mission012-results'
New-Item -ItemType Directory -Path $resultsDir -Force | Out-Null
$runId = Get-Date -Format 'yyyyMMdd-HHmmss'
$script:resultsFile = Join-Path $resultsDir "avd-$Serial-$runId.csv"
if (-not $AndroidSdkRoot) {
    if ($env:ANDROID_HOME) {
        $AndroidSdkRoot = $env:ANDROID_HOME
    } else {
        $AndroidSdkRoot = 'C:\xampp\htdocs\gouveatech\qr-studio-android\.android-sdk'
    }
}
$adb = Join-Path $AndroidSdkRoot 'platform-tools\adb.exe'
$emulator = Join-Path $AndroidSdkRoot 'emulator\emulator.exe'
$script:emulator = $emulator
$env:ANDROID_HOME = $AndroidSdkRoot
$env:ANDROID_USER_HOME = Join-Path $repo '.android-user'
$env:ANDROID_AVD_HOME = Join-Path $repo '.avd-home'
$env:ANDROID_EMULATOR_HOME = Join-Path $repo '.android-emulator'
$packageName = 'br.com.gouveatech.liberta'
$blockedTestDomain = 'blocked.example'
$allowedTestDomain = 'developer.android.com'
$uiSequence = 0

if (-not (Test-Path -LiteralPath $adb)) { throw "adb.exe não encontrado em $AndroidSdkRoot" }
if (-not (Test-Path -LiteralPath $apk)) { throw "APK debug não encontrado: $apk" }
if (-not (Test-Path -LiteralPath $testApk)) { throw "APK instrumentado não encontrado: $testApk" }

function Invoke-Device {
    param([string[]]$Arguments)
    $previousErrorAction = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $output = @(& $script:adb -s $script:Serial @Arguments 2>&1)
        $exitCode = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $previousErrorAction
    }
    [pscustomobject]@{ Output = $output; ExitCode = $exitCode }
}

function Get-Setting {
    param([string]$Namespace, [string]$Name)
    $result = Invoke-Device @('shell', 'settings', 'get', $Namespace, $Name)
    if ($result.ExitCode -ne 0) { throw "Leitura de settings $Namespace/$Name falhou." }
    return (($result.Output -join '').Trim())
}

function Set-Setting {
    param([string]$Namespace, [string]$Name, [string]$Value)
    $result = Invoke-Device @('shell', 'settings', 'put', $Namespace, $Name, $Value)
    if ($result.ExitCode -ne 0) { throw "Gravação de settings $Namespace/$Name falhou no AVD." }
}

function Restore-Setting {
    param([string]$Namespace, [string]$Name, [string]$Value)
    if ([string]::IsNullOrWhiteSpace($Value) -or $Value -eq 'null') {
        $result = Invoke-Device @('shell', 'settings', 'delete', $Namespace, $Name)
    } else {
        $result = Invoke-Device @('shell', 'settings', 'put', $Namespace, $Name, $Value)
    }
    if ($result.ExitCode -ne 0) { Write-Warning "Não foi possível restaurar settings $Namespace/$Name." }
}

function Wait-ForDevice {
    param([int]$TimeoutSeconds = 240, [switch]$WaitForBoot)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $devices = & $script:adb devices
        $isOnline = ($devices -join [Environment]::NewLine) -match "(?m)^$([regex]::Escape($script:Serial))\s+device\b"
        if ($isOnline) {
            if (-not $WaitForBoot) { return }
            $boot = Invoke-Device @('shell', 'getprop', 'sys.boot_completed')
            if ($boot.ExitCode -eq 0 -and ($boot.Output -join '').Trim() -eq '1') { return }
        }
        Start-Sleep -Seconds 5
    }
    throw "O AVD $script:Serial não ficou pronto em $TimeoutSeconds segundos."
}

function Invoke-GuestReboot {
    $client = Start-Process -FilePath $script:adb `
        -ArgumentList @('-s', $script:Serial, 'reboot') `
        -WindowStyle Hidden -PassThru
    if (-not $client.WaitForExit(30000)) {
        $client.Kill()
        $client.WaitForExit()
    }
}

function Wait-ForBootOrRelaunchAvd {
    try {
        Wait-ForDevice -TimeoutSeconds 75 -WaitForBoot
        return
    } catch {
        Write-Warning "O AVD $script:Serial ainda não concluiu o boot; verificando se o guest segue online."
    }

    $devices = & $script:adb devices
    $isOnline = ($devices -join [Environment]::NewLine) -match "(?m)^$([regex]::Escape($script:Serial))\s+device\b"
    if ($isOnline) {
        Wait-ForDevice -TimeoutSeconds 165 -WaitForBoot
        return
    }

    Write-Warning "O AVD $script:Serial saiu do ADB após o reboot; iniciando a mesma imagem LIBERTA com dados preservados."
    $port = [int]$script:Serial.Substring('emulator-'.Length)
    $launch = Start-Process -FilePath $script:emulator `
        -ArgumentList @('-avd', $script:avdName, '-port', "$port", '-no-window', '-no-snapshot') `
        -WindowStyle Hidden -PassThru
    Write-Output "Recuperação do AVD $script:avdName iniciada (PID $($launch.Id)); aguardando boot completo."
    Wait-ForDevice -TimeoutSeconds 240 -WaitForBoot
}

function Get-UiTree {
    $script:uiSequence++
    $remote = "/sdcard/liberta-mission012-$($script:uiSequence).xml"
    $local = Join-Path $script:buildDir "mission012-ui-$($script:uiSequence).xml"
    for ($attempt = 0; $attempt -lt 4; $attempt++) {
        $dump = Invoke-Device @('shell', 'uiautomator', 'dump', $remote)
        if (($dump.Output -join ' ') -match 'null root node') {
            Start-Sleep -Seconds 2
            continue
        }
        $pull = Invoke-Device @('pull', $remote, $local)
        if ($pull.ExitCode -eq 0 -and (Test-Path -LiteralPath $local)) {
            try {
                $tree = [xml](Get-Content -LiteralPath $local -Encoding UTF8 -Raw)
                $systemUiWait = $tree.SelectSingleNode('//node[@resource-id="android:id/aerr_wait"]')
                if ($systemUiWait) {
                    Tap-UiNode $systemUiWait
                    Start-Sleep -Seconds 3
                    continue
                }
                $bluetoothCrashTitle = $tree.SelectSingleNode('//node[@resource-id="android:id/alertTitle"]')
                if ($bluetoothCrashTitle -and $bluetoothCrashTitle.GetAttribute('text') -eq 'Bluetooth keeps stopping') {
                    $closeBluetooth = $tree.SelectSingleNode('//node[@resource-id="android:id/aerr_close"]')
                    if ($closeBluetooth) {
                        Tap-UiNode $closeBluetooth
                        Start-Sleep -Seconds 2
                        continue
                    }
                }
                return $tree
            } catch { }
        }
        Start-Sleep -Seconds 2
    }
    throw 'Não foi possível ler a árvore de acessibilidade do AVD.'
}

function Tap-UiNode {
    param([System.Xml.XmlNode]$Node)
    if (-not $Node -or $Node.GetAttribute('clickable') -ne 'true') {
        throw 'A ação de interface esperada não está clicável.'
    }
    $bounds = [regex]::Matches($Node.GetAttribute('bounds'), '\d+') | ForEach-Object { [int]$_.Value }
    if ($bounds.Count -ne 4) { throw 'A ação de interface não possui limites válidos.' }
    $x = [int](($bounds[0] + $bounds[2]) / 2)
    $y = [int](($bounds[1] + $bounds[3]) / 2)
    $result = Invoke-Device @('shell', 'input', 'tap', "$x", "$y")
    if ($result.ExitCode -ne 0) { throw 'O toque automatizado no AVD falhou.' }
    Start-Sleep -Milliseconds 900
}

function Get-OperationalLog {
    $result = Invoke-Device @('shell', 'run-as', $script:packageName, 'cat', 'files/operational-diagnostics.log')
    if ($result.ExitCode -ne 0) { return '' }
    return ($result.Output -join "`n")
}

function Add-MissionResult {
    param(
        [string]$Stage,
        [int]$Cycle,
        [string]$Metric,
        [long]$Milliseconds,
        [string]$Result = 'pass'
    )
    [pscustomobject]@{
        timestamp_utc = (Get-Date).ToUniversalTime().ToString('o')
        avd = $script:avdName
        api = $script:api
        stage = $Stage
        cycle = $Cycle
        metric = $Metric
        milliseconds = $Milliseconds
        result = $Result
    } | Export-Csv -LiteralPath $script:resultsFile -NoTypeInformation -Append
}

function Wait-ForValidatedNetwork {
    param([int]$TimeoutSeconds = 180)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $result = Invoke-Device @('shell', 'dumpsys', 'connectivity')
        $lines = $result.Output | ForEach-Object { [string]$_ }
        $physicalValidated = @($lines | Where-Object {
            $_ -match '(?i)VALIDATED' -and $_ -match '(?i)TRANSPORT_(WIFI|CELLULAR)|Transport: (WIFI|CELLULAR)|\bWIFI\b|\bCELLULAR\b'
        })
        if ($result.ExitCode -eq 0 -and $physicalValidated.Count -gt 0) { return }
        Start-Sleep -Seconds 2
    }
    throw "O Android não publicou rede física Wi-Fi/celular validada em $TimeoutSeconds segundos."
}

function Wait-ForTunnel {
    param([int]$TimeoutSeconds = 90)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $result = Invoke-Device @('shell', 'ip', 'address', 'show', 'tun0')
        if ($result.ExitCode -eq 0 -and ($result.Output -join "`n") -match 'tun0:') { return }
        Start-Sleep -Seconds 3
    }
    throw "A interface VPN tun0 não apareceu em $TimeoutSeconds segundos."
}

function Start-LibertaAndConsent {
    $launch = Invoke-Device @('shell', 'monkey', '-p', $script:packageName, '1')
    if ($launch.ExitCode -ne 0) { throw 'Não foi possível abrir o LIBERTA no AVD.' }

    for ($attempt = 0; $attempt -lt 18; $attempt++) {
        Start-Sleep -Seconds 2
        $tree = Get-UiTree
        $counter = $tree.SelectSingleNode('//node[contains(@resource-id,"tvStepCounter")]')
        if ($counter) {
            $step = $counter.GetAttribute('text')
            if ($step -match 'Passo 1 de 4|Passo 2 de 4|Passo 4 de 4') {
                Tap-UiNode ($tree.SelectSingleNode('//node[contains(@resource-id,"btnStepPrimary")]'))
                continue
            }
            if ($step -match 'Passo 3 de 4') {
                $skip = $tree.SelectSingleNode('//node[contains(@resource-id,"btnStepSecondary")]')
                if ($skip) { Tap-UiNode $skip }
                else { Tap-UiNode ($tree.SelectSingleNode('//node[contains(@resource-id,"btnStepPrimary")]')) }
                continue
            }
        }

        $texts = @($tree.SelectNodes('//node[@text != ""]') | ForEach-Object { $_.GetAttribute('text') })
        $textBlock = $texts -join "`n"
        if ($textBlock -match 'Connection request|wants to set up a VPN connection') {
            $allow = $tree.SelectSingleNode('//node[@text="OK"]')
            if (-not $allow) { $allow = $tree.SelectSingleNode('//node[@resource-id="android:id/button1"]') }
            Tap-UiNode $allow
            continue
        }
        $noPin = $tree.SelectSingleNode('//node[@text="Ativar agora sem PIN"]')
        if ($noPin) { Tap-UiNode $noPin; continue }

        $statusTitle = $tree.SelectSingleNode('//node[contains(@resource-id,"tvStatusTitle")]')
        if ($statusTitle) {
            $protectionAction = $tree.SelectSingleNode('//node[contains(@resource-id,"btnMainProtectionAction")]')
            if ($protectionAction -and $protectionAction.GetAttribute('text') -match '^(Desativar|Solicitar|Gerenciar)') {
                return
            }
            if ($textBlock -match 'Nenhum PIN configurado') {
                $activate = $tree.SelectSingleNode('//node[contains(@resource-id,"btnMainProtectionAction")]')
                if ($activate -and $activate.GetAttribute('text') -match '^Ativar') {
                    Tap-UiNode $activate
                    continue
                }
            } else {
                throw 'O AVD possui pessoa de confiança/PIN configurado; use um AVD isolado sem PIN para esta suíte.'
            }
        }
    }
    throw 'O fluxo de configuração/consentimento VPN não terminou no AVD.'
}

function Wait-ForTunnelDown {
    param([int]$TimeoutSeconds = 30)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $result = Invoke-Device @('shell', 'ip', 'address', 'show', 'tun0')
        if ($result.ExitCode -ne 0 -or ($result.Output -join "`n") -notmatch 'tun0:') { return }
        Start-Sleep -Seconds 2
    }
    throw "A VPN do LIBERTA não encerrou em $TimeoutSeconds segundos."
}

function Stop-LibertaProtection {
    $null = Invoke-Device @('shell', 'monkey', '-p', $script:packageName, '1')
    Start-Sleep -Seconds 2
    $tree = Get-UiTree
    $button = $tree.SelectSingleNode('//node[contains(@resource-id,"btnMainProtectionAction")]')
    if (-not $button) { throw 'O painel do LIBERTA não expõe o estado da proteção.' }

    $action = $button.GetAttribute('text')
    if ($action -match '^Ativar') {
        Wait-ForTunnelDown
        return
    }
    if ($action -notmatch '^Desativar') {
        throw "Estado inesperado ao encerrar a VPN de teste: $action"
    }

    Tap-UiNode $button
    $dialog = Get-UiTree
    $confirm = $dialog.SelectSingleNode('//node[@resource-id="android:id/button1"]')
    if (-not $confirm) { $confirm = $dialog.SelectSingleNode('//node[@text="Desativar proteção"]') }
    if (-not $confirm) { throw 'O diálogo de desativação do LIBERTA não foi encontrado.' }
    Tap-UiNode $confirm
    Wait-ForTunnelDown
}

function Test-DnsAndAllowedHttp {
    $blockedWatch = [Diagnostics.Stopwatch]::StartNew()
    $blocked = Invoke-Device @('shell', 'ping', '-c', '1', '-W', '3', $script:blockedTestDomain)
    $blockedWatch.Stop()
    $blockedText = $blocked.Output -join "`n"
    if ($blockedText -notmatch '(?i)unknown host|name or service not known') {
        throw "$script:blockedTestDomain não foi bloqueado pelo DNS local."
    }
    Write-Output ("BLOQUEADO $script:blockedTestDomain ({0}ms)" -f $blockedWatch.ElapsedMilliseconds)

    $allowed = Invoke-Device @('shell', 'ping', '-c', '1', '-W', '3', $script:allowedTestDomain)
    $allowedText = $allowed.Output -join "`n"
    if ($allowedText -notmatch '(?m)^PING .+\([0-9a-fA-F:.]+\)') {
        throw "$script:allowedTestDomain não resolveu durante o teste do túnel."
    }
    $resolvedLine = ($allowed.Output | Where-Object { $_ -match '^PING ' } | Select-Object -First 1)
    Write-Output "PERMITIDO $resolvedLine (ICMP pode não responder na rede virtual)"

    $request = "printf 'GET / HTTP/1.0\r\nHost: $script:allowedTestDomain\r\nConnection: close\r\n\r\n' | toybox nc -w 6 $script:allowedTestDomain 80"
    $http = Invoke-Device @('shell', $request)
    $httpText = $http.Output -join "`n"
    if ($httpText -notmatch '(?m)^HTTP/1\.[01]\s+[23]\d\d\b') {
        throw "A conexão HTTP permitida a $script:allowedTestDomain não retornou status 2xx/3xx."
    }
    Write-Output (($http.Output | Where-Object { $_ -match '^HTTP/' } | Select-Object -First 1))
}

function Test-AllowedHttps {
    $instrument = Invoke-Device @(
        'shell', 'am', 'instrument', '-w', '-r',
        'br.com.gouveatech.liberta.test/androidx.test.runner.AndroidJUnitRunner'
    )
    $instrumentText = $instrument.Output -join "`n"
    if ($instrument.ExitCode -ne 0 -or $instrumentText -notmatch '(?m)^OK \(1 test\)' -or
        $instrumentText -match '(?m)^FAILURES!!!|INSTRUMENTATION_FAILED') {
        throw "O teste instrumentado DNS/HTTPS falhou no AVD: $instrumentText"
    }
    Write-Output 'HTTPS permitido e canário DNS executados pelo teste instrumentado no AVD.'
}

function Stop-LibertaIfStartedByThisRun {
    if ($script:initialVpnActive -or $script:originalAlwaysOn -eq $script:packageName) { return }
    try {
        Stop-LibertaProtection
        Write-Output 'A VPN temporária ficou desativada, conforme o estado inicial do AVD.'
    } catch {
        Write-Warning "Falha ao restaurar estado inicial da VPN do AVD: $($_.Exception.Message)"
    }
}

$deviceList = & $adb devices -l
if (($deviceList -join [Environment]::NewLine) -notmatch "(?m)^$([regex]::Escape($Serial))\s+device\b") {
    throw "Serial $Serial não está online no ADB. Nenhum outro dispositivo será usado."
}
$avdName = ((Invoke-Device @('shell', 'getprop', 'ro.boot.qemu.avd_name')).Output -join '').Trim()
$script:avdName = $avdName
if ($avdName -notmatch '^liberta_api(35|36)$') {
    throw "Serial $Serial pertence ao AVD '$avdName', não a um AVD isolado do LIBERTA."
}
$api = ((Invoke-Device @('shell', 'getprop', 'ro.build.version.sdk')).Output -join '').Trim()
if ($api -notin @('35', '36')) { throw "API $api não está prevista nesta missão." }
$initialTun = Invoke-Device @('shell', 'ip', 'address', 'show', 'tun0')
$initialVpnActive = $initialTun.ExitCode -eq 0 -and ($initialTun.Output -join "`n") -match 'tun0:'
$script:initialVpnActive = $initialVpnActive

$originalWifi = Get-Setting 'global' 'wifi_on'
$originalDnsMode = Get-Setting 'global' 'private_dns_mode'
$originalDnsSpecifier = Get-Setting 'global' 'private_dns_specifier'
$originalAlwaysOn = Get-Setting 'secure' 'always_on_vpn_app'
$originalLockdown = Get-Setting 'secure' 'always_on_vpn_lockdown'
$script:originalAlwaysOn = $originalAlwaysOn
if ($originalAlwaysOn -and $originalAlwaysOn -ne 'null' -and $originalAlwaysOn -ne $packageName) {
    throw "Outro pacote já está configurado como Always-on ($originalAlwaysOn); nenhum ajuste foi aplicado."
}

try {
    $install = Invoke-Device @('install', '-r', $apk)
    if ($install.ExitCode -ne 0) { throw "Instalação do APK falhou: $($install.Output -join ' ')" }
    $testInstall = Invoke-Device @('install', '-r', $testApk)
    if ($testInstall.ExitCode -ne 0) { throw "Instalação do APK instrumentado falhou: $($testInstall.Output -join ' ')" }
    Write-Output "APK instalado no $avdName (API $api), sem limpar dados do AVD."

    if ($originalWifi -ne '1') {
        $null = Invoke-Device @('shell', 'svc', 'wifi', 'enable')
        Start-Sleep -Seconds 5
    }
    Set-Setting 'global' 'private_dns_mode' 'opportunistic'
    Restore-Setting 'global' 'private_dns_specifier' 'null'

    $startupClock = [Diagnostics.Stopwatch]::StartNew()
    Wait-ForValidatedNetwork
    $networkReadyAtStartMs = $startupClock.ElapsedMilliseconds
    Start-LibertaAndConsent
    Wait-ForTunnel
    $startupTunnelMs = $startupClock.ElapsedMilliseconds
    Write-Output 'Ativação e interface tun0 confirmadas.'
    Test-DnsAndAllowedHttp
    Test-AllowedHttps
    Add-MissionResult -Stage 'startup' -Cycle 0 -Metric 'test_start_to_validated_network' -Milliseconds $networkReadyAtStartMs
    Add-MissionResult -Stage 'startup' -Cycle 0 -Metric 'test_start_to_tunnel_and_allowed_http_https' -Milliseconds $startupClock.ElapsedMilliseconds

    $null = Invoke-Device @('shell', 'svc', 'wifi', 'disable')
    Start-Sleep -Seconds 6
    $offlineLog = Get-OperationalLog
    if ($offlineLog -notmatch '\|NETWORK_DOWN\||\|NETWORK_STATE\|0\|.*\|NO_NETWORK\|') {
        throw 'A perda temporária de Wi-Fi não apareceu no diagnóstico operacional.'
    }
    $null = Invoke-Device @('shell', 'svc', 'wifi', 'enable')
    Wait-ForValidatedNetwork
    $recoveryClock = [Diagnostics.Stopwatch]::StartNew()
    $recovered = $false
    $recoveryDeadline = (Get-Date).AddSeconds(75)
    while ((Get-Date) -lt $recoveryDeadline) {
        $probe = Invoke-Device @('shell', 'ping', '-c', '1', '-W', '3', $allowedTestDomain)
        if (($probe.Output -join "`n") -match '(?m)^PING .+\([0-9a-fA-F:.]+\)') { $recovered = $true; break }
        Start-Sleep -Seconds 5
    }
    if (-not $recovered) { throw 'DNS permitido não se recuperou após a restauração do Wi-Fi.' }
    $dnsRecoveryMs = $recoveryClock.ElapsedMilliseconds
    $recoveryLog = Get-OperationalLog
    if ($recoveryLog -notmatch '\|NETWORK_UP\|') { throw 'NETWORK_UP não apareceu após recuperar o Wi-Fi.' }
    Test-DnsAndAllowedHttp
    Test-AllowedHttps
    Add-MissionResult -Stage 'wifi_recovery' -Cycle 0 -Metric 'validated_network_to_allowed_dns_http_https' -Milliseconds $recoveryClock.ElapsedMilliseconds
    Write-Output ("Alternância Wi-Fi: DNS resolvido em {0}ms; HTTP/HTTPS permitidos responderam." -f $dnsRecoveryMs)

    Set-Setting 'global' 'private_dns_mode' 'hostname'
    Set-Setting 'global' 'private_dns_specifier' 'dns.invalid'
    Stop-LibertaProtection
    Start-LibertaAndConsent
    Wait-ForTunnel
    $privateDnsConfirmed = $false
    $privateDnsDeadline = (Get-Date).AddSeconds(30)
    while ((Get-Date) -lt $privateDnsDeadline) {
        $privateDnsUi = (Get-UiTree).SelectNodes('//node[@text != ""]') | ForEach-Object { $_.GetAttribute('text') }
        $privateDnsLog = Get-OperationalLog
        if (($privateDnsUi -join "`n") -match 'limitada|DNS privado do Android' -and
            $privateDnsLog -match '\|PRIVATE_DNS_WARNING\|') {
            $privateDnsConfirmed = $true
            break
        }
        Start-Sleep -Seconds 2
    }
    if (-not $privateDnsConfirmed) {
        throw 'DNS privado estrito não produziu o estado degradado e o evento local esperado.'
    }
    Write-Output 'DNS privado estrito: estado degradado e aviso local confirmados.'
    Stop-LibertaProtection
    Restore-Setting 'global' 'private_dns_mode' $originalDnsMode
    Restore-Setting 'global' 'private_dns_specifier' $originalDnsSpecifier
    Start-LibertaAndConsent
    Wait-ForTunnel
    $recoveredTexts = (Get-UiTree).SelectNodes('//node[@text != ""]') | ForEach-Object { $_.GetAttribute('text') }
    if (($recoveredTexts -join "`n") -match 'DNS privado do Android') {
        throw 'A interface continuou indicando DNS privado incompatível após restaurar a configuração original.'
    }
    Test-DnsAndAllowedHttp
    Test-AllowedHttps

    Set-Setting 'secure' 'always_on_vpn_app' $packageName
    Set-Setting 'secure' 'always_on_vpn_lockdown' '0'
    if ((Get-Setting 'secure' 'always_on_vpn_app') -ne $packageName -or
        (Get-Setting 'secure' 'always_on_vpn_lockdown') -ne '0') {
        throw 'Always-on não foi configurado no AVD com Lockdown desligado.'
    }
    for ($cycle = 1; $cycle -le $RebootCycles; $cycle++) {
        $bootClock = [Diagnostics.Stopwatch]::StartNew()
        Invoke-GuestReboot
        Wait-ForBootOrRelaunchAvd
        Wait-ForValidatedNetwork
        $networkAvailableMs = $bootClock.ElapsedMilliseconds
        $recoveryClock = [Diagnostics.Stopwatch]::StartNew()
        Wait-ForTunnel
        $tunnelRecoveryMs = $recoveryClock.ElapsedMilliseconds
        Test-DnsAndAllowedHttp
        Test-AllowedHttps
        $effectiveRecoveryMs = $recoveryClock.ElapsedMilliseconds
        $log = Get-OperationalLog
        $startLine = $log -split "`n" | Where-Object { $_ -match '\|SERVICE_START\|' } | Select-Object -Last 1
        $tunnelLine = $log -split "`n" | Where-Object { $_ -match '\|TUNNEL_UP\|' } | Select-Object -Last 1
        if (-not $startLine -or -not $tunnelLine -or
            $startLine.Split('|')[2] -ne $tunnelLine.Split('|')[2]) {
            throw "O diagnóstico não confirmou uma nova sessão completa após o reboot $cycle."
        }
        Add-MissionResult -Stage 'reboot' -Cycle $cycle -Metric 'reboot_to_validated_network' -Milliseconds $networkAvailableMs
        Add-MissionResult -Stage 'reboot' -Cycle $cycle -Metric 'validated_network_to_tunnel' -Milliseconds $tunnelRecoveryMs
        Add-MissionResult -Stage 'reboot' -Cycle $cycle -Metric 'validated_network_to_dns_http_https_recovered' -Milliseconds $effectiveRecoveryMs
        Write-Output ("Always-on ciclo {0}: rede validada após {1}s; túnel após mais {2}ms; DNS/HTTP/HTTPS recuperados após mais {3}ms." -f $cycle, [int]($networkAvailableMs / 1000), $tunnelRecoveryMs, $effectiveRecoveryMs)
    }

    if ($SoakHours -gt 0) {
        # am instrument force-stops the target package. Re-activate the VPN
        # after the final HTTPS instrumentation run, before measuring a
        # continuous soak. Periodic probes intentionally avoid instrumentation.
        Start-LibertaAndConsent
        Wait-ForTunnel
        $soakDeadline = (Get-Date).AddHours($SoakHours)
        $probeNumber = 0
        while ((Get-Date) -lt $soakDeadline) {
            $probeNumber++
            $soakClock = [Diagnostics.Stopwatch]::StartNew()
            try {
                Wait-ForValidatedNetwork -TimeoutSeconds 30
                Wait-ForTunnel -TimeoutSeconds 30
                Test-DnsAndAllowedHttp
                Add-MissionResult -Stage 'soak' -Cycle $probeNumber -Metric 'periodic_dns_http_probe' -Milliseconds $soakClock.ElapsedMilliseconds
                Write-Output ("Ensaio prolongado #{0}: túnel/DNS/HTTP disponíveis; {1}ms." -f $probeNumber, $soakClock.ElapsedMilliseconds)
            } catch {
                Add-MissionResult -Stage 'soak' -Cycle $probeNumber -Metric 'periodic_dns_http_probe' -Milliseconds $soakClock.ElapsedMilliseconds -Result 'fail'
                throw
            }
            $remaining = ($soakDeadline - (Get-Date)).TotalSeconds
            if ($remaining -gt 0) { Start-Sleep -Seconds ([Math]::Min(600, [int]$remaining)) }
        }
    }

    $finalLog = Get-OperationalLog
    if ($finalLog -match '(?i)blocked\.example|developer\.android\.com|https?://') {
        throw 'O diagnóstico operacional contém nome de domínio ou URL; falha de privacidade.'
    }
    Write-Output 'Privacidade: diagnóstico local sem domínios, URLs ou histórico.'
    Write-Output 'RESULTADO: smoke, conectividade, DNS privado e Always-on concluídos.'
}
finally {
    Wait-ForDevice -TimeoutSeconds 90
    Restore-Setting 'global' 'private_dns_mode' $originalDnsMode
    Restore-Setting 'global' 'private_dns_specifier' $originalDnsSpecifier
    Restore-Setting 'secure' 'always_on_vpn_app' $originalAlwaysOn
    Restore-Setting 'secure' 'always_on_vpn_lockdown' $originalLockdown
    if ($originalWifi -eq '0') { $null = Invoke-Device @('shell', 'svc', 'wifi', 'disable') }
    else { $null = Invoke-Device @('shell', 'svc', 'wifi', 'enable') }
    Stop-LibertaIfStartedByThisRun
}
