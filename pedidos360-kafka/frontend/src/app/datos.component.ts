import { Component, Input, OnInit, signal } from '@angular/core';
import { JsonPipe } from '@angular/common';
import { api } from './auth';

/** Vista de solo lectura para reportería y auditoría. */
@Component({
  selector: 'app-datos', standalone: true, imports: [JsonPipe],
  template: `<h2>{{titulo}}</h2><button (click)="cargar()">Actualizar</button>
    <p class="error">{{ error() }}</p><pre>{{ datos() | json }}</pre>`
})
export class DatosComponent implements OnInit {
  @Input({ required: true }) titulo!: string;
  @Input({ required: true }) url!: string;
  datos = signal<unknown>(null);
  error = signal('');
  ngOnInit() { this.cargar(); }
  async cargar() {
    try { this.error.set(''); this.datos.set(await api(this.url)); }
    catch (e) { this.error.set((e as Error).message); }
  }
}
