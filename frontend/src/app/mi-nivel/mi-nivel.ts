import { DatePipe, DecimalPipe, I18nPluralPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { NivelesApi } from '../niveles/niveles-api';

@Component({
  selector: 'app-mi-nivel',
  imports: [DecimalPipe, DatePipe, I18nPluralPipe, RouterLink],
  templateUrl: './mi-nivel.html',
  styleUrl: './mi-nivel.scss',
})
export class MiNivel {
  /** Parámetro de ruta `:id`. */
  readonly id = input.required<string>();

  private readonly api = inject(NivelesApi);
  protected readonly consulta = this.api.nivelDe(this.id);
  protected readonly catalogo = this.api.catalogo();
  protected readonly plural = { '=1': 'punto', other: 'puntos' };

  protected readonly sinNivel = computed(() => {
    const error = this.consulta.error();
    return error instanceof HttpErrorResponse && error.status === 404;
  });

  /** Avance dentro del tramo actual hacia el siguiente nivel, de 0 a 100 (100 sólo en el máximo). */
  protected readonly progreso = computed(() => {
    const datos = this.consulta.value();
    if (!datos?.siguienteNivel) {
      return 100;
    }
    const desde = datos.nivel.puntosMinimos;
    const hasta = datos.siguienteNivel.puntosMinimos;
    return Math.min(99, Math.floor(((datos.puntos - desde) / (hasta - desde)) * 100));
  });
}
