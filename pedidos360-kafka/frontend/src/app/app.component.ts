import { Component } from '@angular/core';
import { PedidosComponent } from './pedidos.component';
import { DatosComponent } from './datos.component';
import { authConfigured, config, login, logout, userName } from './auth';

@Component({
  selector: 'app-root', standalone: true, imports: [PedidosComponent, DatosComponent],
  template: `
    <h1>Pedidos360</h1>
    @if (configurado && !usuario) {
      <button (click)="entrar()">Iniciar sesión con Auth0</button>
    } @else {
      @if (usuario) { <p>{{usuario}} <button (click)="salir()">Cerrar sesión</button></p> }
      @else { <p class="error">Modo local sin login (config.json sin datos de Auth0)</p> }
      <nav>
        <button (click)="vista='pedidos'">Pedidos</button>
        <button (click)="vista='reportes'">Reportes</button>
        <button (click)="vista='auditoria'">Auditoría</button>
      </nav>
      @switch (vista) {
        @case ('pedidos') { <app-pedidos/> }
        @case ('reportes') { <app-datos titulo="Reportes" [url]="reportes"/> }
        @case ('auditoria') { <app-datos titulo="Auditoría" [url]="auditoria"/> }
      }
    }`
})
export class AppComponent {
  vista = 'pedidos';
  configurado = authConfigured();
  usuario = userName();
  reportes = `${config.reporteriaUrl}/api/reportes/metricas`;
  auditoria = `${config.auditoriaUrl}/api/auditoria/eventos`;
  entrar() { login(); }
  salir() { logout(); }
}
