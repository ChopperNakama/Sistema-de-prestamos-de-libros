import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { LoginService } from '../../services/auth/login.service';
import { Usuario } from '../../services/auth/usuario';
import { RepartidorDelivery, RepartidorEstado } from '../../services/repartidor/repartidor';
import { RepartidorService } from '../../services/repartidor/repartidor.service';
import { UsuarioService } from '../../services/usuario/usuario.service';

@Component({
  selector: 'app-repartidor-dashboard',
  templateUrl: './repartidor-dashboard.component.html',
  styleUrls: ['./repartidor-dashboard.component.css']
})
export class RepartidorDashboardComponent implements OnInit {
  deliveries: RepartidorDelivery[] = [];
  filteredDeliveries: RepartidorDelivery[] = [];
  history: RepartidorDelivery[] = [];
  filteredHistory: RepartidorDelivery[] = [];
  routeState?: RepartidorEstado;
  loading = false;
  historyLoading = false;
  stateLoading = false;
  updatingState = false;
  error = '';
  historyError = '';
  stateError = '';
  search = '';
  viewMode: 'ACTIVE' | 'HISTORY' | 'ACCOUNT' = 'ACTIVE';
  today = new Date();
  account?: Usuario;
  accountLoading = false;
  accountError = '';
  accountSuccess = '';
  savingAccount = false;
  accountFirstname = '';
  accountLastname = '';
  accountDocument = '';
  accountType = '';
  accountEmail = '';
  accountPhone = '';
  accountCreated = '';
  currentPassword = '';
  newPassword = '';
  confirmPassword = '';
  passwordError = '';
  passwordSuccess = '';
  savingPassword = false;
  deliveryCodes: Record<string, string> = {};
  confirmingDeliveryKey?: string;
  confirmSuccess = '';

  constructor(
    private loginService: LoginService,
    private router: Router,
    private repartidorService: RepartidorService,
    private usuarioService: UsuarioService
  ) { }

  ngOnInit(): void {
    this.loginService.currentUserLoginOn.subscribe({
      next: (userLoginOn) => {
        if (!userLoginOn) {
          this.router.navigateByUrl('/iniciar-sesion');
          return;
        }

        if (this.loginService.role !== 'REPARTIDOR' && this.loginService.role !== 'ADMIN') {
          this.router.navigateByUrl(this.loginService.getHomeRouteByRole());
          return;
        }

        this.loadDeliveries();
        this.loadHistory();
        this.loadRouteState();
        this.loadAccount();
      }
    });
  }

  loadDeliveries(): void {
    this.loading = true;
    this.error = '';
    this.repartidorService.listarDeliveriesAprobados().subscribe({
      next: (deliveries) => {
        this.deliveries = deliveries;
        this.applyFilters();
        this.loading = false;
      },
      error: (error) => {
        this.deliveries = [];
        this.filteredDeliveries = [];
        this.error = error.message || 'No se pudieron cargar los deliveries.';
        this.loading = false;
      }
    });
  }

  loadHistory(): void {
    this.historyLoading = true;
    this.historyError = '';
    this.repartidorService.listarHistorialDeliveries().subscribe({
      next: (deliveries) => {
        this.history = deliveries;
        this.applyFilters();
        this.historyLoading = false;
      },
      error: (error) => {
        this.history = [];
        this.filteredHistory = [];
        this.historyError = error.message || 'No se pudo cargar el historial.';
        this.historyLoading = false;
      }
    });
  }

  loadRouteState(): void {
    this.stateLoading = true;
    this.stateError = '';
    this.repartidorService.obtenerEstado().subscribe({
      next: (state) => {
        this.routeState = state;
        this.stateLoading = false;
      },
      error: (error) => {
        this.routeState = undefined;
        this.stateError = error.message || 'No se pudo cargar tu estado de ruta.';
        this.stateLoading = false;
      }
    });
  }

  refresh(): void {
    this.confirmSuccess = '';
    this.loadDeliveries();
    this.loadHistory();
    this.loadRouteState();
    if (this.viewMode === 'ACCOUNT') {
      this.loadAccount();
    }
  }

  markOnRoute(): void {
    this.updatingState = true;
    this.stateError = '';
    this.repartidorService.marcarEnRuta().subscribe({
      next: (state) => {
        this.routeState = state;
        this.updatingState = false;
        this.loadDeliveries();
      },
      error: (error) => {
        this.stateError = error.message || 'No se pudo iniciar la ruta.';
        this.updatingState = false;
      }
    });
  }

  confirmDelivery(delivery: RepartidorDelivery): void {
    const key = this.deliveryKey(delivery);
    const code = (this.deliveryCodes[key] || '').trim();
    this.error = '';
    this.confirmSuccess = '';

    if (!code) {
      this.error = 'Ingresa el código que recibió el usuario.';
      return;
    }

    this.confirmingDeliveryKey = key;
    this.repartidorService.confirmarEntrega(delivery.idDelivery, code).subscribe({
      next: () => {
        delete this.deliveryCodes[key];
        this.confirmingDeliveryKey = undefined;
        this.confirmSuccess = 'Entrega confirmada correctamente.';
        this.loadDeliveries();
        this.loadHistory();
        this.loadRouteState();
      },
      error: (error) => {
        this.error = error.message || 'No se pudo confirmar la entrega.';
        this.confirmingDeliveryKey = undefined;
      }
    });
  }

  deliveryKey(delivery: RepartidorDelivery): string {
    return `${delivery.idDelivery}-${delivery.idEjemplar || delivery.codigoBarras}`;
  }

  canConfirmDelivery(delivery: RepartidorDelivery): boolean {
    return ['PENDIENTE_ENTREGA', 'EN_PROCESO_ENVIO'].includes((delivery.estado || '').toUpperCase());
  }

  markAtBase(): void {
    this.updatingState = true;
    this.stateError = '';
    this.repartidorService.marcarEnBase().subscribe({
      next: (state) => {
        this.routeState = state;
        this.updatingState = false;
        this.loadDeliveries();
      },
      error: (error) => {
        this.stateError = error.message || 'No se pudo marcar como disponible.';
        this.updatingState = false;
      }
    });
  }

  showActiveDeliveries(): void {
    this.viewMode = 'ACTIVE';
    this.applyFilters();
  }

  showHistory(): void {
    this.viewMode = 'HISTORY';
    this.applyFilters();
  }

  showAccount(): void {
    this.viewMode = 'ACCOUNT';
    this.clearPasswordFields();
    this.passwordError = '';
    this.passwordSuccess = '';
    this.loadAccount();
  }

  loadAccount(): void {
    this.accountLoading = true;
    this.accountError = '';
    this.usuarioService.getMiCuenta().subscribe({
      next: (account) => {
        this.applyAccount(account);
        this.accountLoading = false;
      },
      error: (error) => {
        this.account = undefined;
        this.accountError = error.message || 'No se pudo cargar tu información personal.';
        this.accountLoading = false;
      }
    });
  }

  saveAccount(): void {
    this.accountError = '';
    this.accountSuccess = '';

    if (!this.accountFirstname.trim() || !this.accountLastname.trim()) {
      this.accountError = 'Completa nombres y apellidos.';
      return;
    }

    this.savingAccount = true;
    this.usuarioService.actualizarMiCuenta({
      numeroDocumento: this.accountDocument,
      firstname: this.accountFirstname,
      lastname: this.accountLastname,
      documentType: this.accountType,
      email: this.accountEmail,
      phone: this.accountPhone
    }).subscribe({
      next: (account) => {
        this.applyAccount(account);
        this.accountSuccess = 'Datos actualizados correctamente.';
        this.savingAccount = false;
      },
      error: (error) => {
        this.accountError = error.message || 'No se pudo actualizar tu información personal.';
        this.savingAccount = false;
      }
    });
  }

  resetAccountForm(): void {
    if (this.account) {
      this.applyAccount(this.account);
    } else {
      this.loadAccount();
    }
    this.accountError = '';
    this.accountSuccess = 'Cambios descartados.';
  }

  changePassword(): void {
    this.passwordError = '';
    this.passwordSuccess = '';

    if (!this.currentPassword || !this.newPassword || !this.confirmPassword) {
      this.passwordError = 'Completa todos los campos de contraseña.';
      return;
    }

    if (this.newPassword.length < 8) {
      this.passwordError = 'La nueva contraseña debe tener mínimo 8 caracteres.';
      return;
    }

    if (this.newPassword !== this.confirmPassword) {
      this.passwordError = 'La confirmación no coincide con la nueva contraseña.';
      return;
    }

    this.savingPassword = true;
    this.usuarioService.cambiarContrasena(this.currentPassword, this.newPassword).subscribe({
      next: () => {
        this.savingPassword = false;
        this.clearPasswordFields();
        this.passwordSuccess = 'Contraseña actualizada correctamente.';
      },
      error: (error) => {
        this.savingPassword = false;
        this.passwordError = error.message || 'No se pudo cambiar la contraseña.';
      }
    });
  }

  private clearPasswordFields(): void {
    this.currentPassword = '';
    this.newPassword = '';
    this.confirmPassword = '';
  }

  private applyAccount(account: Usuario): void {
    this.account = account;
    this.accountFirstname = account.firstname || '';
    this.accountLastname = account.lastname || '';
    this.accountDocument = account.numeroDocumento || '';
    this.accountType = account.documentType || 'dni';
    this.accountEmail = account.email || '';
    this.accountPhone = account.phone || '';
    this.accountCreated = account.fechaRegistro || '';
  }

  logout(): void {
    this.loginService.logout();
    this.router.navigateByUrl('/iniciar-sesion');
  }

  applyFilters(): void {
    const term = this.search.trim().toLowerCase();
    this.filteredDeliveries = this.filterBySearch(this.deliveries, term);
    this.filteredHistory = this.filterBySearch(this.history, term);
  }

  private filterBySearch(deliveries: RepartidorDelivery[], term: string): RepartidorDelivery[] {
    return deliveries.filter((delivery) => {
      const haystack = [
        delivery.usuario,
        delivery.telefono,
        delivery.titulo,
        delivery.codigoBarras,
        delivery.direccion,
        delivery.referencia,
        delivery.distrito,
        delivery.ciudad,
        delivery.estado
      ].join(' ').toLowerCase();
      return !term || haystack.includes(term);
    });
  }

  formatStatus(status: string): string {
    const map: Record<string, string> = {
      PAGADO: 'Pagado',
      PENDIENTE_ENTREGA: 'Pendiente de entrega',
      EN_PROCESO_ENVIO: 'En proceso de envio',
      ENTREGADO: 'Entregado',
      DEVUELTO: 'Devuelto',
      CANCELADO: 'Cancelado'
    };
    return map[status] || status || 'Pendiente';
  }

  formatRouteState(status?: string): string {
    const map: Record<string, string> = {
      DISPONIBLE: 'Disponible en base',
      EN_RUTA: 'En ruta'
    };
    return map[(status || '').toUpperCase()] || 'Disponible en base';
  }

  get isOnRoute(): boolean {
    return (this.routeState?.estadoOperativo || '').toUpperCase() === 'EN_RUTA';
  }

  get canStartRoute(): boolean {
    return !this.isOnRoute && this.pendingCount > 0 && !this.updatingState;
  }

  get accountName(): string {
    if (!this.account) {
      return 'Repartidor';
    }
    return `${this.accountFirstname || ''} ${this.accountLastname || ''}`.trim() || 'Repartidor';
  }

  get accountInitials(): string {
    const first = this.accountFirstname.trim().charAt(0) || '';
    const last = this.accountLastname.trim().charAt(0) || '';
    return `${first}${last}`.toUpperCase() || 'R';
  }

  formatDate(value?: string): string {
    if (!value) {
      return 'Sin fecha';
    }
    return new Date(value).toLocaleString('es-PE', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  }

  deliveryDateLabel(delivery: RepartidorDelivery): string {
    const status = (delivery.estado || '').toUpperCase();
    if (['ENTREGADO', 'DEVUELTO'].includes(status)) {
      return 'Entregado el';
    }
    if (status === 'CANCELADO') {
      return 'Fecha de cierre';
    }
    return 'Entrega programada';
  }

  get pendingCount(): number {
    return this.deliveries.filter((delivery) => delivery.estado === 'PENDIENTE_ENTREGA').length;
  }

  get inProgressCount(): number {
    return this.deliveries.filter((delivery) => delivery.estado === 'EN_PROCESO_ENVIO').length;
  }

  get deliveredHistoryCount(): number {
    return this.history.filter((delivery) => ['ENTREGADO', 'DEVUELTO'].includes((delivery.estado || '').toUpperCase())).length;
  }

  get canceledHistoryCount(): number {
    return this.history.filter((delivery) => (delivery.estado || '').toUpperCase() === 'CANCELADO').length;
  }
}
