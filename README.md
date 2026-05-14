# 🔗 LinkSnap — URL Shortener

A fast, modern URL shortener built with **Spring Boot 4**, **MongoDB**, and **Redis**. Features a sleek dark-themed UI, instant redirects with Redis caching, click analytics, and configurable link expiration.

![Landing Page](screenshots/landing-page.png)

---

## ✨ Features

- **Shorten URLs** — Generate compact 7-character short codes for any URL
- **Instant Redirects** — Redis-cached lookups for blazing-fast redirects
- **Click Analytics** — Track click counts for each shortened link
- **Link Expiration** — Set optional expiry (1, 7, 30, or 90 days)
- **Duplicate Detection** — Reuses existing short codes for the same URL
- **RESTful API** — Full CRUD API for integration with other services
- **Modern UI** — Responsive dark-themed frontend with glassmorphism design

---

## 📸 Screenshots

### Shorten a URL
Paste any URL, pick an expiry, and get a short link instantly.

![Shorten Result](screenshots/shorten-result.png)

### Recent Links & Analytics
View all shortened links with click counts, creation dates, and expiry info.

![Recent Links](screenshots/recent-links.png)

---

## 🏗️ Tech Stack

| Layer        | Technology                     |
|--------------|--------------------------------|
| **Backend**  | Spring Boot 4.0.6 (Java 17+)  |
| **Database** | MongoDB 7                      |
| **Cache**    | Redis 7                        |
| **Frontend** | Vanilla HTML/CSS/JS            |
| **Infra**    | Docker Compose                 |

---

## 🚀 Getting Started

### Prerequisites

- **Java 17+** installed
- **Docker Desktop** installed and running

### 1. Clone the repository

```bash
git clone https://github.com/Kartik-Verma-Nnl/url-shortener.git
cd url-shortener
```

### 2. Start MongoDB & Redis

```bash
docker-compose up -d
```

This spins up:
- MongoDB on `localhost:27017`
- Redis on `localhost:6379`

### 3. Run the application

```bash
./mvnw spring-boot:run
```

> On Windows use `.\mvnw.cmd spring-boot:run`

### 4. Open in browser

```
http://localhost:8081
```

---

## 📡 API Reference

### Shorten a URL

```http
POST /api/shorten
Content-Type: application/json

{
  "url": "https://www.google.com",
  "expiryDays": 7
}
```

**Response:**
```json
{
  "shortUrl": "http://localhost:8081/QjgTlKj",
  "shortCode": "QjgTlKj",
  "originalUrl": "https://www.google.com",
  "createdAt": "2026-05-14T16:16:54",
  "expiresAt": "2026-05-21T16:16:54"
}
```

### Redirect

```http
GET /{code}
```
Returns `302 Found` with `Location` header pointing to the original URL.

### Get Click Stats

```http
GET /api/stats/{code}
```

**Response:**
```json
{
  "id": "6a05a81e...",
  "shortCode": "QjgTlKj",
  "originalUrl": "https://www.google.com",
  "clickCount": 5,
  "createdAt": "2026-05-14T16:16:54",
  "expiresAt": null
}
```

### List All URLs

```http
GET /api/urls
```

### Delete a URL

```http
DELETE /api/urls/{code}
```

**Response:**
```json
{
  "message": "Deleted successfully"
}
```

---

## 📁 Project Structure

```
url-shortener/
├── src/main/java/net/kartikverma/urlshortener/
│   ├── UrlShortenerApplication.java    # Main entry point
│   ├── config/
│   │   └── RedisConfig.java            # Redis template configuration
│   ├── controller/
│   │   └── UrlController.java          # REST API endpoints
│   ├── model/
│   │   └── UrlMapping.java             # MongoDB document model
│   ├── repository/
│   │   └── UrlRepository.java          # MongoDB repository
│   └── service/
│       └── UrlService.java             # Business logic & caching
├── src/main/resources/
│   ├── application.yaml                # App configuration
│   └── static/
│       └── index.html                  # Frontend UI
├── docker-compose.yml                  # MongoDB + Redis containers
├── pom.xml                             # Maven dependencies
└── screenshots/                        # App screenshots
```

---

## ⚙️ Configuration

All settings are in `src/main/resources/application.yaml`:

| Property               | Default                                  | Description                 |
|------------------------|------------------------------------------|-----------------------------|
| `server.port`          | `8081`                                   | Application port            |
| `app.base-url`         | `http://localhost:8081`                   | Base URL for short links    |
| `app.redis-ttl-hours`  | `24`                                     | Redis cache TTL in hours    |
| `app.short-code-length`| `7`                                      | Length of generated codes    |
| `spring.data.mongodb.uri` | `mongodb://localhost:27017/urlshortener` | MongoDB connection string |
| `spring.data.redis.host`  | `localhost`                            | Redis host                  |

---

## 🛑 Stopping the Application

```bash
# Stop Spring Boot (Ctrl+C in the terminal)

# Stop Docker containers
docker-compose down
```

---

## 📝 License

This project is open source and available under the [MIT License](LICENSE).

---

<p align="center">
  Built with ❤️ by <a href="https://github.com/Kartik-Verma-Nnl">Kartik Verma</a>
</p>
