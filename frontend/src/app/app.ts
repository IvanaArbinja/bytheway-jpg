import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Component, ElementRef, HostListener, ViewChild, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { environment } from '../environments/environment';

interface BookingResponse {
  id: number;
  name: string;
  session: string;
  date: string;
}

interface BookingForm {
  name: string;
  email: string;
  session: string;
  date: string;
  message: string;
}

interface GalleryImage {
  id: string;
  url: string;
}

interface LoginResponse {
  token: string;
  username: string;
}

@Component({
  selector: 'app-root',
  imports: [FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  private readonly http = inject(HttpClient);
  protected readonly apiUrl = environment.apiUrl;
  @ViewChild('galleryTrack') protected galleryTrack?: ElementRef<HTMLElement>;
  protected readonly submitting = signal(false);
  protected readonly status = signal('');
  protected readonly statusType = signal<'success' | 'error'>('success');
  protected readonly menuOpen = signal(false);
  protected readonly galleryUploads = signal<GalleryImage[]>([]);
  protected readonly authenticated = signal(false);
  protected readonly loginOpen = signal(false);
  protected readonly loginPage = signal(window.location.pathname === '/login');
  protected readonly loginError = signal('');
  protected readonly galleryError = signal('');
  protected readonly loginForm = { username: '', password: '' };
  private galleryToken = '';
  protected readonly galleryImages = [
    '/photos/img-3116.jpg',
    '/photos/priroda.jpg',
    '/photos/img-3168.jpg',
    '/photos/img-3131.jpg',
    '/photos/img-0044.jpg',
    '/photos/img-0089.jpg',
    '/photos/img-0094.jpg'
  ];
  protected readonly allGalleryImages = computed(() => [
    ...this.galleryImages,
    ...this.galleryUploads().map((image) => this.imageUrl(image))
  ]);
  protected readonly activeImageIndex = signal(-1);
  protected readonly activeImage = computed(() => {
    const index = this.activeImageIndex();
    return index >= 0 ? this.allGalleryImages()[index] : null;
  });
  protected readonly imageFallbacks = {
    cover: '/photos/priroda.jpg'
  };
  protected readonly today = new Date(Date.now() - new Date().getTimezoneOffset() * 60_000)
    .toISOString()
    .slice(0, 10);
  protected form: BookingForm = this.emptyForm();

  constructor() {
    this.loadGalleryUploads();
  }

  protected submitBooking(): void {
    if (this.submitting()) return;

    this.submitting.set(true);
    this.status.set('');
    this.http.post<BookingResponse>(`${this.apiUrl}/api/bookings`, this.form).subscribe({
      next: (booking) => {
        this.statusType.set('success');
        this.status.set(`Hvala, ${booking.name}! Vaš upit je zaprimljen. Javiću vam se uskoro.`);
        this.form = this.emptyForm();
        this.submitting.set(false);
      },
      error: () => {
        this.statusType.set('error');
        this.status.set('Slanje upita trenutno nije uspjelo. Pokušajte ponovo ili pišite na arbinjaivana@yahoo.com.');
        this.submitting.set(false);
      }
    });
  }

  protected closeMenu(): void {
    this.menuOpen.set(false);
  }

  protected restorePreview(event: Event, fallbackUrl: string): void {
    const image = event.currentTarget as HTMLImageElement;
    image.onerror = null;
    image.src = fallbackUrl;
  }

  protected openLogin(): void {
    this.loginOpen.set(true);
    this.loginError.set('');
  }

  protected login(): void {
    this.loginError.set('');
    this.http.post<LoginResponse>(`${this.apiUrl}/api/auth/login`, this.loginForm).subscribe({
      next: (response) => {
        this.galleryToken = response.token;
        this.authenticated.set(true);
        this.loginOpen.set(false);
        this.loginPage.set(false);
        window.history.pushState({}, '', '/');
      },
      error: (error: HttpErrorResponse) => this.loginError.set(
        error.status === 401 ? 'Pogrešno korisničko ime ili lozinka.' : 'Prijava trenutno nije moguća. Pokušajte ponovo.'
      )
    });
  }

  protected logout(): void {
    this.galleryToken = '';
    this.authenticated.set(false);
    this.loginForm.password = '';
  }

  protected addImages(event: Event): void {
    if (!this.authenticated()) return;
    this.galleryError.set('');
    const input = event.target as HTMLInputElement;
    const files = Array.from(input.files ?? []).filter((file) => file.type.startsWith('image/'));
    const headers = new HttpHeaders({ 'X-Gallery-Token': this.galleryToken });
    files.forEach((file) => {
      const formData = new FormData();
      formData.append('file', file);
      this.http.post<GalleryImage>(`${this.apiUrl}/api/gallery`, formData, { headers }).subscribe({
        next: (image) => this.galleryUploads.update((images) => [...images, image]),
        error: (error: HttpErrorResponse) => this.handleGalleryError(error, `Slika „${file.name}“ nije dodata. Dozvoljeni su JPG, PNG, WebP i GIF do 15 MB.`)
      });
    });
    input.value = '';
  }

  protected deleteImage(image: GalleryImage): void {
    if (!this.authenticated()) return;
    this.galleryError.set('');
    const headers = new HttpHeaders({ 'X-Gallery-Token': this.galleryToken });
    this.http.delete(`${this.apiUrl}/api/gallery/${encodeURIComponent(image.id)}`, { headers }).subscribe({
      next: () => this.galleryUploads.update((images) => images.filter((item) => item.id !== image.id)),
      error: (error: HttpErrorResponse) => this.handleGalleryError(error, 'Brisanje slike nije uspjelo. Pokušajte ponovo.')
    });
  }

  // Supabase vraća punu adresu slike, a lokalno skladište samo putanju na API-ju.
  protected imageUrl(image: GalleryImage): string {
    return /^https?:\/\//.test(image.url) ? image.url : `${this.apiUrl}${image.url}`;
  }

  private handleGalleryError(error: HttpErrorResponse, message: string): void {
    if (error.status === 401) {
      this.logout();
      this.loginError.set('Prijava je istekla. Prijavite se ponovo.');
      this.loginOpen.set(true);
      return;
    }
    this.galleryError.set(message);
  }

  private loadGalleryUploads(): void {
    this.http.get<GalleryImage[]>(`${this.apiUrl}/api/gallery`).subscribe({
      next: (images) => this.galleryUploads.set(images),
      error: () => this.galleryUploads.set([])
    });
  }

  protected moveGallery(direction: number): void {
    this.galleryTrack?.nativeElement.scrollBy({ left: direction * 360, behavior: 'smooth' });
  }

  protected openLightbox(index: number): void {
    this.activeImageIndex.set(index);
  }

  protected closeLightbox(): void {
    this.activeImageIndex.set(-1);
  }

  protected moveLightbox(direction: number): void {
    const total = this.allGalleryImages().length;
    if (!total) return;
    const next = (this.activeImageIndex() + direction + total) % total;
    this.activeImageIndex.set(next);
  }

  @HostListener('document:keydown.escape')
  protected handleEscape(): void {
    this.closeLightbox();
  }

  @HostListener('document:keydown.arrowleft')
  protected handleArrowLeft(): void {
    if (this.activeImage()) this.moveLightbox(-1);
  }

  @HostListener('document:keydown.arrowright')
  protected handleArrowRight(): void {
    if (this.activeImage()) this.moveLightbox(1);
  }

  private emptyForm(): BookingForm {
    return { name: '', email: '', session: '', date: '', message: '' };
  }
}
