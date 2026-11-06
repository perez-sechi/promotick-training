import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';

@Component({
  selector: 'app-inicio',
  imports: [FormsModule],
  templateUrl: './inicio.html',
  styleUrl: './inicio.scss',
})
export class Inicio {
  private readonly router = inject(Router);
  protected participanteId: number | null = null;

  protected consultar() {
    if (this.participanteId) {
      this.router.navigate(['/mi-nivel', this.participanteId]);
    }
  }
}
