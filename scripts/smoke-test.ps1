#Requires -Version 5.1
<#
.SYNOPSIS
    Smoke-tests the REST Learning Lab API.
.DESCRIPTION
    Exercises health, authors, book list/create/read/update, 404, and delete
    against a running server. Start the server first with: mvn spring-boot:run
.EXAMPLE
    .\scripts\smoke-test.ps1
.EXAMPLE
    .\scripts\smoke-test.ps1 -BaseUrl http://localhost:9090
#>
param(
    [string]$BaseUrl = "http://localhost:8080"
)

$ErrorActionPreference = "Stop"

function Show-Result {
    param([string]$Label, $Response)
    Write-Host ("{0}: {1}" -f $Label, [int]$Response.StatusCode) -ForegroundColor Green
}

Write-Host "== REST Learning Lab smoke test ==" -ForegroundColor Cyan
Write-Host "Base URL: $BaseUrl`n"

$health = Invoke-WebRequest -Uri "$BaseUrl/actuator/health" -UseBasicParsing
Show-Result "GET /actuator/health" $health

$authorsResponse = Invoke-WebRequest -Uri "$BaseUrl/api/authors" -UseBasicParsing
Show-Result "GET /api/authors" $authorsResponse
$authors = $authorsResponse.Content | ConvertFrom-Json
Write-Host ("  authors: {0}" -f $authors.Count)
$authorId = $authors[0].id
Write-Host ("  using authorId={0}" -f $authorId)

$list = Invoke-WebRequest -Uri "$BaseUrl/api/books" -UseBasicParsing
Show-Result "GET /api/books" $list
$books = $list.Content | ConvertFrom-Json
Write-Host ("  books: {0}" -f $books.Count)

$isbn = "978-1" + (Get-Random -Minimum 100000000 -Maximum 999999999)
$createBody = @{
    isbn          = $isbn
    title         = "Smoke Test Book"
    authorId      = $authorId
    publishedYear = 2024
} | ConvertTo-Json

$created = Invoke-WebRequest -Uri "$BaseUrl/api/books" -Method Post `
    -ContentType "application/json" -Body $createBody -UseBasicParsing
Show-Result "POST /api/books" $created
$book = $created.Content | ConvertFrom-Json
Write-Host ("  id={0} isbn={1} authorUrl={2}" -f $book.id, $book.isbn, $book.authorUrl)
Write-Host ("  Location: {0}" -f $created.Headers["Location"])

$fetched = Invoke-WebRequest -Uri "$BaseUrl/api/books/$($book.id)" -UseBasicParsing
Show-Result "GET /api/books/$($book.id)" $fetched

$authorBooks = Invoke-WebRequest -Uri "$BaseUrl/api/authors/$authorId/books" -UseBasicParsing
Show-Result "GET /api/authors/$authorId/books" $authorBooks

$updateBody = @{
    isbn          = $isbn
    title         = "Smoke Test Book (updated)"
    authorId      = $authorId
    publishedYear = 2024
} | ConvertTo-Json

$updated = Invoke-WebRequest -Uri "$BaseUrl/api/books/$($book.id)" -Method Put `
    -ContentType "application/json" -Body $updateBody -UseBasicParsing
Show-Result "PUT /api/books/$($book.id)" $updated

try {
    Invoke-WebRequest -Uri "$BaseUrl/api/books/999999" -UseBasicParsing | Out-Null
    Write-Host "GET missing book: expected 404 but got success" -ForegroundColor Red
    exit 1
}
catch {
    $status = [int]$_.Exception.Response.StatusCode
    if ($status -eq 404) {
        Write-Host "GET missing book: 404 (expected)" -ForegroundColor Green
    }
    else {
        Write-Host "GET missing book: $status (expected 404)" -ForegroundColor Red
        exit 1
    }
}

$deleted = Invoke-WebRequest -Uri "$BaseUrl/api/books/$($book.id)" -Method Delete -UseBasicParsing
Show-Result "DELETE /api/books/$($book.id)" $deleted

Write-Host "`nSmoke test complete." -ForegroundColor Cyan
