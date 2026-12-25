import './style.css';

const form = document.querySelector('#booking-form');
const dateInput = document.querySelector('#booking-date');
const status = document.querySelector('#form-status');
const toast = document.querySelector('#toast');
const menuToggle = document.querySelector('.menu-toggle');
const nav = document.querySelector('.main-nav');

const today = new Date();
const localToday = new Date(today.getTime() - today.getTimezoneOffset() * 60_000).toISOString().slice(0, 10);
dateInput.min = localToday;

form.addEventListener('submit', (event) => {
  event.preventDefault();
  if (!form.reportValidity()) return;

  const booking = Object.fromEntries(new FormData(form).entries());
  const date = new Date(`${booking.date}T12:00:00`).toLocaleDateString('sr-Latn-RS', {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  });

  status.textContent = `Hvala, ${booking.name}! Upit za ${booking.session.toLowerCase()} fotografisanje ${date} je spreman. Javljam ti se uskoro.`;
  toast.textContent = 'Upit je uspešno zabeležen';
  toast.classList.add('is-visible');
  form.reset();
  dateInput.min = localToday;
  window.setTimeout(() => toast.classList.remove('is-visible'), 3600);
});

menuToggle.addEventListener('click', () => {
  const isOpen = menuToggle.getAttribute('aria-expanded') === 'true';
  menuToggle.setAttribute('aria-expanded', String(!isOpen));
  nav.classList.toggle('is-open', !isOpen);
});

nav.querySelectorAll('a').forEach((link) => {
  link.addEventListener('click', () => {
    nav.classList.remove('is-open');
    menuToggle.setAttribute('aria-expanded', 'false');
  });
});
