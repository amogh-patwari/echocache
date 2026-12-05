$uri = "http://localhost:8080/api/chat"

function Ask($p) {
    $body = @{ prompt = $p } | ConvertTo-Json
    for ($i = 0; $i -lt 3; $i++) {
        try { return Invoke-RestMethod -Method Post -Uri $uri -ContentType 'application/json' -Body $body }
        catch { Start-Sleep -Seconds 3 }
    }
    return [pscustomobject]@{ source = "ERROR"; latencyMs = 0 }
}

$prompts = @(
    "What is a hash map?", "Explain how DNS works", "What is the difference between a process and a thread?",
    "What is a REST API?", "How does HTTPS work?", "What is a database index?",
    "Explain the CAP theorem", "What is a deadlock?", "What is Docker used for?",
    "What is a load balancer?", "Explain what a JWT is", "What is garbage collection?",
    "What is the difference between SQL and NoSQL?", "How does a CDN work?", "What is a race condition?",
    "What is dependency injection?", "Explain what a cache is", "What is a message queue?",
    "What is rate limiting?", "What is a primary key?"
)

$results = @()
foreach ($round in 1..3) { foreach ($p in $prompts) { $results += Ask $p } }

Write-Host ""
$results | Where-Object { $_.source -ne "ERROR" } | Group-Object source | ForEach-Object {
    $avg = ($_.Group | Measure-Object latencyMs -Average).Average
    "{0}: {1} requests, average {2:N0} ms" -f $_.Name, $_.Count, $avg
}
Write-Host ("Errors: {0}" -f @($results | Where-Object { $_.source -eq "ERROR" }).Count)
Write-Host ""
Invoke-RestMethod http://localhost:8080/api/stats | Format-List