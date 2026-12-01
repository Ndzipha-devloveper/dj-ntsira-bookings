# DJ NSTIRA — Official Website

A responsive DJ artist website with a cinematic photo slideshow, music player, events, gallery, booking form, and a private admin dashboard. The backend uses Java's built-in HTTP server and JDBC; it does not use Spring Boot.

## Project structure

```text
DJ-NSTIRA/
├── frontend/                 # HTML, CSS, JavaScript and supplied photos
│   ├── index.html
│   ├── admin.html
│   ├── css/styles.css
│   ├── js/app.js
│   ├── js/admin.js
│   └── assets/images/
├── backend/                  # Framework-free Java REST API
│   ├── pom.xml
│   └── src/main/...
├── docker-compose.yml        # Optional MySQL service
└── README.md
```

## Requirements

- Java 25+
- Maven 3.8.7+
- A modern browser
- Internet connection for Google Fonts, Three.js and GSAP CDN files

## 1. Run the backend (default H2 database)

Open a terminal:

```bash
cd backend
mvn exec:java
```

The API starts at `http://localhost:8080`.

The API uses Java's built-in `HttpServer`, JDBC for persistence, and Jackson for JSON. The default database is H2 and persists to `backend/data/`. You do not need to install MySQL to test the project.

**Change the admin key before using this beyond local development:**

```bash
ADMIN_KEY='your-long-private-key' mvn exec:java
```

If you do not set `ADMIN_KEY`, the development default is `change-this-admin-key`.

## 2. Run the frontend

In another terminal:

```bash
cd frontend
python3 -m http.server 5500
```

Open `http://localhost:5500`.

The frontend calls `http://localhost:8080/api` by default. If you deploy the API elsewhere, edit the `API` constant at the top of `frontend/js/app.js` and `frontend/js/admin.js`.

You can also open `index.html` directly, but using the local HTTP server is recommended.

## 3. Use the admin dashboard

1. Open `http://localhost:5500/admin.html`.
2. Enter the admin key (default development key: `change-this-admin-key`, unless you set `ADMIN_KEY`).
3. Add events and music mixes.
4. Review or delete booking requests.

The music player requires a direct audio URL that the browser can play (for example, a publicly hosted MP3). A normal SoundCloud/YouTube page URL is not a direct audio file URL; embed those platforms separately if that is where the DJ publishes mixes.

## 4. Optional MySQL setup

Start MySQL:

```bash
docker compose up -d mysql
```

Then run the backend with MySQL environment variables:

```bash
cd backend
DB_URL='jdbc:mysql://localhost:3306/djnstira' \
DB_USERNAME='nstira' \
DB_PASSWORD='nstira_dev_password' \
DB_DRIVER='com.mysql.cj.jdbc.Driver' \
ADMIN_KEY='your-long-private-key' \
mvn exec:java
```

## API endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/bookings` | Submit a public booking request |
| GET | `/api/events` | List published events |
| GET | `/api/tracks` | List published music |
| GET | `/api/admin/bookings` | Admin: list bookings |
| DELETE | `/api/admin/bookings/{id}` | Admin: delete booking |
| POST | `/api/admin/events` | Admin: add event |
| DELETE | `/api/admin/events/{id}` | Admin: delete event |
| POST | `/api/admin/tracks` | Admin: add music mix |
| DELETE | `/api/admin/tracks/{id}` | Admin: delete music mix |

Admin endpoints require the `X-Admin-Key` request header.

## Before going live

- Replace social links (`href="#"`) with DJ NSTIRA's real profiles.
- Add his actual music URLs or upload audio files to a suitable host.
- Add confirmed event dates and venue details.
- Set a strong `ADMIN_KEY`.
- Configure production MySQL credentials and HTTPS.
- Restrict CORS to the real website domain.
- Add email notifications for new bookings if required.
- Use a proper authentication system for production admin access. The shared-key admin gate is a starter implementation, not a full production identity system.
- Ask DJ NSTIRA to approve the photos and website content before publishing.

## Notes

The supplied event and music sections intentionally start with empty/coming-soon content. No genre, official social links, music files, event dates, or booking contact details were provided, so the project does not invent them.
