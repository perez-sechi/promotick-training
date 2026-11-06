export type CodigoNivel = 'BRONCE' | 'PLATA' | 'ORO';

/** Un nivel del catálogo (`GET /niveles`). `puntosMaximos` es null en el nivel máximo. */
export interface Nivel {
  codigo: CodigoNivel;
  nombre: string;
  puntosMinimos: number;
  puntosMaximos: number | null;
  beneficios: string[];
}

/** `GET /participantes/{id}/nivel`. En Oro, `siguienteNivel` y `puntosParaSiguiente` son null. */
export interface NivelParticipante {
  participanteId: number;
  nombre: string;
  puntos: number;
  fechaCalculo: string;
  nivel: Nivel;
  siguienteNivel: Nivel | null;
  puntosParaSiguiente: number | null;
}
