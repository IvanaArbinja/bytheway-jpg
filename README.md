# Ivana Vračar — fotografska aplikacija

Full-stack aplikacija za portfolio i slanje upita za portrete, porodična fotografisanja, fotografisanje u prirodi i manje događaje u Istočnom Sarajevu i okolini.

## Tehnologije

- Angular 20 za korisnički interfejs
- Java 17 i Spring Boot 3.4 za REST API
- H2 datotečna baza lokalno, ili Supabase (PostgreSQL i Storage)

## Pokretanje

Potrebni su Node.js 22+, npm, Java 17 i Maven.

```sh
npm --prefix frontend install
```

Kopirajte `backend/.env.example` u `backend/.env`. Za lokalni rad ostavite samo `GALLERY_USERNAME` i `GALLERY_PASSWORD`, a obrišite `DATABASE_*` i `SUPABASE_*` redove. Bez `GALLERY_PASSWORD` prijava urednika je isključena.

U jednom terminalu pokrenite backend:

```sh
npm run dev:backend
```

U drugom terminalu pokrenite Angular aplikaciju:

```sh
npm run dev:frontend
```

Otvorite `http://localhost:4200`. Urednik galerije se prijavljuje na `http://localhost:4200/login`.

## Provjere

```sh
npm run build
npm run test:backend
npm run test:frontend
```

Testovi koriste bazu u memoriji i ne diraju prave podatke. Za testove frontenda potreban je Chrome.

## Podaci i fotografije

- Upiti se lokalno čuvaju u `backend/data/`, koji nije u repozitorijumu. Nema javnog endpointa za čitanje upita, ni automatskog slanja emaila: upiti se čitaju direktno iz baze.
- Sajt koristi umanjene fotografije iz `frontend/public/photos/`. Originali u `frontend/public/images/` ostaju samo lokalno.
- Sa Supabase-om bucket galerije mora biti javan, da bi se slike prikazale posjetiocima.

## Objavljivanje (Render + Supabase)

`Dockerfile` pakuje sajt i API u jedan servis, a `render.yaml` ga opisuje za Render.

1. U Supabase-u, pod Storage, napravite **javni** bucket `gallery`.
2. U Supabase-u otvorite Connect i uzmite podatke za **Session pooler** (port 5432). Direktna veza obično ne radi sa Render-a jer koristi IPv6.
3. U Render-u izaberite New → Blueprint, povežite ovaj repozitorijum i unesite:

| Varijabla | Vrijednost |
| --- | --- |
| `DATABASE_URL` | `jdbc:postgresql://<pooler-host>:5432/postgres?sslmode=require` (bez korisnika i lozinke) |
| `DATABASE_USER` | `postgres.<project-ref>` |
| `DATABASE_PASSWORD` | lozinka baze |
| `SUPABASE_URL` | `https://<project-ref>.supabase.co` |
| `SUPABASE_SECRET_KEY` | tajni serverski ključ (nikad javni) |
| `GALLERY_PASSWORD` | duga lozinka za uređivanje galerije |

Upiti se nalaze u tabeli `fotografija.booking_requests` (Supabase → Table Editor, šema `fotografija`). Tu šemu nemojte dodavati među izložene šeme u Data API podešavanjima.
