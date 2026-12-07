# Dựng (lại) một CSDL SQL Server riêng từ code/sqlBshoes.sql để chạy test tích hợp,
# không đụng tới CSDL BShoes đang dùng. Bỏ qua các lệnh CREATE DATABASE / USE trong script.
# #205: bỏ cả batch chỉ gồm lệnh mức CSDL (khối "IF DB_ID('BShoes') ... DROP DATABASE BShoes" ở đầu
# sqlBshoes.sql đã từng xóa mất CSDL dev BShoes thật). Batch lẫn lệnh CSDL với bảng / dữ liệu → dừng
# trước khi chạy bất cứ gì.
# Dừng ngay và báo batch lỗi nếu SQL hỏng (trước đây lỗi bị nuốt, CSDL thiếu bảng mà vẫn báo xong).
# Cách dùng (Windows PowerShell 5.1):
#   .\code\tools\tao-csdl-test.ps1                       # tạo BShoes_UCDT_Test
#   .\code\tools\tao-csdl-test.ps1 -Db BShoes_Test_Cua_Toi -Password 123
# Sau đó: cd code/backend; .\mvnw.cmd test -Dtest=TraHangDbIT -Dbshoes.it=true -Dbshoes.it.db=<Db>
param(
  [string]$Db = 'BShoes_UCDT_Test',
  [string]$Server = 'localhost,1433',
  [string]$User = 'sa',
  [string]$Password = '123',
  [string]$SqlFile = ''          # mặc định code\sqlBshoes.sql (tham số để test công cụ)
)

$ErrorActionPreference = 'Stop'
if ($Db -eq 'BShoes') { throw 'Không dùng script này cho CSDL BShoes chính.' }
$root = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
if (-not $SqlFile) { $SqlFile = Join-Path $root 'code\sqlBshoes.sql' }
$sql = [IO.File]::ReadAllText($SqlFile, [Text.Encoding]::UTF8)
if ($sql -match '(?m)^\s*(<<<<<<<|>>>>>>>)|=======\s*CONSTRAINT') {
  throw 'code/sqlBshoes.sql còn dấu xung đột merge (<<<<<<< / ======= / >>>>>>>). Sửa file trước.'
}
$strip = '(?im)^\s*(USE\s+\w+|CREATE\s+DATABASE\s+\w+)\s*;?\s*$'
$lenhCsdl = '(?i)\b(CREATE|ALTER|DROP)\s+DATABASE\b|(?im)^\s*USE\s+\w+'
$lenhBang = '(?i)\b(CREATE\s+TABLE|ALTER\s+TABLE|INSERT\s+INTO|UPDATE\s+\w|DELETE\s+FROM|CREATE\s+(UNIQUE\s+)?(NONCLUSTERED\s+)?INDEX|CREATE\s+(VIEW|PROC|PROCEDURE|FUNCTION|TRIGGER))\b'

# Chuẩn bị hết batch TRƯỚC khi đụng vào SQL Server: lệnh mức CSDL không bao giờ được chạy.
$batches = @()
$boQua = 0
foreach ($b in [regex]::Split($sql, '(?im)^\s*GO\s*$')) {
  $b = ($b -replace $strip, '').Trim()
  if (-not $b) { continue }
  $chu = [regex]::Replace($b, '(?s)/\*.*?\*/|--[^\r\n]*', '')   # bỏ chú thích trước khi xét
  if ($chu -match $lenhCsdl) {
    if ($chu -match $lenhBang) {
      $dau = (($b -split "`n") | Select-Object -First 2) -join ' '
      throw "Batch lẫn lệnh mức CSDL (CREATE / ALTER / DROP DATABASE, USE) với lệnh bảng / dữ liệu — tách bằng GO rồi chạy lại. Chưa chạy gì.`n  -> $dau"
    }
    $boQua++
    continue
  }
  $batches += $b
}

$base = "Server=$Server;User Id=$User;Password=$Password;TrustServerCertificate=True"
$m = New-Object System.Data.SqlClient.SqlConnection "$base;Database=master"
$m.Open()
$c = $m.CreateCommand()
$c.CommandText = "IF DB_ID('$Db') IS NOT NULL BEGIN ALTER DATABASE [$Db] SET SINGLE_USER WITH ROLLBACK IMMEDIATE; DROP DATABASE [$Db]; END; CREATE DATABASE [$Db];"
$c.ExecuteNonQuery() | Out-Null
$m.Close()

$t = New-Object System.Data.SqlClient.SqlConnection "$base;Database=$Db"
$t.Open()
$n = 0
try {
  foreach ($b in $batches) {
    $cmd = $t.CreateCommand()
    $cmd.CommandText = $b
    $cmd.CommandTimeout = 120
    try {
      $cmd.ExecuteNonQuery() | Out-Null
    } catch {
      $dau = (($b -split "`n") | Select-Object -First 2) -join ' '
      $loi = if ($_.Exception.InnerException) { $_.Exception.InnerException.Message } else { $_.Exception.Message }
      throw "Batch $($n + 1) lỗi: $loi`n  -> $dau"
    }
    $n++
  }
} finally {
  $t.Close()
}
Write-Output "Đã tạo $Db ($n batch, bỏ qua $boQua batch lệnh mức CSDL)."
