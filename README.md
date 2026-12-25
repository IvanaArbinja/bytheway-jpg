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

## Objavljivanje

Produkcijska verzija frontenda očekuje `/api` na istoj adresi kao sajt. Ako je backend na drugom domenu, upišite njegovu adresu u `frontend/src/environments/environment.ts`, a na backendu postavite `FRONTEND_ORIGIN`. Hosting treba da za nepoznate putanje (npr. `/login`) vraća `index.html`.
