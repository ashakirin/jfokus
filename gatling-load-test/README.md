# Gatling Load Test

## Run with defaults
```bash
mvn gatling:test
```

## Run with parameters
```bash
# Custom URL and users
mvn gatling:test -Durl=http://localhost:8080/api -Dusers=50

# Duration-based (seconds)
mvn gatling:test -Durl=http://localhost:8080 -Dusers=100 -Dduration=120

# Fixed number of requests
mvn gatling:test -Durl=http://localhost:8080 -Dusers=10 -DmaxRequests=1000
```

## Parameters
| Parameter | Default | Description |
|-----------|---------|-------------|
| url | http://localhost:8080 | Target URL |
| users | 10 | Number of concurrent users |
| duration | 60 | Test duration in seconds |
| maxRequests | 0 | Max requests (0 = use duration) |

## Reports
Reports generated in `target/gatling/`
