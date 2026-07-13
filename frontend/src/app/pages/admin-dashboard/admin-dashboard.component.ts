import { AfterViewInit, Component, ElementRef, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { LoginService } from '../../services/auth/login.service';
import { AdminService } from '../../services/admin/admin.service';
import { AdminAnalytics, AdminStats, Empleado, Repartidor } from '../../services/admin/admin';
import { Usuario } from '../../services/auth/usuario';
import { UsuarioService } from '../../services/usuario/usuario.service';
import { Chart, ChartConfiguration, registerables } from 'chart.js';

@Component({
  selector: 'app-admin-dashboard',
  templateUrl: './admin-dashboard.component.html',
  styleUrls: ['./admin-dashboard.component.css']
})
export class AdminDashboardComponent implements OnInit, AfterViewInit, OnDestroy {
  @ViewChild('analyticsChart')
  set analyticsChartRef(value: ElementRef<HTMLCanvasElement> | undefined) {
    this.analyticsChart = value;
    setTimeout(() => this.renderAnalyticsChart());
  }

  private analyticsChart?: ElementRef<HTMLCanvasElement>;

  today = new Date();
  activeModule: 'empleados' | 'repartidores' | 'analiticas' | 'reportes' | 'seguridad' | 'cuenta' = 'empleados';
  stats: AdminStats = {
    usuarios: 0,
    empleados: 0,
    repartidores: 0,
    administradores: 0,
    libros: 0,
    librosDisponibles: 0
  };
  employees: Empleado[] = [];
  filteredEmployees: Empleado[] = [];
  selectedEmployee: Empleado | null = null;
  repartidores: Repartidor[] = [];
  filteredRepartidores: Repartidor[] = [];
  selectedRepartidor: Repartidor | null = null;
  repartidorSearch = "";
  search = "";
  message = "";
  error = "";
  loading = false;
  analytics?: AdminAnalytics;
  analyticsError = "";
  loadingAnalytics = false;
  analyticsStartDate = this.formatDateInput(this.addDays(new Date(), -56));
  analyticsEndDate = this.formatDateInput(new Date());
  reportMessage = "";
  accountFirstname = "";
  accountLastname = "";
  accountDocument = "";
  accountType = "";
  accountEmail = "";
  accountPhone = "";
  accountError = "";
  accountSuccess = "";
  savingAccount = false;
  currentPassword = "";
  newPassword = "";
  confirmPassword = "";
  passwordError = "";
  passwordSuccess = "";
  savingPassword = false;
  private chart?: Chart;

  employeeForm = this.formBuilder.group({
    numeroDocumento: ['', [Validators.required, Validators.pattern(/^[0-9]{8}$/)]],
    documentType: ['dni', Validators.required],
    firstname: ['', Validators.required],
    lastname: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    phone: [''],
    cargo: ['Bibliotecario'],
    password: ['']
  });

  repartidorForm = this.formBuilder.group({
    numeroDocumento: ['', [Validators.required, Validators.pattern(/^[0-9]{8}$/)]],
    documentType: ['dni', Validators.required],
    firstname: ['', Validators.required],
    lastname: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    phone: [''],
    password: ['']
  });

  constructor(
    private loginService: LoginService,
    private router: Router,
    private adminService: AdminService,
    private usuarioService: UsuarioService,
    private formBuilder: FormBuilder
  ) {
    Chart.register(...registerables);
  }

  ngOnInit(): void {
    this.loginService.currentUserLoginOn.subscribe({
      next: (userLoginOn) => {
        if (!userLoginOn) {
          this.router.navigateByUrl('/iniciar-sesion');
          return;
        }

        if (this.loginService.role !== 'ADMIN') {
          this.router.navigateByUrl(this.loginService.getHomeRouteByRole());
          return;
        }

        this.loadDashboard();
        this.loadCurrentUser();
      }
    });
  }

  ngAfterViewInit(): void {
    if (this.activeModule === 'analiticas') {
      this.renderAnalyticsChart();
    }
  }

  ngOnDestroy(): void {
    this.destroyChart();
  }

  loadDashboard(): void {
    this.loadStats();
    this.loadEmployees();
    this.loadRepartidores();
  }

  setModule(module: 'empleados' | 'repartidores' | 'analiticas' | 'reportes' | 'seguridad' | 'cuenta'): void {
    this.activeModule = module;
    this.error = "";
    this.message = "";
    this.reportMessage = "";
    this.accountError = "";
    this.accountSuccess = "";
    this.passwordError = "";
    this.passwordSuccess = "";

    if (module === 'analiticas') {
      this.loadAnalytics();
      return;
    }

    if (module === 'cuenta') {
      this.clearPasswordFields();
      this.loadCurrentUser();
    }

    if (module === 'repartidores') {
      this.loadRepartidores();
    }

    if (module === 'reportes') {
      this.loadStats();
      this.loadEmployees();
      this.loadRepartidores();
      this.loadAnalytics();
      this.destroyChart();
      return;
    }

    this.destroyChart();
  }

  loadStats(): void {
    this.adminService.getStats().subscribe({
      next: (stats) => this.stats = stats,
      error: (error) => this.error = error.message
    });
  }

  loadEmployees(): void {
    this.loading = true;
    this.adminService.listarEmpleados().subscribe({
      next: (employees) => {
        this.employees = employees;
        this.applySearch();
        this.loading = false;
      },
      error: (error) => {
        this.error = error.message;
        this.loading = false;
      }
    });
  }

  loadAnalytics(): void {
    if (this.analyticsStartDate && this.analyticsEndDate && this.analyticsStartDate > this.analyticsEndDate) {
      this.analyticsError = "La fecha de inicio no puede ser mayor que la fecha fin.";
      return;
    }

    this.loadingAnalytics = true;
    this.analyticsError = "";
    this.adminService.getAnalytics(this.analyticsStartDate, this.analyticsEndDate).subscribe({
      next: (analytics) => {
        this.analytics = analytics;
        this.loadingAnalytics = false;
        setTimeout(() => this.renderAnalyticsChart());
      },
      error: (error) => {
        this.analytics = undefined;
        this.analyticsError = error.message || "No se pudieron cargar las analíticas.";
        this.loadingAnalytics = false;
        this.destroyChart();
      }
    });
  }

  applySearch(): void {
    const value = this.search.trim().toLowerCase();
    this.filteredEmployees = this.employees.filter((employee) => {
      const fullName = `${employee.firstname} ${employee.lastname}`.toLowerCase();
      return !value
        || fullName.includes(value)
        || employee.numeroDocumento.includes(value)
        || employee.email.toLowerCase().includes(value)
        || (employee.cargo || '').toLowerCase().includes(value);
    });
  }

  loadRepartidores(): void {
    this.loading = true;
    this.adminService.listarRepartidores().subscribe({
      next: (repartidores) => {
        this.repartidores = repartidores;
        this.applyRepartidorSearch();
        this.loading = false;
      },
      error: (error) => {
        this.error = error.message;
        this.loading = false;
      }
    });
  }

  applyRepartidorSearch(): void {
    const value = this.repartidorSearch.trim().toLowerCase();
    this.filteredRepartidores = this.repartidores.filter((repartidor) => {
      const fullName = `${repartidor.firstname} ${repartidor.lastname}`.toLowerCase();
      return !value
        || fullName.includes(value)
        || repartidor.numeroDocumento.includes(value)
        || repartidor.email.toLowerCase().includes(value)
        || (repartidor.phone || '').toLowerCase().includes(value);
    });
  }

  saveEmployee(): void {
    if (this.employeeForm.invalid) {
      this.employeeForm.markAllAsTouched();
      this.error = "Completa los campos obligatorios del empleado.";
      return;
    }

    const employee = this.employeeForm.getRawValue() as Empleado;
    if (!this.selectedEmployee && !employee.password) {
      this.error = "Ingresa una contraseña temporal para el empleado.";
      return;
    }

    this.error = "";
    this.message = "";

    if ((employee.cargo || '').toLowerCase() === 'repartidor') {
      if (this.selectedEmployee) {
        this.error = "Para convertir un empleado existente en repartidor, registralo desde la seccion Repartidores.";
        return;
      }

      this.adminService.crearRepartidor(employee as Repartidor).subscribe({
        next: () => {
          this.message = "Repartidor creado correctamente.";
          this.clearForm();
          this.loadDashboard();
          this.activeModule = 'repartidores';
        },
        error: (error) => this.error = error.message
      });
      return;
    }

    const request = this.selectedEmployee
      ? this.adminService.actualizarEmpleado(this.selectedEmployee.numeroDocumento, employee)
      : this.adminService.crearEmpleado(employee);

    request.subscribe({
      next: () => {
        this.message = this.selectedEmployee ? "Empleado actualizado correctamente." : "Empleado creado correctamente.";
        this.clearForm();
        this.loadDashboard();
      },
      error: (error) => this.error = error.message
    });
  }

  editEmployee(employee: Empleado): void {
    this.selectedEmployee = employee;
    this.message = "";
    this.error = "";
    this.employeeForm.patchValue({
      numeroDocumento: employee.numeroDocumento,
      documentType: 'dni',
      firstname: employee.firstname || '',
      lastname: employee.lastname || '',
      email: employee.email || '',
      phone: employee.phone || '',
      cargo: employee.cargo || 'Bibliotecario',
      password: ''
    });
    this.employeeForm.controls.numeroDocumento.disable();
  }

  eliminarEmpleado(employee: Empleado): void {
    this.adminService.eliminarEmpleado(employee.numeroDocumento).subscribe({
      next: () => {
        this.message = "Empleado eliminado correctamente.";
        if (this.selectedEmployee?.numeroDocumento === employee.numeroDocumento) {
          this.clearForm();
        }
        this.loadDashboard();
      },
      error: (error) => this.error = error.message
    });
  }

  clearForm(): void {
    this.selectedEmployee = null;
    this.employeeForm.controls.numeroDocumento.enable();
    this.employeeForm.reset({
      numeroDocumento: '',
      documentType: 'dni',
      firstname: '',
      lastname: '',
      email: '',
      phone: '',
      cargo: 'Bibliotecario',
      password: ''
    });
  }

  saveRepartidor(): void {
    if (this.repartidorForm.invalid) {
      this.repartidorForm.markAllAsTouched();
      this.error = "Completa los campos obligatorios del repartidor.";
      return;
    }

    const repartidor = this.repartidorForm.getRawValue() as Repartidor;
    if (!this.selectedRepartidor && !repartidor.password) {
      this.error = "Ingresa una contraseña temporal para el repartidor.";
      return;
    }

    this.error = "";
    this.message = "";
    const request = this.selectedRepartidor
      ? this.adminService.actualizarRepartidor(this.selectedRepartidor.numeroDocumento, repartidor)
      : this.adminService.crearRepartidor(repartidor);

    request.subscribe({
      next: () => {
        this.message = this.selectedRepartidor ? "Repartidor actualizado correctamente." : "Repartidor creado correctamente.";
        this.clearRepartidorForm();
        this.loadStats();
        this.loadRepartidores();
      },
      error: (error) => this.error = error.message
    });
  }

  editRepartidor(repartidor: Repartidor): void {
    this.selectedRepartidor = repartidor;
    this.message = "";
    this.error = "";
    this.repartidorForm.patchValue({
      numeroDocumento: repartidor.numeroDocumento,
      documentType: 'dni',
      firstname: repartidor.firstname || '',
      lastname: repartidor.lastname || '',
      email: repartidor.email || '',
      phone: repartidor.phone || '',
      password: ''
    });
    this.repartidorForm.controls.numeroDocumento.disable();
  }

  eliminarRepartidor(repartidor: Repartidor): void {
    this.adminService.eliminarRepartidor(repartidor.numeroDocumento).subscribe({
      next: () => {
        this.message = "Repartidor eliminado correctamente.";
        if (this.selectedRepartidor?.numeroDocumento === repartidor.numeroDocumento) {
          this.clearRepartidorForm();
        }
        this.loadStats();
        this.loadRepartidores();
      },
      error: (error) => this.error = error.message
    });
  }

  clearRepartidorForm(): void {
    this.selectedRepartidor = null;
    this.repartidorForm.controls.numeroDocumento.enable();
    this.repartidorForm.reset({
      numeroDocumento: '',
      documentType: 'dni',
      firstname: '',
      lastname: '',
      email: '',
      phone: '',
      password: ''
    });
  }

  get adminShortName(): string {
    const firstName = this.accountFirstname.trim().split(/\s+/)[0] || "Admin";
    const firstLastName = this.accountLastname.trim().split(/\s+/)[0] || "";
    return `${firstName} ${firstLastName}`.trim();
  }

  get adminInitials(): string {
    const first = this.accountFirstname.trim().charAt(0);
    const last = this.accountLastname.trim().charAt(0);
    return `${first}${last}`.trim().toUpperCase() || "A";
  }

  saveAccount(): void {
    this.accountError = "";
    this.accountSuccess = "";

    if (!this.accountFirstname.trim() || !this.accountLastname.trim()) {
      this.accountError = "Completa nombres y apellidos.";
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
      next: (user) => {
        this.savingAccount = false;
        this.applyUserToAccount(user);
        this.accountSuccess = "Datos actualizados correctamente.";
      },
      error: (error) => {
        this.savingAccount = false;
        this.accountError = error.message || "No se pudo actualizar tu información personal.";
      }
    });
  }

  resetAccountForm(): void {
    this.loadCurrentUser();
    this.accountError = "";
    this.accountSuccess = "Cambios descartados.";
  }

  changePassword(): void {
    this.passwordError = "";
    this.passwordSuccess = "";

    if (!this.currentPassword || !this.newPassword || !this.confirmPassword) {
      this.passwordError = "Completa todos los campos de contraseña.";
      return;
    }

    if (this.newPassword.length < 8) {
      this.passwordError = "La nueva contraseña debe tener mínimo 8 caracteres.";
      return;
    }

    if (this.newPassword !== this.confirmPassword) {
      this.passwordError = "La confirmación no coincide con la nueva contraseña.";
      return;
    }

    this.savingPassword = true;
    this.usuarioService.cambiarContrasena(this.currentPassword, this.newPassword).subscribe({
      next: () => {
        this.savingPassword = false;
        this.clearPasswordFields();
        this.passwordSuccess = "Contraseña actualizada correctamente.";
      },
      error: (error) => {
        this.savingPassword = false;
        this.passwordError = error.message || "No se pudo cambiar la contraseña.";
      }
    });
  }

  logout(): void {
    this.loginService.logout();
    this.router.navigateByUrl('/iniciar-sesion');
  }

  applyAnalyticsRange(): void {
    this.loadAnalytics();
  }

  formatMoney(value?: number): string {
    return `S/ ${Number(value || 0).toFixed(2)}`;
  }

  exportEmployeesReport(): void {
    const rows = this.employees.map((employee) => ({
      "DNI": employee.numeroDocumento,
      "Nombres": employee.firstname,
      "Apellidos": employee.lastname,
      "Correo electrónico": employee.email,
      "Teléfono": employee.phone || "",
      "Cargo": employee.cargo || "",
      "Fecha de registro": employee.fechaRegistro || ""
    }));
    this.downloadExcel("Reporte de empleados registrados", "reporte-empleados.xls", rows);
  }

  exportRepartidoresReport(): void {
    const rows = this.repartidores.map((repartidor) => ({
      "DNI": repartidor.numeroDocumento,
      "Nombres": repartidor.firstname,
      "Apellidos": repartidor.lastname,
      "Correo electrónico": repartidor.email,
      "Teléfono": repartidor.phone || "",
      "Fecha de registro": repartidor.fechaRegistro || ""
    }));
    this.downloadExcel("Reporte de repartidores registrados", "reporte-repartidores.xls", rows);
  }

  exportSummaryReport(): void {
    this.downloadExcel("Reporte de resumen general", "reporte-resumen-general.xls", [
      { "Indicador": "Usuarios lectores", "Valor": this.stats.usuarios },
      { "Indicador": "Empleados", "Valor": this.stats.empleados },
      { "Indicador": "Repartidores", "Valor": this.stats.repartidores },
      { "Indicador": "Administradores", "Valor": this.stats.administradores },
      { "Indicador": "Libros registrados", "Valor": this.stats.libros },
      { "Indicador": "Libros disponibles", "Valor": this.stats.librosDisponibles }
    ]);
  }

  exportAnalyticsReport(): void {
    if (!this.analytics) {
      this.reportMessage = "Carga las analíticas antes de exportar.";
      return;
    }

    this.downloadExcel("Reporte de analíticas", "reporte-analiticas.xls", [
      { "Indicador": "Rango desde", "Valor": this.analyticsStartDate },
      { "Indicador": "Rango hasta", "Valor": this.analyticsEndDate },
      { "Indicador": "Préstamos registrados", "Valor": this.analytics.totalPrestamos },
      { "Indicador": "Devoluciones registradas", "Valor": this.analytics.totalDevoluciones },
      { "Indicador": "Multas generadas", "Valor": this.analytics.totalMultas },
      { "Indicador": "Multas pendientes", "Valor": this.formatMoney(this.analytics.montoMultasPendientes) },
      { "Indicador": "Multas pagadas", "Valor": this.formatMoney(this.analytics.montoMultasPagadas) }
    ]);
  }

  private downloadExcel(title: string, fileName: string, rows: Array<Record<string, string | number>>): void {
    if (rows.length === 0) {
      this.reportMessage = "No hay información disponible para exportar.";
      return;
    }

    const headers = Object.keys(rows[0]);
    const generatedAt = new Date().toLocaleString('es-PE', {
      dateStyle: 'short',
      timeStyle: 'short'
    });
    const columns = headers.length;
    const html = `
      <html>
        <head>
          <meta charset="UTF-8">
          <style>
            body { font-family: Arial, sans-serif; color: #1f2933; }
            table { border-collapse: collapse; width: 100%; }
            th, td { border: 1px solid #d8c2c7; padding: 8px 10px; font-size: 12px; }
            th { background: #98001f; color: #ffffff; font-weight: 700; text-transform: uppercase; }
            td { background: #ffffff; }
            .title { background: #98001f; color: #ffffff; font-size: 18px; font-weight: 700; text-align: center; }
            .meta-label { background: #f7e9ed; color: #98001f; font-weight: 700; }
            .meta-value { background: #fdf7f8; }
          </style>
        </head>
        <body>
          <table>
            <tr><td class="title" colspan="${columns}">${this.escapeHtml(title)}</td></tr>
            <tr>
              <td class="meta-label">Generado el</td>
              <td class="meta-value" colspan="${Math.max(columns - 1, 1)}">${this.escapeHtml(generatedAt)}</td>
            </tr>
            <tr>${headers.map(() => '<td></td>').join("")}</tr>
            <tr>${headers.map((header) => `<th>${this.escapeHtml(header)}</th>`).join("")}</tr>
            ${rows.map((row) => `
              <tr>${headers.map((header) => `<td>${this.escapeHtml(row[header])}</td>`).join("")}</tr>
            `).join("")}
          </table>
        </body>
      </html>
    `;
    const blob = new Blob([html], { type: "application/vnd.ms-excel;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = fileName;
    link.click();
    URL.revokeObjectURL(url);
    this.reportMessage = `Reporte exportado: ${fileName}`;
  }

  private escapeHtml(value: string | number | undefined): string {
    return `${value ?? ""}`
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#039;");
  }
  private addDays(date: Date, days: number): Date {
    const copy = new Date(date);
    copy.setDate(copy.getDate() + days);
    return copy;
  }

  private formatDateInput(date: Date): string {
    const year = date.getFullYear();
    const month = `${date.getMonth() + 1}`.padStart(2, '0');
    const day = `${date.getDate()}`.padStart(2, '0');
    return `${year}-${month}-${day}`;
  }

  private renderAnalyticsChart(): void {
    if (!this.analyticsChart?.nativeElement || !this.analytics) {
      return;
    }

    this.destroyChart();
    const labels = this.analytics.mensual.map((item) => item.periodo);
    const config: ChartConfiguration<'bar'> = {
      type: 'bar',
      data: {
        labels,
        datasets: [
          {
            label: 'Préstamos',
            data: this.analytics.mensual.map((item) => item.prestamos),
            backgroundColor: 'rgba(176, 0, 32, 0.72)',
            borderColor: '#B00020',
            borderWidth: 1,
            borderRadius: 6
          },
          {
            label: 'Devoluciones',
            data: this.analytics.mensual.map((item) => item.devoluciones),
            backgroundColor: 'rgba(31, 122, 82, 0.72)',
            borderColor: '#1f7a52',
            borderWidth: 1,
            borderRadius: 6
          },
          {
            label: 'Multas',
            data: this.analytics.mensual.map((item) => item.multas),
            backgroundColor: 'rgba(209, 138, 0, 0.72)',
            borderColor: '#d18a00',
            borderWidth: 1,
            borderRadius: 6
          }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        scales: {
          x: {
            ticks: {
              display: false
            }
          },
          y: {
            beginAtZero: true,
            ticks: {
              precision: 0
            }
          }
        }
      }
    };

    this.chart = new Chart(this.analyticsChart.nativeElement, config);
  }

  private destroyChart(): void {
    if (this.chart) {
      this.chart.destroy();
      this.chart = undefined;
    }
  }

  private loadCurrentUser(): void {
    this.usuarioService.getMiCuenta().subscribe({
      next: (user) => this.applyUserToAccount(user),
      error: (error) => {
        this.accountError = error.message || "No se pudo cargar tu información.";
      }
    });
  }

  private applyUserToAccount(user: Usuario): void {
    this.accountFirstname = user.firstname || "";
    this.accountLastname = user.lastname || "";
    this.accountDocument = user.numeroDocumento || "";
    this.accountType = user.documentType || "dni";
    this.accountEmail = user.email || "";
    this.accountPhone = user.phone || "";
  }

  private clearPasswordFields(): void {
    this.currentPassword = "";
    this.newPassword = "";
    this.confirmPassword = "";
  }
}



