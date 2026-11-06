import { httpResource } from '@angular/common/http';
import { Injectable, Signal } from '@angular/core';
import { Nivel, NivelParticipante } from './niveles.model';

/** Cliente de la API de niveles. Llamar desde un contexto de inyección (p. ej. un campo de componente). */
@Injectable({ providedIn: 'root' })
export class NivelesApi {
  nivelDe(participanteId: Signal<string>) {
    return httpResource<NivelParticipante>(
      () => `/participantes/${encodeURIComponent(participanteId())}/nivel`,
    );
  }

  catalogo() {
    return httpResource<Nivel[]>(() => '/niveles');
  }
}
