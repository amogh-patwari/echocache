# EchoCache

**Stop paying twice for the same AI question.**

EchoCache is a small backend service that sits between your app and an LLM API.
If someone asks a question that was already answered, it replies from a cache in
a couple of milliseconds instead of calling the model again and waiting seconds.

Built with Java 17, Spring Boot, Redis, PostgreSQL (pgvector) and Bucket4j(Ratelimiting).

---

## Why I built it

When you build an AI app on a free tier or a student budget, every prompt costs
money and takes a few seconds. A loop bug or a traffic spike during a demo can
burn through your credits in an hour. And users ask the same thing in different
words ("How do I reset my password?" / "Forgot my password, what now?"), which
a normal cache treats as two unrelated strings.

I wanted to see how far a simple gateway could go: cache exact repeats, try to
match repeats that are worded differently, protect the budget with rate limiting,
and keep working when something fails.

## What it does

- **Exact cache (Redis):** repeated questions are answered in about 2 ms.
- **Semantic cache (pgvector, experimental):** tries to match questions with the
  same meaning using embeddings. See [the evaluation](#semantic-cache-what-i-measured)
  for how well it really works.
- **Model fallback:** if the main model fails, a backup model is tried. If both fail,
  the API returns `503`.
- **Rate limiting:** per-IP token bucket, returns `429` with a `Retry-After` header.
- **Fails safe:** if Redis or the embedding service is down, the request is treated as
  a cache miss and still gets an answer (I tested it with Redis stopped).
- **Stats:** `GET /api/stats` shows hit rate, average latency and estimated money saved.

## How a request flows

```
            ┌─────────────┐
 request ──►│ rate limiter│── too many ──► 429 + Retry-After
            └──────┬──────┘
                   ▼
            1. exact cache (Redis) ───── hit ──► answer  (~2 ms)
                   │ miss
                   ▼
            2. semantic cache (pgvector) ─ hit ─► answer  (~0.6 s, needs one embedding call)
                   │ miss
                   ▼
            3. LLM  (primary ─► backup if it fails)
                   │
                   ▼
            store the answer in both caches ──► answer  (~4.5 s in my tests)
```

## Quick start

You need Java 17, Docker, and an API key from any provider with an OpenAI-style
API (I used Google's Gemini through its OpenAI-compatible endpoint).

**1. Start Redis and Postgres**

```bash
docker compose up -d
```

**2. Set your keys** (PowerShell shown; use `export` on Linux/macOS)

```powershell
$env:LLM_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/openai"
$env:LLM_API_KEY  = "your-key"
$env:LLM_MODEL    = "gemini-3.5-flash-lite"
```

No key? Leave `LLM_API_KEY` unset and the app uses a slow mock LLM, which is a
nice way to see the cache working without spending anything.

**3. Run it**

```bash
./mvnw spring-boot:run
```

**4. Try it.** Send the same question twice and compare the response times.

```powershell
$body = '{"prompt":"What is a hash map?"}'
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/chat -ContentType 'application/json' -Body $body
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/chat -ContentType 'application/json' -Body $body
```

The first call has `"source": "LLM"` and takes seconds. The second has
`"source": "EXACT"` and takes milliseconds.

## API

**`POST /api/chat`**

```json
{ "prompt": "What is a hash map?" }
```

```json
{
  "answer": "A hash map is ...",
  "source": "EXACT",
  "latencyMs": 2,
  "provider": "cache"
}
```

`source` is `EXACT`, `SEMANTIC` or `LLM`. Errors: `400` for an empty or oversized
prompt, `429` when rate limited, `503` when every model fails.

**`GET /api/stats`**

```json
{
  "totalRequests": 60,
  "exactHits": 40,
  "semanticHits": 0,
  "llmCalls": 20,
  "hitRate": 0.67,
  "avgLatencyMsCache": 1.9,
  "avgLatencyMsLlm": 4560.3,
  "moneySavedUsd": 0.08
}
```

`moneySavedUsd` is an estimate: cache hits multiplied by an assumed price per call
(`cost-per-call-usd`, default 0.002). It is not real billing data.

## Configuration

Everything is set with environment variables.

| Variable | What it does | Default |
|---|---|---|
| `LLM_BASE_URL`, `LLM_API_KEY`, `LLM_MODEL` | Main model (any OpenAI-compatible API) | empty = mock LLM |
| `LLM_BACKUP_BASE_URL`, `LLM_BACKUP_API_KEY`, `LLM_BACKUP_MODEL` | Backup model, used if the main one fails | off |
| `SEMANTIC_ENABLED` | Turn the semantic layer on | `false` |
| `SEMANTIC_THRESHOLD` | Minimum similarity (0 to 1) for a semantic hit | `0.80` |
| `EMBED_BASE_URL`, `EMBED_API_KEY`, `EMBED_MODEL` | Embedding model | empty |
| `EMBED_DIMENSIONS`, `SEMANTIC_DIMENSIONS` | Vector size sent to the model and used in the table. Must match. | `0` / `1536` |
| `RATE_LIMIT_PER_MINUTE` | Requests per IP per minute on `/api/chat` | `30` |

## Results

All numbers are from my laptop (app, Redis and Postgres on the same machine).

**Benchmark:** 20 different technical questions, each sent 3 times (60 requests).

| Source | Requests | Average latency |
|---|---|---|
| LLM (cache miss) | 20 | 4,560 ms |
| Exact cache hit | 40 | 2 ms |

Errors: 0.

Two honest notes: the 67% hit rate comes from how the test is built (every question
repeated 3 times), so it says nothing about real traffic. The useful number is the
latency difference. Real hit rates depend entirely on how often your users repeat
themselves.

## Semantic cache: what I measured

Matching questions by meaning is the part I was most curious about, so I tested it.

**Method:** 30 question pairs.
- 15 **paraphrases** that *should* match ("How do I reset my password?" / "Forgot my password, what should I do?").
- 15 **near-misses** that look similar but mean something different and *should not* match ("How do I add a team member?" / "How do I remove a team member?").

Gemini embeddings (768 dimensions), cosine similarity in pgvector.

| Threshold | Paraphrases matched | Wrong matches |
|---|---|---|
| 0.70 | 14 / 15 | 10 / 15 |
| 0.75 | 10 / 15 | 7 / 15 |
| 0.80 | 2 / 15 | 4 / 15 |

**What I learned:** similarity alone can't tell "add" from "remove". Those pairs share
almost every word, so they score as high as real paraphrases. Raising the threshold
throws away good matches faster than it removes bad ones. No setting gave me both
many hits and few wrong answers.

So the semantic layer is **experimental**. I left it at 0.80 (the fewest wrong
answers), but it can still serve a wrong cached answer for a near-miss question,
and it is off unless you set `SEMANTIC_ENABLED=true`. A semantic hit also needs
an embedding call (about 0.6 s), so it is much faster than a full answer but
nowhere near exact-match speed.

The test set is small and deliberately tricky, so treat it as a
learning experiment and not a general accuracy number.

## What I'd do next

- **Verification step:** when the vector search finds a candidate, ask a cheap yes/no
  LLM call "do these two questions ask for the same thing?" before serving it. That
  should catch the add/remove style mistakes. I designed it but haven't built or
  measured it yet.
- Keep stats in Redis or Postgres so they survive a restart.
- Clean out old rows from the semantic table.("docker compose exec redis redis-cli FLUSHALL" , "docker compose exec postgres psql -U echo -d echocache -c "TRUNCATE semantic_cache;"" )
- Add tests (right now everything was checked by hand with the scripts below).

## Project layout

```
src/main/java/com/echocache/echocache/
├── api/         controllers, request/response objects, error handling
├── cache/       Redis exact cache, pgvector semantic cache, embedding client
├── llm/         model providers, fallback logic, mock LLM
├── ratelimit/   Bucket4j rate-limit filter
├── service/     ChatService: the exact -> semantic -> LLM pipeline
├── stats/       hit rate and latency counters
└── util/        prompt normalizer
scripts/
├── test-semantic.ps1   the 30-pair semantic evaluation
└── benchmark.ps1       the latency benchmark
docker-compose.yml      Redis + Postgres with pgvector
```

## Tech

Java 17 · Spring Boot · Redis · PostgreSQL + pgvector · Bucket4j · Docker Compose

---

Built as a learning project. Feedback and ideas are welcome.