# Tạo issue GitHub cho các use case trong doc/issues/issues.json (nguồn: doc/use-case-va-man-hinh.md).
# Cách dùng (Windows PowerShell 5.1):
#   $env:GITHUB_TOKEN = '<token có quyền Issues: write>'
#   .\code\tools\create-issues.ps1 -DryRun     # xem trước, không gọi API
#   .\code\tools\create-issues.ps1             # tạo thật
# GitHub username của từng thành viên nằm trong $Assignees (khớp bảng ở README.md).
param(
  [string]$Repo = 'teamdung/Bshoes-SD004',
  [switch]$DryRun
)

$Assignees = @{
  'Dũng'   = 'teamdung'
  'Hiếu'   = 'hieutrinhminh2512'
  'Ngọc'   = 'hoanglebaongoc2826-rgb'
  'Trường' = 'truongdx322002-maker'
}
$Branches = @{
  'san-pham'  = 'feature/02-san-pham-kho'
  'tai-khoan' = 'feature/01-auth-nhan-vien'
  'mua-hang'  = 'feature/03-ban-hang-thong-ke'
  'doi-tra'   = 'feature/04-storefront-tra-hang'
  'quy-trinh' = 'feature/04-storefront-tra-hang'
}
$Labels = @{
  'use-case'           = '5319e7'
  'feature:san-pham'   = '1d76db'
  'feature:tai-khoan'  = '0e8a16'
  'feature:mua-hang'   = 'fbca04'
  'feature:doi-tra'    = 'd93f0b'
  'feature:quy-trinh'  = '5a5a5a'
  'trang-thai:da-co'   = 'c5def5'
  'trang-thai:mot-phan'= 'fef2c0'
  'trang-thai:ke-hoach'= 'f9d0c4'
}
$StatusLabel = @{ 'Đã có' = 'trang-thai:da-co'; 'Một phần' = 'trang-thai:mot-phan'; 'Kế hoạch' = 'trang-thai:ke-hoach' }

$root = Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$items = Get-Content (Join-Path $root 'doc\issues\issues.json') -Raw -Encoding UTF8 | ConvertFrom-Json

if (-not $DryRun) {
  if (-not $env:GITHUB_TOKEN) { throw 'Chưa đặt $env:GITHUB_TOKEN' }
  $missing = $Assignees.GetEnumerator() | Where-Object { -not $_.Value } | ForEach-Object { $_.Key }
  if ($missing) { throw "Chưa điền GitHub username cho: $($missing -join ', ')" }
}
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$headers = @{ Authorization = "Bearer $env:GITHUB_TOKEN"; Accept = 'application/vnd.github+json'; 'User-Agent' = 'bshoes-create-issues' }
$api = "https://api.github.com/repos/$Repo"

function Send-Json($method, $url, $obj) {
  $bytes = [Text.Encoding]::UTF8.GetBytes(($obj | ConvertTo-Json -Depth 5))
  Invoke-RestMethod -Method $method -Uri $url -Headers $headers -Body $bytes -ContentType 'application/json; charset=utf-8'
}

if (-not $DryRun) {
  $existing = (Invoke-RestMethod -Uri "$api/labels?per_page=100" -Headers $headers) | ForEach-Object { $_.name }
  foreach ($l in $Labels.Keys) {
    if ($existing -notcontains $l) { Send-Json 'Post' "$api/labels" @{ name = $l; color = $Labels[$l] } | Out-Null }
  }
}

$result = @()
foreach ($i in $items) {
  $branch = $Branches[$i.group]
  $done = ($i.done | ForEach-Object { "- [ ] $_" }) -join "`n"
  $dep = if ($i.depends) { $i.depends } else { 'Không' }
  $body = @"
**Use case:** $($i.uc) — $($i.title)
**Phụ trách:** $($i.member)
**Nhánh:** ``$branch``
**Màn hình:** $($i.screens) (xem doc/use-case-va-man-hinh.md)
**Trạng thái hiện tại:** $($i.status)
**Phụ thuộc:** $dep

### Phạm vi
$($i.scope)

### Tiêu chí hoàn thành
$done
- [ ] Build + test backend/frontend đều xanh

### Luật commit (README.md — Luật làm việc)
- Đầu phiên và trước khi commit: ``git pull --rebase origin $branch`` rồi ``git merge origin/main``
- Chỉ commit trên ``$branch``, chỉ việc thuộc **$($i.uc)**. Không commit vào ``main``
- Message: ``<loai>($($i.uc)): <mo ta> #<số issue này>``, commit bằng tên/email của bạn (không ghi công Claude)
- Xong: PR ``$branch`` → ``main``, mô tả ghi ``Closes #<số issue này>``
"@
  $payload = @{
    title  = "[$($i.uc)] $($i.title)"
    body   = $body
    labels = @('use-case', "feature:$($i.group)", $StatusLabel[$i.status])
  }
  if ($Assignees[$i.member]) { $payload.assignees = @($Assignees[$i.member]) }

  if ($DryRun) {
    Write-Output "---- $($payload.title)  ->  $($i.member) | $($payload.labels -join ', ')"
  } else {
    $r = Send-Json 'Post' "$api/issues" $payload
    $result += [pscustomobject]@{ UC = $i.uc; Issue = "#$($r.number)"; Member = $i.member; Url = $r.html_url }
  }
}
if ($result) { $result | Format-Table -AutoSize }
