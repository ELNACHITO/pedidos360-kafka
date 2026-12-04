import { Component, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { api, config } from './auth';

interface Pedido { id: number; clienteEmail: string; producto: string; cantidad: number; total: number; estado: string; }

@Component({
  selector: 'app-pedidos', standalone: true, imports: [FormsModule],
  template: `
    <h2>Pedidos</h2>
    <form (ngSubmit)="crear()">
      <input name="email" type="email" placeholder="Correo del cliente" [(ngModel)]="nuevo.clienteEmail" required>
      <input name="producto" placeholder="Producto" [(ngModel)]="nuevo.producto" required>
      <input name="cantidad" type="number" min="1" [(ngModel)]="nuevo.cantidad" required>
      <input name="precio" type="number" min="1" placeholder="Precio" [(ngModel)]="nuevo.precioUnitario" required>
      <button>Crear</button>
    </form>
    <p class="error">{{ error() }}</p>
    <table>
      <tr><th>ID</th><th>Cliente</th><th>Producto</th><th>Total</th><th>Estado</th><th></th></tr>
      @for (p of pedidos(); track p.id) {
        <tr><td>{{p.id}}</td><td>{{p.clienteEmail}}</td><td>{{p.producto}} x{{p.cantidad}}</td><td>{{p.total}}</td>
          <td><select [ngModel]="p.estado" (ngModelChange)="cambiar(p, $event)">
            @for (e of estados; track e) { <option [value]="e">{{e}}</option> }
          </select></td>
          <td><button (click)="eliminar(p)">Eliminar</button></td></tr>
      } @empty { <tr><td colspan="6">Sin pedidos</td></tr> }
    </table>`
})
export class PedidosComponent implements OnInit {
  readonly estados = ['CREADO', 'PAGADO', 'DESPACHADO', 'ENTREGADO', 'CANCELADO'];
  pedidos = signal<Pedido[]>([]);
  error = signal('');
  nuevo = { clienteEmail: '', producto: '', cantidad: 1, precioUnitario: null as number | null };
  private url = () => `${config.pedidosUrl}/api/pedidos`;

  ngOnInit() { this.run(async () => {}); }
  crear() { this.run(() => api(this.url(), { method: 'POST', body: JSON.stringify(this.nuevo) })); }
  cambiar(p: Pedido, estado: string) { this.run(() => api(`${this.url()}/${p.id}/estado?estado=${estado}`, { method: 'PATCH' })); }
  eliminar(p: Pedido) { this.run(() => api(`${this.url()}/${p.id}`, { method: 'DELETE' })); }

  private async run(accion: () => Promise<unknown>) {
    try {
      this.error.set('');
      await accion();
      this.pedidos.set(await api<Pedido[]>(this.url()));
    } catch (e) { this.error.set((e as Error).message); }
  }
}
