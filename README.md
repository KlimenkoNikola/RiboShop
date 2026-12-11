# RiboShop

Prodavnica ribolovne opreme. Spring Boot drži API i bazu, React (Node.js / Vite) je izlog koji radi na telefonu i računaru.

## Pokretanje

1. Java 21 i Node.js.
2. Kopiraj `backend/src/main/resources/application-local.properties.example` u `application-local.properties` i upiši Neon JDBC adresu, korisnika i lozinku. Taj fajl se ne šalje na git.
3. U dva terminala:

```powershell
cd backend
.\gradlew.bat bootRun
```

```powershell
cd frontend
npm install
npm run dev
```

Izlog: http://localhost:5173  
Admin: http://localhost:5173/admin  

Privremena prijava: `admin` / `12345`. Promijeni lozinku u adminu čim se prijaviš.

Sa telefona na istoj mreži otvori `http://IP-RACUNARA:5173`.

## Baza

Flyway pri prvom startu pravi šemu `riboshop` i ubacuje kategorije. Stare tabele u `public` ostaju netaknute. Proizvodi se ne generišu. Cijene, popusti, statusi narudžbi i admin izmjene ostaju u tabelama `price_history`, `discount_history`, `order_status_log` i `audit_log`.

Adresa, telefon i mapa se mijenjaju u `frontend/src/site.js`.
