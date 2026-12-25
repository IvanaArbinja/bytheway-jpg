import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../environments/environment';
import { App } from './app';

describe('App', () => {
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideHttpClient(), provideHttpClientTesting()]
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
  });

  function render(images: { id: string; url: string }[]): HTMLElement {
    const fixture = TestBed.createComponent(App);
    http.expectOne(`${environment.apiUrl}/api/gallery`).flush(images);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('prikazuje naslov', () => {
    expect(render([]).querySelector('h1')?.textContent).toContain('Trenuci koji');
  });

  it('koristi punu Supabase adresu, a lokalnoj dodaje adresu API-ja', () => {
    const page = render([
      { id: 'a', url: 'https://primjer.supabase.co/a.jpg' },
      { id: 'b', url: '/api/gallery/b.jpg' }
    ]);
    const urls = Array.from(page.querySelectorAll('.gallery-uploaded img')).map((img) => img.getAttribute('src'));
    expect(urls).toEqual(['https://primjer.supabase.co/a.jpg', `${environment.apiUrl}/api/gallery/b.jpg`]);
  });
});
