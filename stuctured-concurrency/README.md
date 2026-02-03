# Structured Concurrency Strategies

## Strategy 1: All Tasks Must Succeed (awaitAllSuccessfulOrThrow)

**Use case:** Dashboard requiring user + orders + recommendations

```
┌─────────────────────────────────────────────────────────────┐
│                      Main Thread                            │
├─────────────────────────────────────────────────────────────┤
│  fork()──►  Task A (User)      ────────►  ✓ Result A       │
│  fork()──►  Task B (Orders)    ──────────────►  ✓ Result B │
│  fork()──►  Task C (Recs)      ────────────────────► ✓ C   │
│            │                                         │      │
│            └─────────── join() ──────────────────────┘      │
│                              │                              │
│                    Return combined result                   │
└─────────────────────────────────────────────────────────────┘

On failure:
┌─────────────────────────────────────────────────────────────┐
│  fork()──►  Task A ────────►  ✓                            │
│  fork()──►  Task B ──────►  ✗ FAIL                         │
│  fork()──►  Task C ──────────►  ⊘ CANCELLED                │
│                          │                                  │
│                    Exception thrown                         │
└─────────────────────────────────────────────────────────────┘
```

```mermaid
sequenceDiagram
    participant M as Main
    participant A as Task A
    participant B as Task B
    participant C as Task C
    
    M->>A: fork()
    M->>B: fork()
    M->>C: fork()
    A-->>M: Result A ✓
    B-->>M: Result B ✓
    C-->>M: Result C ✓
    M->>M: join() - combine results
```

**On failure:**

```mermaid
sequenceDiagram
    participant M as Main
    participant A as Task A
    participant B as Task B
    participant C as Task C
    
    M->>A: fork()
    M->>B: fork()
    M->>C: fork()
    A-->>M: Result A ✓
    B--xM: ✗ FAIL
    M->>C: cancel()
    Note over M: Exception thrown
```

---

## Strategy 2: First Successful Wins (anySuccessfulResultOrThrow)

**Use case:** Price check from multiple suppliers - fastest wins

```
┌─────────────────────────────────────────────────────────────┐
│                      Main Thread                            │
├─────────────────────────────────────────────────────────────┤
│  fork()──►  Supplier A  ──────────────────────►  (slow)    │
│  fork()──►  Supplier B  ────────►  ✓ WINNER!               │
│  fork()──►  Supplier C  ──────────────►  ⊘ CANCELLED       │
│                              │                              │
│                         join()                              │
│                              │                              │
│                    Return first result                      │
└─────────────────────────────────────────────────────────────┘

                    ⊘ = Cancelled (not needed anymore)
```

```mermaid
sequenceDiagram
    participant M as Main
    participant A as Supplier A
    participant B as Supplier B
    participant C as Supplier C
    
    M->>A: fork()
    M->>B: fork()
    M->>C: fork()
    B-->>M: $75 ✓ FIRST!
    M->>A: cancel()
    M->>C: cancel()
    M->>M: Return $75
```

---

## Strategy 3: Collect All Successes (ignore failures)

**Use case:** Gather prices from suppliers, some may be unavailable

```
┌─────────────────────────────────────────────────────────────┐
│                      Main Thread                            │
├─────────────────────────────────────────────────────────────┤
│  fork()──►  Supplier A  ────────►  ✓ $50                   │
│  fork()──►  Supplier B  ──────────────►  ✓ $75             │
│  fork()──►  Supplier C  ──────►  ✗ FAIL (ignored)          │
│                                          │                  │
│                         join() ──────────┘                  │
│                              │                              │
│                    Return [$50, $75]                        │
└─────────────────────────────────────────────────────────────┘
```

```mermaid
sequenceDiagram
    participant M as Main
    participant A as Supplier A
    participant B as Supplier B
    participant C as Supplier C
    
    M->>A: fork()
    M->>B: fork()
    M->>C: fork()
    A-->>M: $50 ✓
    C-->>M: ✗ Error (ignored)
    B-->>M: $75 ✓
    M->>M: Return [$50, $75]
```

---

## Strategy 4: Same Type Collection

**Use case:** Fetch multiple users in parallel

```
┌─────────────────────────────────────────────────────────────┐
│                      Main Thread                            │
├─────────────────────────────────────────────────────────────┤
│  for each userId:                                           │
│    fork()──►  fetchUser(1)  ────────►  ✓ "User-1"          │
│    fork()──►  fetchUser(2)  ──────────────►  ✓ "User-2"    │
│    fork()──►  fetchUser(3)  ────────────►  ✓ "User-3"      │
│                                              │              │
│                         join() ──────────────┘              │
│                              │                              │
│              Return ["User-1", "User-2", "User-3"]          │
└─────────────────────────────────────────────────────────────┘
```

```mermaid
flowchart LR
    subgraph Input
        I[userIds: 1,2,3]
    end
    subgraph Parallel Execution
        T1[fetchUser 1]
        T2[fetchUser 2]
        T3[fetchUser 3]
    end
    subgraph Output
        O[List: User-1, User-2, User-3]
    end
    I --> T1 & T2 & T3
    T1 & T2 & T3 --> O
```

```mermaid
sequenceDiagram
    participant M as Main
    participant U1 as fetchUser(1)
    participant U2 as fetchUser(2)
    participant U3 as fetchUser(3)
    
    M->>M: for each userId
    M->>U1: fork()
    M->>U2: fork()
    M->>U3: fork()
    U1-->>M: "User-1" ✓
    U3-->>M: "User-3" ✓
    U2-->>M: "User-2" ✓
    M->>M: join()
    Note over M: Return List[User-1, User-2, User-3]
```

---

## Strategy 5: Timeout Handling

**Use case:** SLA-bound operations - must complete within deadline

```
┌─────────────────────────────────────────────────────────────┐
│                      Main Thread                            │
│                      Deadline: 500ms                        │
├─────────────────────────────────────────────────────────────┤
│  fork()──►  Task A (100ms)  ──►  ✓                         │
│  fork()──►  Task B (150ms)  ────►  ✓                       │
│  fork()──►  Task C (200ms)  ──────►  ✓                     │
│            │                        │                       │
│            └──── join() ────────────┘                       │
│                    │                                        │
│              Return result (within deadline)                │
└─────────────────────────────────────────────────────────────┘

On timeout:
┌─────────────────────────────────────────────────────────────┐
│                      Deadline: 500ms                        │
├─────────────────────────────────────────────────────────────┤
│  fork()──►  Task A (100ms)  ──►  ✓                         │
│  fork()──►  Task B (600ms)  ────────────────►  ⊘ TIMEOUT   │
│  fork()──►  Task C (200ms)  ──────►  ⊘ CANCELLED           │
│                              │                              │
│                    TimeoutException                         │
└─────────────────────────────────────────────────────────────┘

Timeline:
0ms────────100ms────────200ms────────500ms────────600ms
 │           │            │            │            │
 ├─ Task A ──┤            │            │            │
 ├─────── Task B ─────────────────────────────────►│
 ├────────── Task C ──────┤            │            │
                                       │
                                   DEADLINE
```

```mermaid
sequenceDiagram
    participant M as Main
    participant A as Task A
    participant B as Task B (slow)
    participant T as Timer
    
    M->>T: Start 500ms deadline
    M->>A: fork()
    M->>B: fork()
    A-->>M: Done (100ms) ✓
    T-->>M: TIMEOUT (500ms)
    M->>B: cancel()
    M->>M: TimeoutException
```

---

## Comparison: Structured Concurrency vs CompletableFuture

```
                    Structured Concurrency          CompletableFuture
                    ──────────────────────          ─────────────────
Task Failure:       ✓ Auto-cancel siblings          ✗ Others continue
First Success:      ✓ Cancel remaining              ✗ All keep running  
Timeout:            ✓ Cancels actual work           ✗ Only completes future
Resource Cleanup:   ✓ Guaranteed (try-with)         ✗ Manual
Thread Leak:        ✓ Impossible                    ✗ Possible
Code Structure:     ✓ Linear, readable              ✗ Callback chains
```

```mermaid
flowchart TB
    subgraph SC[Structured Concurrency]
        SC1[Task fails] --> SC2[Siblings cancelled]
        SC2 --> SC3[Resources cleaned]
        SC3 --> SC4[Exception propagated]
    end
    
    subgraph CF[CompletableFuture]
        CF1[Task fails] --> CF2[Siblings continue!]
        CF2 --> CF3[Resources may leak]
        CF3 --> CF4[Manual cleanup needed]
    end
```
