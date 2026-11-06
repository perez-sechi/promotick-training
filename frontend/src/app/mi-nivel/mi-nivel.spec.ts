import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeEs from '@angular/common/locales/es';
import { LOCALE_ID } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Nivel, NivelParticipante } from '../niveles/niveles.model';
import { MiNivel } from './mi-nivel';

registerLocaleData(localeEs);

const BRONCE: Nivel = {
  codigo: 'BRONCE',
  nombre: 'Bronce',
  puntosMinimos: 0,
  puntosMaximos: 999,
  beneficios: ['Acceso al catálogo de premios'],
};
const PLATA: Nivel = {
  codigo: 'PLATA',
  nombre: 'Plata',
  puntosMinimos: 1000,
  puntosMaximos: 4999,
  beneficios: ['Acceso al catálogo de premios', 'Envío gratuito en los canjes'],
};
const ORO: Nivel = {
  codigo: 'ORO',
  nombre: 'Oro',
  puntosMinimos: 5000,
  puntosMaximos: null,
  beneficios: ['Atención preferente'],
};

describe('MiNivel (PIL-14)', () => {
  let fixture: ComponentFixture<MiNivel>;
  let http: HttpTestingController;

  async function abrir(id: string) {
    await TestBed.configureTestingModule({
      imports: [MiNivel],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: LOCALE_ID, useValue: 'es' },
      ],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(MiNivel);
    fixture.componentRef.setInput('id', id);
    fixture.detectChanges();
  }

  /** Responde a las dos peticiones de la pantalla y espera a que se pinte. */
  async function responder(
    participante: object,
    opciones?: { status: number; statusText: string },
    catalogo: Nivel[] = [BRONCE, PLATA, ORO],
  ) {
    const id = fixture.componentInstance.id();
    http.expectOne(`/participantes/${id}/nivel`).flush(participante, opciones);
    http.expectOne('/niveles').flush(catalogo);
    await fixture.whenStable();
  }

  const texto = (selector: string) =>
    (fixture.nativeElement as HTMLElement)
      .querySelector(selector)
      ?.textContent?.replace(/\s+/g, ' ')
      .trim();

  afterEach(() => http.verify());

  it('CA-01 · muestra nivel, puntos, lo que falta y beneficios', async () => {
    await abrir('2');
    const datos: NivelParticipante = {
      participanteId: 2,
      nombre: 'Bruno Sintético',
      puntos: 1250,
      fechaCalculo: '2026-10-15',
      nivel: PLATA,
      siguienteNivel: ORO,
      puntosParaSiguiente: 3750,
    };
    await responder(datos);

    expect(texto('[data-testid="nivel"]')).toBe('Plata');
    expect(texto('[data-testid="puntos"]')).toBe('1.250');
    expect(texto('[data-testid="siguiente"]')).toBe('Te faltan 3.750 puntos para Oro.');
    expect(texto('.resumen .nota')).toContain('15/10/2026');
    expect(texto('[data-testid="beneficios"]')).toContain('Envío gratuito en los canjes');
    expect(texto('.niveles .actual')).toContain('Tu nivel');
    expect(texto('.niveles .actual .insignia')).toBe('Plata');
  });

  it('CA-02 · un participante sin nivel (404) ve el aviso, no un error', async () => {
    await abrir('7');
    await responder(
      {
        codigo: 'PARTICIPANTE_SIN_NIVEL',
        mensaje: 'El participante no tiene nivel en el programa',
      },
      { status: 404, statusText: 'Not Found' },
    );

    expect(texto('[data-testid="sin-nivel"]')).toContain('no tiene nivel');
    expect(texto('[data-testid="error"]')).toBeUndefined();
  });

  it('CA-03 · en Oro indica que es el nivel máximo', async () => {
    await abrir('4');
    await responder({
      participanteId: 4,
      nombre: 'Diego Sintético',
      puntos: 5000,
      fechaCalculo: '2026-10-15',
      nivel: ORO,
      siguienteNivel: null,
      puntosParaSiguiente: null,
    } satisfies NivelParticipante);

    expect(texto('[data-testid="puntos"]')).toBe('5.000');
    expect(texto('[data-testid="siguiente"]')).toBe('Has alcanzado el nivel máximo del programa.');
    expect(texto('.niveles li[data-nivel="ORO"] .rango')).toBe('Desde 5.000 puntos');
  });

  it('CA-04 · si la API falla, ofrece reintentar', async () => {
    await abrir('2');
    await responder({}, { status: 500, statusText: 'Server Error' }, []);

    expect(texto('[data-testid="error"] button')).toBe('Reintentar');
  });
});
