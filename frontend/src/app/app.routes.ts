import { Routes } from '@angular/router';
import { Inicio } from './inicio/inicio';
import { MiNivel } from './mi-nivel/mi-nivel';

// Las rutas del frontend no deben empezar por /participantes ni /niveles:
// en desarrollo esos prefijos van al backend a través de proxy.conf.json.
export const routes: Routes = [
  { path: '', component: Inicio, title: 'Promotick · Consulta tu nivel' },
  { path: 'mi-nivel/:id', component: MiNivel, title: 'Promotick · Mi nivel' },
  { path: '**', redirectTo: '' },
];
