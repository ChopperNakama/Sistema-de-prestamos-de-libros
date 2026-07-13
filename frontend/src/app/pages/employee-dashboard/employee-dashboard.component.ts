import { Component, OnInit } from '@angular/core';
import { FormBuilder, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { LoginService } from '../../services/auth/login.service';
import { Book, Ejemplar } from '../../services/book/book';
import { BookService } from '../../services/book/book.service';
import { Fine, LoanSummary } from '../../services/loan/loan';
import { UsuarioResumen } from '../../services/loan/loan';
import { LoanService } from '../../services/loan/loan.service';
import { RepartidorDelivery } from '../../services/repartidor/repartidor';
import { RepartidorService } from '../../services/repartidor/repartidor.service';
import { UsuarioService } from '../../services/usuario/usuario.service';
import { Usuario } from '../../services/auth/usuario';

interface LoanCalendarDay {
  dateKey: string;
  dayNumber: number;
  inMonth: boolean;
  total: number;
  isToday: boolean;
  isSelected: boolean;
}

@Component({
  selector: 'app-employee-dashboard',
  templateUrl: './employee-dashboard.component.html',
  styleUrls: ['./employee-dashboard.component.css']
})
export class EmployeeDashboardComponent implements OnInit {
  today = new Date();
  currentYear = new Date().getFullYear();
  years = Array.from({ length: this.currentYear - 2000 + 1 }, (_, i) => this.currentYear - i);
  activeModule: 'operaciones' | 'catalogo' | 'reservas' | 'envios' | 'prestamos' | 'devoluciones' | 'multas' | 'cuenta' = 'operaciones';
  books: Book[] = [];
  selectedBook: Book | null = null;
  search = "";
  selectedCategory = "";
  loadingBooks = false;
  uploadingCover = false;
  bookMessage = "";
  bookError = "";
  coverFileName = "";
  copies: Ejemplar[] = [];
  loadingCopies = false;
  showCopiesPanel = false;
  selectedCopy: Ejemplar | null = null;
  copyBarcode = "";
  copyStatus = "DISPONIBLE";
  copyLocation = "Sala principal";
  libraryLocations = [
    "Sala principal",
    "Sala infantil",
    "Sala de lectura",
    "Sala de estudio",
    "Archivo",
    "Deposito",
    "Hemeroteca",
    "Area digital"
  ];
  userDniSearch = "";
  userLoans: LoanSummary[] = [];
  usersWithReservations: UsuarioResumen[] = [];
  reservationUserSearch = "";
  loadingUsersWithReservations = false;
  selectedReservationUser: UsuarioResumen | null = null;
  loadingUserLoans = false;
  reservationLoadError = "";
  employeeLoans: LoanSummary[] = [];
  loanCalendarMonth = new Date(new Date().getFullYear(), new Date().getMonth(), 1);
  selectedLoanDate = this.toDateKey(new Date());
  weekDays = ['Lun', 'Mar', 'Mie', 'Jue', 'Vie', 'Sab', 'Dom'];
  returnLoans: LoanSummary[] = [];
  returnUsers: UsuarioResumen[] = [];
  returnUserSearch = "";
  returnBookSearch = "";
  loadingReturnUsers = false;
  selectedReturnUser: UsuarioResumen | null = null;
  loadingReturnUserLoans = false;
  returnLoadError = "";
  sendingReminders = false;
  selectedReturnLoan: LoanSummary | null = null;
  searchingLoans = false;
  searchingReturns = false;
  loadingEmployeeLoans = false;
  returningLoanId: number | null = null;
  deliveringLoanId: number | null = null;
  cancellingReservationId: number | null = null;
  loanSearchError = "";
  loanSearchMessage = "";
  employeeLoanError = "";
  returnDniSearch = "";
  returnSearchError = "";
  returnSearchMessage = "";
  returnBookState = "BUENO";
  returnObservation = "";
  categories = ["Literatura", "Historia", "Ciencia", "Tecnologia", "Arte", "Infantil", "Referencia", "Educacion"];
  newCategoryName = "";
  categoryMessage = "";
  categoryError = "";
  activeLoansCount = 0;
  fines: Fine[] = [];
  loadingFines = false;
  fineError = "";
  envios: RepartidorDelivery[] = [];
  loadingEnvios = false;
  envioError = "";
  accountFirstname = "";
  accountLastname = "";
  accountDocument = "";
  accountType = "";
  accountEmail = "";
  accountPhone = "";
  accountCreated = "";
  accountError = "";
  accountSuccess = "";
  savingAccount = false;
  currentPassword = "";
  newPassword = "";
  confirmPassword = "";
  passwordError = "";
  passwordSuccess = "";
  savingPassword = false;
  bookForm = this.formBuilder.group({
    titulo: ['', Validators.required],
    autor: ['', Validators.required],
    editorial: ['', Validators.required],
    anio: [null as number | null, [Validators.required, Validators.max(this.currentYear)]],
    isbn: ['', Validators.required],
    categoria: ['', Validators.required],
    precio: [0 as number | null, [Validators.required, Validators.min(0)]],
    imagenUrl: ['', Validators.required],
  });

  get availableBooksCount(): number {
    return this.books.filter((book) => book.disponible).length;
  }

  get availableCopiesCount(): number {
    return this.books.reduce((total, book) => total + (book.copiasDisponibles || 0), 0);
  }

  get totalCopiesCount(): number {
    return this.books.reduce((total, book) => total + (book.copiasTotales || 0), 0);
  }

  get filteredReturnUsers(): UsuarioResumen[] {
    const term = this.returnUserSearch.trim().toLowerCase();
    if (!term) {
      return this.returnUsers;
    }

    return this.returnUsers.filter((user) => [
      user.nombre,
      user.apellido,
      user.numeroDocumento,
      `${user.nombre || ''} ${user.apellido || ''}`
    ].join(' ').toLowerCase().includes(term));
  }

  get filteredReturnLoans(): LoanSummary[] {
    const term = this.returnBookSearch.trim().toLowerCase();
    if (!term) {
      return this.returnLoans;
    }

    return this.returnLoans.filter((loan) => [
      loan.titulo,
      loan.autor,
      loan.codigoBarras,
      loan.tipoPrestamo,
      this.formatLoanType(loan.tipoPrestamo || '')
    ].join(' ').toLowerCase().includes(term));
  }

  get filteredReservationUsers(): UsuarioResumen[] {
    const term = this.reservationUserSearch.trim().toLowerCase();
    if (!term) {
      return this.usersWithReservations;
    }

    return this.usersWithReservations.filter((user) => [
      user.nombre,
      user.apellido,
      user.numeroDocumento,
      `${user.nombre || ''} ${user.apellido || ''}`
    ].join(' ').toLowerCase().includes(term));
  }

  get employeeShortName(): string {
    const firstName = this.accountFirstname.trim().split(/\s+/)[0] || "Empleado";
    const firstLastName = this.accountLastname.trim().split(/\s+/)[0] || "";
    return `${firstName} ${firstLastName}`.trim();
  }

  get employeeInitials(): string {
    const first = this.accountFirstname.trim().charAt(0);
    const last = this.accountLastname.trim().charAt(0);
    return `${first}${last}`.trim().toUpperCase() || "EM";
  }

  constructor(
    private loginService: LoginService,
    private router: Router,
    private bookService: BookService,
    private loanService: LoanService,
    private repartidorService: RepartidorService,
    private userService: UsuarioService,
    private formBuilder: FormBuilder
  ) { }

  ngOnInit(): void {
    this.loginService.currentUserLoginOn.subscribe({
      next: (userLoginOn) => {
        if (!userLoginOn) {
          this.router.navigateByUrl('/iniciar-sesion');
          return;
        }

        if (this.loginService.role !== 'EMPLEADO') {
          this.router.navigateByUrl(this.loginService.getHomeRouteByRole());
          return;
        }

        this.loadBooks();
        this.loadActiveLoansCount();
        this.loadCurrentUser();
      }
    });
  }

  loadActiveLoansCount(): void {
    this.loanService.countActiveLoans().subscribe({
      next: (count) => this.activeLoansCount = count,
      error: () => this.activeLoansCount = 0
    });
  }

  logout(): void {
    this.loginService.logout();
    this.router.navigateByUrl('/iniciar-sesion');
  }

  setModule(moduleName: 'operaciones' | 'catalogo' | 'reservas' | 'envios' | 'prestamos' | 'devoluciones' | 'multas' | 'cuenta'): void {
    this.activeModule = moduleName;
    this.reservationLoadError = "";
    this.loanSearchError = "";
    this.loanSearchMessage = "";
    this.employeeLoanError = "";
    this.returnSearchError = "";
    this.returnSearchMessage = "";
    this.bookError = "";
    this.bookMessage = "";
    this.fineError = "";
    this.envioError = "";
    this.accountError = "";
    this.accountSuccess = "";
    this.passwordError = "";
    this.passwordSuccess = "";

    if (moduleName === 'prestamos') {
      this.loadEmployeeLoans();
    }
    if (moduleName === 'envios') {
      this.loadEnvios();
    }
    if (moduleName === 'reservas') {
      this.selectedReservationUser = null;
      this.userLoans = [];
      this.loadUsersWithReservations();
    }
    if (moduleName === 'devoluciones') {
      this.selectedReturnUser = null;
      this.returnLoans = [];
      this.returnBookSearch = "";
      this.selectedReturnLoan = null;
      this.loadReturnUsers();
    }
    if (moduleName === 'multas') {
      this.loadFines();
    }
    if (moduleName === 'cuenta') {
      this.clearPasswordFields();
      this.loadCurrentUser();
    }
  }

  loadUsersWithReservations(): void {
    this.loadingUsersWithReservations = true;
    this.reservationLoadError = "";
    this.loanService.listUsersWithActiveReservations().subscribe({
      next: (users) => {
        this.usersWithReservations = users;
        this.loadingUsersWithReservations = false;
      },
      error: (error) => {
        this.usersWithReservations = [];
        this.reservationLoadError = error.message || "No se pudieron cargar los usuarios.";
        this.loadingUsersWithReservations = false;
      }
    });
  }

  selectUserReservations(user: UsuarioResumen): void {
    this.selectedReservationUser = user;
    this.userLoans = [];
    this.reservationLoadError = "";
    this.loadingUserLoans = true;
    this.loanService.findByUserDni(user.numeroDocumento).subscribe({
      next: (loans) => {
        this.userLoans = loans;
        this.loadingUserLoans = false;
      },
      error: (error) => {
        this.reservationLoadError = error.message || "No se pudieron cargar los préstamos del usuario.";
        this.loadingUserLoans = false;
      }
    });
  }

  clearUserSelection(): void {
    this.selectedReservationUser = null;
    this.userLoans = [];
    this.reservationLoadError = "";
  }

  markDelivered(loan: LoanSummary): void {
    this.loanSearchError = "";
    this.loanSearchMessage = "";

    if (!loan.idPrestamo) {
      this.loanSearchError = "Selecciona un préstamo válido.";
      return;
    }

    this.deliveringLoanId = loan.idPrestamo;
    this.loanService.markDelivered(loan.idPrestamo).subscribe({
      next: (updatedLoan) => {
        this.userLoans = this.userLoans.map((item) =>
          item.idPrestamo === updatedLoan.idPrestamo ? updatedLoan : item
        );
        this.deliveringLoanId = null;
        this.loanSearchMessage = "Préstamo marcado como entregado y notificacion enviada al usuario.";
      },
      error: (error) => {
        this.deliveringLoanId = null;
        this.loanSearchError = error.message || "No se pudo marcar el préstamo como entregado.";
      }
    });
  }

  confirmReservation(loan: LoanSummary): void {
    this.reservationLoadError = "";

    if (!loan.idReserva) {
      this.reservationLoadError = "Selecciona una reserva válida.";
      return;
    }

    this.deliveringLoanId = loan.idReserva;
    this.loanService.confirmReservation(loan.idReserva).subscribe({
      next: () => {
        this.deliveringLoanId = null;
        if (this.selectedReservationUser) {
          this.selectUserReservations(this.selectedReservationUser);
        }
        this.loadEmployeeLoans();
        this.loadFines();
        this.loadBooks();
        this.loadActiveLoansCount();
        this.loadUsersWithReservations();
        this.loadActiveLoansCount();
      },
      error: (error) => {
        this.deliveringLoanId = null;
        this.reservationLoadError = error.message || "No se pudo confirmar la reserva.";
      }
    });
  }

  cancelReservation(loan: LoanSummary): void {
    this.reservationLoadError = "";

    if (!loan.idReserva) {
      this.reservationLoadError = "Selecciona una reserva válida.";
      return;
    }

    this.cancellingReservationId = loan.idReserva;
    this.loanService.cancelReservation(loan.idReserva).subscribe({
      next: () => {
        this.cancellingReservationId = null;
        if (this.selectedReservationUser) {
          this.selectUserReservations(this.selectedReservationUser);
        }
        this.loadBooks();
        this.loadUsersWithReservations();
        this.loadActiveLoansCount();
      },
      error: (error) => {
        this.cancellingReservationId = null;
        this.reservationLoadError = error.message || "No se pudo cancelar la reserva.";
      }
    });
  }

  canMarkDelivered(loan: LoanSummary): boolean {
    return !['ENTREGADO', 'DEVUELTO', 'CANCELADO'].includes((loan.estadoPrestamo || '').toUpperCase());
  }

  isActiveReservation(loan: LoanSummary): boolean {
    const estado = (loan.estadoReserva || '').toUpperCase();
    return !!loan.idReserva && (estado === 'PENDIENTE' || estado === 'PAGADA');
  }

  canCancelReservation(loan: LoanSummary): boolean {
    return !!loan.idReserva && (loan.estadoReserva || '').toUpperCase() === 'PENDIENTE';
  }

  displayStatus(loan: LoanSummary): string {
    if (loan.estadoReserva === 'PAGADA') return 'Pagado - Pendiente de entrega';
    return loan.estadoReserva || loan.estadoPrestamo || 'Pendiente';
  }

  displayLoanStatus(loan: LoanSummary): string {
    if ((loan.tipoPrestamo || '').toUpperCase() === 'DELIVERY') {
      return this.formatDeliveryStatus(loan.estadoDelivery || loan.estadoPrestamo);
    }

    const value = (loan.estadoPrestamo || '').toUpperCase();
    const labels: Record<string, string> = {
      ENTREGADO: 'Entregado',
      DEVUELTO: 'Devuelto',
      PENDIENTE_ENTREGA: 'Pendiente de entrega'
    };
    return labels[value] || loan.estadoPrestamo || 'Pendiente';
  }

  isLoanDelivered(loan: LoanSummary): boolean {
    return (loan.estadoPrestamo || '').toUpperCase() === 'ENTREGADO'
      && ((loan.tipoPrestamo || '').toUpperCase() !== 'DELIVERY'
        || (loan.estadoDelivery || '').toUpperCase() === 'ENTREGADO');
  }

  get reservationRows(): LoanSummary[] {
    return this.userLoans.filter((loan) => !!loan.idReserva);
  }

  loadEmployeeLoans(): void {
    this.loadingEmployeeLoans = true;
    this.employeeLoanError = "";
    this.loanService.listEmployeeLoans().subscribe({
      next: (loans) => {
        this.employeeLoans = loans;
        this.loadingEmployeeLoans = false;
      },
      error: (error) => {
        this.employeeLoans = [];
        this.employeeLoanError = error.message || "No se pudieron cargar los préstamos realizados.";
        this.loadingEmployeeLoans = false;
      }
    });
  }

  previousLoanMonth(): void {
    this.loanCalendarMonth = new Date(this.loanCalendarMonth.getFullYear(), this.loanCalendarMonth.getMonth() - 1, 1);
  }

  nextLoanMonth(): void {
    this.loanCalendarMonth = new Date(this.loanCalendarMonth.getFullYear(), this.loanCalendarMonth.getMonth() + 1, 1);
  }

  selectLoanDate(day: LoanCalendarDay): void {
    this.selectLoanDateByKey(day.dateKey);
  }

  private selectLoanDateByKey(dateKey: string): void {
    this.selectedLoanDate = dateKey;
    const [year, month] = dateKey.split('-').map(Number);
    if (year && month) {
      this.loanCalendarMonth = new Date(year, month - 1, 1);
    }
  }

  get loanCalendarMonthLabel(): string {
    return this.loanCalendarMonth.toLocaleDateString('es-PE', {
      month: 'long',
      year: 'numeric'
    });
  }

  get selectedLoanDateLabel(): string {
    const [year, month, day] = this.selectedLoanDate.split('-').map(Number);
    if (!year || !month || !day) {
      return 'Sin fecha';
    }
    return new Date(year, month - 1, day).toLocaleDateString('es-PE', {
      day: '2-digit',
      month: 'long',
      year: 'numeric'
    });
  }

  get loanCalendarDays(): LoanCalendarDay[] {
    const year = this.loanCalendarMonth.getFullYear();
    const month = this.loanCalendarMonth.getMonth();
    const firstDay = new Date(year, month, 1);
    const mondayOffset = (firstDay.getDay() + 6) % 7;
    const start = new Date(year, month, 1 - mondayOffset);
    const todayKey = this.toDateKey(new Date());

    return Array.from({ length: 42 }, (_, index) => {
      const date = new Date(start.getFullYear(), start.getMonth(), start.getDate() + index);
      const dateKey = this.toDateKey(date);
      return {
        dateKey,
        dayNumber: date.getDate(),
        inMonth: date.getMonth() === month,
        total: this.countLoansByDate(dateKey),
        isToday: dateKey === todayKey,
        isSelected: dateKey === this.selectedLoanDate
      };
    });
  }

  get loansForSelectedDate(): LoanSummary[] {
    return this.employeeLoans.filter((loan) => this.toDateKey(loan.fechaPrestamo) === this.selectedLoanDate);
  }

  private countLoansByDate(dateKey: string): number {
    return this.employeeLoans.filter((loan) => this.toDateKey(loan.fechaPrestamo) === dateKey).length;
  }

  private toDateKey(value?: string | Date): string {
    if (!value) {
      return '';
    }
    if (value instanceof Date) {
      const year = value.getFullYear();
      const month = `${value.getMonth() + 1}`.padStart(2, '0');
      const day = `${value.getDate()}`.padStart(2, '0');
      return `${year}-${month}-${day}`;
    }
    return value.substring(0, 10);
  }

  loadReturnUsers(): void {
    this.loadingReturnUsers = true;
    this.returnLoadError = "";
    this.loanService.listUsersWithActiveLoans().subscribe({
      next: (users) => {
        this.returnUsers = users;
        this.loadingReturnUsers = false;
      },
      error: (error) => {
        this.returnUsers = [];
        this.returnLoadError = error.message || "No se pudieron cargar los usuarios.";
        this.loadingReturnUsers = false;
      }
    });
  }

  sendReminders(): void {
    this.sendingReminders = true;
    this.returnLoadError = "";
    this.loanService.sendReminders().subscribe({
      next: (count) => {
        this.sendingReminders = false;
        this.returnLoadError = "";
        this.returnSearchMessage = count > 0
          ? `Recordatorios enviados a ${count} usuario(s).`
          : "No hay préstamos activos para recordar.";
      },
      error: (error) => {
        this.sendingReminders = false;
        this.returnSearchError = error.message || "No se pudieron enviar los recordatorios.";
      }
    });
  }

  selectReturnUser(user: UsuarioResumen): void {
    this.selectedReturnUser = user;
    this.returnLoans = [];
    this.returnBookSearch = "";
    this.returnLoadError = "";
    this.loadingReturnUserLoans = true;
    this.loanService.findReturnDetailsByUserDni(user.numeroDocumento).subscribe({
      next: (loans) => {
        this.returnLoans = loans.filter((loan) =>
          !!loan.idPrestamo && !['DEVUELTO', 'CANCELADO'].includes((loan.estadoPrestamo || '').toUpperCase())
        );
        this.loadingReturnUserLoans = false;
      },
      error: (error) => {
        this.returnLoadError = error.message || "No se pudieron cargar los préstamos del usuario.";
        this.loadingReturnUserLoans = false;
      }
    });
  }

  clearReturnUserSelection(): void {
    this.selectedReturnUser = null;
    this.returnLoans = [];
    this.returnBookSearch = "";
    this.returnLoadError = "";
    this.selectedReturnLoan = null;
  }

  isOverdue(loan: LoanSummary): boolean {
    if (!loan.fechaLimite) return false;
    const due = new Date(loan.fechaLimite);
    const now = new Date();
    return due < now;
  }

  remainingTime(loan: LoanSummary): string {
    if (!loan.fechaLimite) return 'Sin fecha';
    const due = new Date(loan.fechaLimite);
    const now = new Date();
    const diffMs = due.getTime() - now.getTime();
    const diffDays = Math.ceil(diffMs / (1000 * 60 * 60 * 24));
    if (diffDays < 0) return `Vencido hace ${Math.abs(diffDays)} días`;
    if (diffDays === 0) return 'Vence hoy';
    if (diffDays === 1) return 'Vence mañana';
    return `${diffDays} días`;
  }

  selectReturnLoan(loan: LoanSummary): void {
    this.selectedReturnLoan = loan;
    this.returnBookState = "BUENO";
    this.returnObservation = "";
    this.returnSearchError = "";
    this.returnSearchMessage = "";
  }

  registerReturn(): void {
    this.returnSearchError = "";
    this.returnSearchMessage = "";

    if (!this.selectedReturnLoan?.idPrestamo) {
      this.returnSearchError = "Selecciona un préstamo para registrar la devolución.";
      return;
    }

    this.returningLoanId = this.selectedReturnLoan.idEjemplar || this.selectedReturnLoan.idPrestamo;
    this.loanService.registerReturn(this.selectedReturnLoan.idPrestamo, {
      idEjemplar: this.selectedReturnLoan.idEjemplar,
      estadoLibro: this.returnBookState,
      observacion: this.returnObservation
    }).subscribe({
      next: (response) => {
        this.returningLoanId = null;
        this.returnSearchMessage = response.message || "Devolución registrada correctamente.";
        this.selectedReturnLoan = null;
        if (this.selectedReturnUser) {
          this.selectReturnUser(this.selectedReturnUser);
        }
        this.loadEmployeeLoans();
        this.loadBooks();
        this.loadActiveLoansCount();
      },
      error: (error) => {
        this.returningLoanId = null;
        this.returnSearchError = error.message || "No se pudo registrar la devolución.";
      }
    });
  }

  formatLoanType(value: string): string {
    return value === 'DELIVERY' ? 'Delivery' : 'Recojo en biblioteca';
  }

  loadBooks(): void {
    this.loadingBooks = true;
    this.bookService.list({
      search: this.search,
      categoria: this.selectedCategory
    }).subscribe({
      next: (books) => {
        this.books = books;
        this.loadingBooks = false;
      },
      error: () => {
        this.bookError = "No se pudo cargar el catálogo.";
        this.loadingBooks = false;
      }
    });
  }

  filterByCategory(category: string): void {
    this.selectedCategory = this.selectedCategory === category ? "" : category;
    this.loadBooks();
  }

  addCategory(): void {
    const name = this.newCategoryName.trim();
    if (!name) return;
    if (this.categories.includes(name)) {
      this.categoryError = "La categoría ya existe.";
      return;
    }
    this.categories.push(name);
    this.newCategoryName = "";
    this.categoryMessage = `Categoría "${name}" agregada.`;
    this.categoryError = "";
  }

  removeCategory(cat: string): void {
    this.categories = this.categories.filter(c => c !== cat);
    this.categoryMessage = `Categoría "${cat}" eliminada.`;
    this.categoryError = "";
  }

  saveBook(): void {
    if (this.bookForm.invalid) {
      this.bookForm.markAllAsTouched();
      this.bookError = "El título del libro es obligatorio.";
      return;
    }

    const book = this.bookForm.value as Book;
    const request = this.selectedBook?.idLibro
      ? this.bookService.update(this.selectedBook.idLibro, book)
      : this.bookService.create(book);

    this.bookError = "";
    this.bookMessage = "";
    request.subscribe({
      next: () => {
        this.bookMessage = this.selectedBook ? "Libro actualizado correctamente." : "Libro registrado correctamente.";
        this.clearForm();
        this.loadBooks();
      },
      error: (error) => {
        this.bookError = error.message || "No se pudo guardar el libro.";
      }
    });
  }

  editBook(book: Book): void {
    this.selectedBook = book;
    this.bookMessage = "";
    this.bookError = "";
    this.coverFileName = book.imagenUrl ? "Portada actual" : "";
    this.bookForm.patchValue({
      titulo: book.titulo,
      autor: book.autor || "",
      editorial: book.editorial || "",
      anio: book.anio || null,
      isbn: book.isbn || "",
      categoria: book.categoria || "",
      imagenUrl: book.imagenUrl || "",
      precio: book.precio || 0,
    });
    this.selectedCopy = null;
    this.copyBarcode = "";
    this.copyStatus = "DISPONIBLE";
    this.copyLocation = "Sala principal";
    this.showCopiesPanel = false;
    this.copies = [];
  }

  deleteBook(book: Book): void {
    if (!book.idLibro) {
      return;
    }

    this.bookService.delete(book.idLibro).subscribe({
      next: () => {
        this.bookMessage = "Libro eliminado correctamente.";
        if (this.selectedBook?.idLibro === book.idLibro) {
          this.clearForm();
        }
        this.loadBooks();
      },
      error: (error) => {
        this.bookError = error.message || "No se pudo eliminar el libro.";
      }
    });
  }

  onCoverSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];

    if (!file) {
      return;
    }

    if (!['image/jpeg', 'image/png'].includes(file.type)) {
      this.bookError = "La portada debe estar en formato JPG o PNG.";
      input.value = "";
      return;
    }

    this.uploadingCover = true;
    this.bookError = "";
    this.bookMessage = "";
    this.coverFileName = file.name;

    this.bookService.uploadCover(file).subscribe({
      next: (response) => {
        this.bookForm.patchValue({ imagenUrl: response.imagenUrl });
        this.uploadingCover = false;
      },
      error: (error) => {
        this.bookError = error.message || "No se pudo subir la portada.";
        this.coverFileName = "";
        this.uploadingCover = false;
      }
    });
  }

  clearForm(): void {
    this.selectedBook = null;
    this.selectedCopy = null;
    this.copies = [];
    this.coverFileName = "";
    this.bookForm.reset({
      titulo: "",
      autor: "",
      editorial: "",
      anio: null,
      isbn: "",
      categoria: "",
      imagenUrl: "",
      precio: 0,
    });
    this.copyBarcode = "";
    this.copyStatus = "DISPONIBLE";
    this.copyLocation = "Sala principal";
    this.showCopiesPanel = false;
  }

  selectBookForCopies(book: Book): void {
    this.selectedBook = book;
    this.showCopiesPanel = true;
    this.selectedCopy = null;
    this.copyBarcode = "";
    this.copyStatus = "DISPONIBLE";
    this.copyLocation = "Sala principal";
    this.loadCopies(book);
  }

  loadCopies(book: Book | null = this.selectedBook): void {
    if (!book?.idLibro) {
      this.copies = [];
      return;
    }

    this.loadingCopies = true;
    this.bookService.listCopies(book.idLibro).subscribe({
      next: (copies) => {
        this.copies = copies;
        this.loadingCopies = false;
      },
      error: () => {
        this.bookError = "No se pudieron cargar los ejemplares.";
        this.loadingCopies = false;
      }
    });
  }

  addCopy(book: Book | null = this.selectedBook): void {
    if (!book?.idLibro) {
      this.bookError = "Selecciona un libro para registrar ejemplares.";
      return;
    }

    if (!this.copyBarcode.trim()) {
      this.bookError = "Ingresa el código de barras del ejemplar.";
      return;
    }

    this.bookError = "";
    this.bookMessage = "";
    this.bookService.addCopy(book.idLibro, this.copyBarcode, this.copyLocation).subscribe({
      next: () => {
        this.bookMessage = "Ejemplar registrado correctamente.";
        this.copyBarcode = "";
        this.loadCopies(book);
        this.loadBooks();
      },
      error: (error) => {
        this.bookError = error.message || "No se pudieron registrar los ejemplares.";
      }
    });
  }

  editCopy(copy: Ejemplar): void {
    this.selectedCopy = copy;
    this.copyBarcode = copy.codigoBarras;
    this.copyStatus = copy.estado || "DISPONIBLE";
    this.copyLocation = copy.ubicacion || "Sala principal";
    this.bookError = "";
    this.bookMessage = "";
  }

  cancelCopyEdit(): void {
    this.selectedCopy = null;
    this.copyBarcode = "";
    this.copyStatus = "DISPONIBLE";
    this.copyLocation = "Sala principal";
  }

  saveCopy(): void {
    if (!this.selectedBook?.idLibro || !this.selectedCopy) {
      this.bookError = "Selecciona un ejemplar para editar.";
      return;
    }

    if (!this.copyBarcode.trim()) {
      this.bookError = "Ingresa el código de barras del ejemplar.";
      return;
    }

    this.bookError = "";
    this.bookMessage = "";
    this.bookService.updateCopy(this.selectedBook.idLibro, this.selectedCopy.idEjemplar, {
      codigoBarras: this.copyBarcode,
      estado: this.copyStatus,
      ubicacion: this.copyLocation
    }).subscribe({
      next: () => {
        this.bookMessage = "Ejemplar actualizado correctamente.";
        this.cancelCopyEdit();
        this.loadCopies();
        this.loadBooks();
      },
      error: (error) => {
        this.bookError = error.message || "No se pudo actualizar el ejemplar.";
      }
    });
  }

  loadFines(): void {
    this.loadingFines = true;
    this.fineError = "";
    this.loanService.listFines().subscribe({
      next: (fines) => {
        this.fines = fines;
        this.loadingFines = false;
      },
      error: (error) => {
        this.fines = [];
        this.fineError = error.message || "No se pudieron cargar las multas.";
        this.loadingFines = false;
      }
    });
  }

  loadEnvios(): void {
    this.loadingEnvios = true;
    this.envioError = "";
    this.repartidorService.listarDeliveriesAprobados().subscribe({
      next: (envios) => {
        this.envios = envios;
        this.loadingEnvios = false;
      },
      error: (error) => {
        this.envios = [];
        this.envioError = error.message || "No se pudieron cargar los envios.";
        this.loadingEnvios = false;
      }
    });
  }

  formatDeliveryStatus(status?: string): string {
    const value = (status || '').toUpperCase();
    const labels: Record<string, string> = {
      PAGADO: 'Pagado',
      PENDIENTE_ENTREGA: 'Pendiente de entrega',
      EN_PROCESO_ENVIO: 'En proceso de envio',
      ENTREGADO: 'Entregado'
    };
    return labels[value] || status || 'Pendiente';
  }

  formatMoney(value?: number): string {
    return `S/ ${Number(value || 0).toFixed(2)}`;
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
    this.userService.cambiarContrasena(this.currentPassword, this.newPassword).subscribe({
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

  saveAccount(): void {
    this.accountError = "";
    this.accountSuccess = "";

    if (!this.accountFirstname.trim() || !this.accountLastname.trim()) {
      this.accountError = "Completa nombres y apellidos.";
      return;
    }

    this.savingAccount = true;
    this.userService.actualizarMiCuenta({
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
        this.accountError = error.message || "No se pudo actualizar la cuenta.";
      }
    });
  }

  resetAccountForm(): void {
    this.loadCurrentUser();
    this.accountError = "";
    this.accountSuccess = "Cambios descartados.";
  }

  private loadCurrentUser(): void {
    this.userService.getMiCuenta().subscribe({
      next: (user) => this.applyUserToAccount(user),
      error: (error) => {
        this.accountError = error.message || "No se pudo cargar tu información.";
      }
    });
  }

  private clearPasswordFields(): void {
    this.currentPassword = "";
    this.newPassword = "";
    this.confirmPassword = "";
  }

  private applyUserToAccount(user: Usuario): void {
    this.accountFirstname = user.firstname || "";
    this.accountLastname = user.lastname || "";
    this.accountDocument = user.numeroDocumento || "";
    this.accountType = user.documentType || "";
    this.accountEmail = user.email || "";
    this.accountPhone = user.phone || "";
    this.accountCreated = user.fechaRegistro || "";
  }
}


