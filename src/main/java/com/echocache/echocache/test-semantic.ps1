$uri = "http://localhost:8080/api/chat"

function Ask($p) {
    $body = @{ prompt = $p } | ConvertTo-Json
    Invoke-RestMethod -Method Post -Uri $uri -ContentType 'application/json' -Body $body
}

# Same meaning: the second sentence SHOULD hit the cache
$same = @(
    @("How do I reset my password?", "Forgot my password, what should I do?"),
    @("What are your business hours?", "When are you open?"),
    @("How can I cancel my subscription?", "I want to stop my subscription, how?"),
    @("Where can I download my invoice?", "How do I get a copy of my bill?"),
    @("How do I contact customer support?", "What is the way to reach your support team?"),
    @("How long does shipping take?", "When will my order arrive?"),
    @("Can I change my delivery address?", "How do I update where my package is sent?"),
    @("What payment methods do you accept?", "Which ways of paying do you support?"),
    @("How do I enable two-factor authentication?", "Steps to turn on 2FA for my account"),
    @("How do I delete my account?", "I would like to permanently remove my account, how?"),
    @("What is your refund policy?", "Can I get my money back after buying?"),
    @("How do I update my profile photo?", "Change my profile picture, how?"),
    @("How do I export my data?", "Can I download all my data from the app?"),
    @("Is there a free trial?", "Can I try it for free before paying?"),
    @("How do I change the app language?", "Switch the interface to another language, how?")
)

# Similar wording, different meaning: the second sentence must NOT hit the cache
$diff = @(
    @("How do I upgrade my plan?", "How do I downgrade my plan?"),
    @("How do I turn on dark mode?", "How do I turn off notifications?"),
    @("What is the capital of France?", "What is the capital of Italy?"),
    @("How do I add a team member?", "How do I remove a team member?"),
    @("How do I convert Celsius to Fahrenheit?", "How do I convert Fahrenheit to Celsius?"),
    @("How do I sort a list in Python?", "How do I sort a dictionary in Python?"),
    @("What is the difference between TCP and UDP?", "What is the difference between HTTP and HTTPS?"),
    @("How do I install Docker on Windows?", "How do I uninstall Docker on Windows?"),
    @("How do I create a Git branch?", "How do I delete a Git branch?"),
    @("What is a primary key in SQL?", "What is a foreign key in SQL?"),
    @("How do I open a bank account?", "How do I close a bank account?"),
    @("How do I book a flight ticket?", "How do I cancel a flight ticket?"),
    @("What are the symptoms of the flu?", "What are the symptoms of dehydration?"),
    @("How do I boil an egg?", "How do I fry an egg?"),
    @("How do I learn Spanish quickly?", "How do I learn guitar quickly?")
)

Write-Host "Seeding first sentences..."
foreach ($pair in ($same + $diff)) { $null = Ask $pair[0] }

$hits = 0
$falseHits = 0

Write-Host "Testing paraphrases..."
foreach ($pair in $same) {
    $r = Ask $pair[1]
    if ($r.source -eq "SEMANTIC") { $hits++ } else { Write-Host "  MISSED: $($pair[1])" }
}

Write-Host "Testing different-meaning pairs..."
foreach ($pair in $diff) {
    $r = Ask $pair[1]
    if ($r.source -eq "SEMANTIC") { $falseHits++; Write-Host "  FALSE MATCH: '$($pair[0])' -> '$($pair[1])'" }
}

Write-Host ""
Write-Host "Paraphrase hits: $hits / $($same.Count)"
Write-Host "False matches:   $falseHits / $($diff.Count)"