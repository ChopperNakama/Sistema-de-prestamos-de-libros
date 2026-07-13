import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { LoginService } from '../../services/auth/login.service';
import { Book } from '../../services/book/book';
import { BookService } from '../../services/book/book.service';
import { LoanService } from '../../services/loan/loan.service';
import { DeliveryRequest, Fine, LoanResponse, LoanSummary, NotificationItem } from '../../services/loan/loan';
import { UsuarioService } from '../../services/usuario/usuario.service';
import { Usuario } from '../../services/auth/usuario';

@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.css']
})
export class DashboardComponent implements OnInit {
  private readonly mercadoPagoPendingKey = 'bnp_mercado_pago_pending';
  userLoginOn:boolean=false;
  activeView: 'home' | 'catalog' | 'loan' | 'delivery' | 'myLoans' | 'account' | 'returns' | 'fines' = 'home';
  books: Book[] = [];
  visibleBooks: Book[] = [];
  bookSearch = "";
  category = "";
  bookFilter: 'todos' | 'disponibles' | 'nodisponibles' = 'disponibles';
  selectedBook?: Book;
  reservationCart: Book[] = [];
  loanStartDate = "";
  loanEndDate = "";
  loanDays = 0;
  loanError = "";
  loanSuccess = "";
  reservationNoticeTitle = "";
  reservationNoticeMessage = "";
  showReservationNotice = false;
  loanBarcode = "";
  loanType: 'RECOJO_TIENDA' | 'DELIVERY' = 'RECOJO_TIENDA';
  requestingLoan = false;
  lastLoan?: LoanResponse;
  myLoans: LoanSummary[] = [];
  showLoanHistory = false;
  loanHistoryStartDate = "";
  loanHistoryEndDate = "";
  returnStartDate = "";
  returnEndDate = "";
  notifications: NotificationItem[] = [];
  myFines: Fine[] = [];
  loadingLoans = false;
  loadingFines = false;
  fineError = "";
  fineSuccess = "";
  mercadoPagoPaymentIdToSync = "";
  syncingMercadoPagoPayment = false;
  payingFineId: number | null = null;
  payingDeliveryId: number | null = null;
  deliveryPaymentError = "";
  deliveryDireccion = "";
  deliveryDistrito = "";
  deliveryReferencia = "";
  deliveryCiudad = "Lima";
  deliveryFecha = "";
  deliveryTurno = "Manana";
  deliveryObservaciones = "";
  deliveryError = "";
  deliverySuccess = "";
  requestingDelivery = false;
  deliveryDistricts = [
    "Lima Cercado", "Miraflores", "San Isidro", "San Borja", "Surco", "La Molina",
    "Barranco", "Chorrillos", "San Miguel", "Magdalena", "Jesus Maria", "Lince",
    "Pueblo Libre", "Brena", "Rimac", "Los Olivos", "San Martin de Porres"
  ];
  displayName = "Usuario BNP";
  userInitials = "U";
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
  categories = ["Literatura", "Historia", "Ciencia", "Tecnologia", "Arte", "Infantil", "Referencia", "Educacion"];

  showPaymentModal = false;
  paymentType: 'MULTA' | 'DELIVERY' | 'RESERVA_DELIVERY' = 'MULTA';
  paymentRef: number | null = null;
  paymentAmount = 0;
  cardNumber = "";
  cardExpiry = "";
  cardCvv = "";
  cardHolder = "";
  paymentProcessing = false;
  paymentModalError = "";
  mercadoPagoReturnHandled = false;

  get todayDate(): string {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  constructor(
    private loginService:LoginService,
    private router:Router,
    private route: ActivatedRoute,
    private bookService: BookService,
    private loanService: LoanService,
    private userService: UsuarioService
  ) { }

  ngOnInit(): void {
    this.loginService.currentUserLoginOn.subscribe({
      next:(userLoginOn) => {
        this.userLoginOn=userLoginOn;
        if (!userLoginOn) {
          this.router.navigateByUrl('/iniciar-sesion');
          return;
        }

        if (this.loginService.role !== 'USER') {
          this.router.navigateByUrl(this.loginService.getHomeRouteByRole());
          return;
        }

        this.loadCurrentUser();
        this.loadAvailableBooks();
        this.loadMyLoans();
        this.loadMyFines();
        this.loadNotifications();
        this.handleMercadoPagoReturn();
        this.syncPendingMercadoPagoPayments();
      }
    });

  }

  logout(): void {
    this.loginService.logout();
    this.router.navigateByUrl('/iniciar-sesion');
  }

  irBusqueda(): void {
    this.activeView = 'catalog';
    this.bookFilter = 'todos';
    this.loadAvailableBooks();
  }

  backHome(): void {
    this.activeView = 'home';
    this.showLoanHistory = false;
  }

  toggleLoanHistory(): void {
    this.showLoanHistory = !this.showLoanHistory;
    if (this.showLoanHistory) {
      this.initializeLoanHistoryRange();
      setTimeout(() => {
        document.getElementById('loanHistorySection')?.scrollIntoView({
          behavior: 'smooth',
          block: 'start'
        });
      });
    }
  }

  openMyLoans(): void {
    this.activeView = 'myLoans';
    this.showLoanHistory = false;
    this.loadMyLoans();
    this.loadNotifications();
  }

  openAccount(): void {
    this.activeView = 'account';
    this.accountError = "";
    this.accountSuccess = "";
    this.passwordError = "";
    this.passwordSuccess = "";
    this.loadCurrentUser();
  }

  irPrestamo(): void {
    alert('Módulo de préstamo pendiente de integrar.');
  }

  irDevolucion(): void {
    this.activeView = 'returns';
    this.initializeReturnRange();
    this.loadMyLoans();
  }

  openFines(): void {
    this.activeView = 'fines';
    this.fineError = "";
    this.fineSuccess = "";
    this.loadMyFines();
  }

  openLoanCatalog(): void {
    this.activeView = 'catalog';
    this.bookFilter = 'disponibles';
    this.loadAvailableBooks();
  }

  loadAvailableBooks(): void {
    this.bookService.list({
      search: this.bookSearch,
      categoria: this.category
    }).subscribe({
      next: (books) => {
        this.books = books;
        this.updateCategories(books);
        this.applyBookFilter();
      },
      error: () => {
        this.books = [];
        this.visibleBooks = [];
      }
    });
  }

  filterByCategory(category: string): void {
    this.category = this.category === category ? "" : category;
    this.loadAvailableBooks();
  }

  changeBookFilter(filter: 'todos' | 'disponibles' | 'nodisponibles'): void {
    this.bookFilter = filter;
    this.applyBookFilter();
  }

  requestBook(book: Book): void {
    if (this.pendingFines.length > 0) {
      this.activeView = 'fines';
      this.fineError = "No puedes reservar mas libros mientras tengas multas pendientes de pago.";
      return;
    }
    if (this.reservationCart.length > 0) {
      this.addBookToCart(book);
      this.activeView = 'loan';
      return;
    }
    this.openLoanForm(book);
  }

  openLoanForm(book: Book): void {
    if (this.pendingFines.length > 0) {
      this.activeView = 'fines';
      this.fineError = "No puedes reservar mas libros mientras tengas multas pendientes de pago.";
      return;
    }

    if (book.disponible === false || !book.idLibro) {
      return;
    }

    const today = this.formatDate(new Date());
    const limit = new Date();
    limit.setDate(limit.getDate() + 15);

    this.selectedBook = book;
    this.reservationCart = [book];
    this.loanStartDate = today;
    this.loanEndDate = this.formatDate(limit);
    this.loanError = "";
    this.loanSuccess = "";
    this.loanBarcode = book.codigoBarrasDisponible || "";
    this.loanType = 'RECOJO_TIENDA';
    this.prepareDeliveryForm();
    this.lastLoan = undefined;
    this.loanDays = 15;
    this.activeView = 'loan';
  }

  addBookToCart(book: Book): void {
    this.loanError = "";
    if (book.disponible === false || !book.idLibro) {
      return;
    }
    if (this.reservationCart.some((item) => item.idLibro === book.idLibro)) {
      this.loanError = "Ese libro ya esta en el carrito.";
      return;
    }
    if (this.reservationCart.length >= 2) {
      this.loanError = "Solo puedes reservar máximo 2 libros por préstamo.";
      return;
    }
    this.reservationCart = [...this.reservationCart, book];
    this.selectedBook = this.reservationCart[0];
    this.loanBarcode = this.selectedBook?.codigoBarrasDisponible || "";
    this.activeView = 'loan';
  }

  continueAddingBooks(): void {
    this.loanError = "";
    this.loanSuccess = "";
    this.activeView = 'catalog';
  }

  removeBookFromCart(book: Book): void {
    this.reservationCart = this.reservationCart.filter((item) => item.idLibro !== book.idLibro);
    this.selectedBook = this.reservationCart[0];
    this.loanBarcode = this.selectedBook?.codigoBarrasDisponible || "";
    if (this.reservationCart.length === 0) {
      this.cancelLoan();
    }
  }

  cancelLoan(): void {
    this.selectedBook = undefined;
    this.reservationCart = [];
    this.loanError = "";
    this.loanSuccess = "";
    this.loanBarcode = "";
    this.loanType = 'RECOJO_TIENDA';
    this.prepareDeliveryForm();
    this.lastLoan = undefined;
    this.activeView = 'catalog';
  }

  selectLoanType(type: 'RECOJO_TIENDA' | 'DELIVERY'): void {
    this.loanType = type;
    this.loanError = "";
    if (type === 'DELIVERY' && !this.deliveryFecha) {
      this.prepareDeliveryForm();
    }
  }

  calculateLoanDays(): void {
    if (!this.loanStartDate) {
      this.loanDays = 0;
      return;
    }

    const start = new Date(`${this.loanStartDate}T00:00:00`);
    const end = new Date(start);
    end.setDate(end.getDate() + 15);
    this.loanEndDate = this.formatDate(end);
    this.loanDays = 15;
  }

  confirmLoan(): void {
    this.calculateLoanDays();
    this.loanError = "";
    this.loanSuccess = "";

    const selectedBookIds = this.reservationCart
      .map((book) => book.idLibro)
      .filter((id): id is number => !!id);

    if (selectedBookIds.length === 0 || !this.selectedBook?.idLibro) {
      this.loanError = "Selecciona al menos un libro disponible.";
      return;
    }

    if (selectedBookIds.length > 2) {
      this.loanError = "Solo puedes reservar máximo 2 libros por préstamo.";
      return;
    }

    if (this.pendingFines.length > 0) {
      this.loanError = "No puedes reservar mas libros mientras tengas multas pendientes de pago.";
      return;
    }

    if (!this.loanEndDate) {
      this.loanError = "Selecciona una fecha de devolución.";
      return;
    }

    if (this.loanDays <= 0) {
      this.loanError = "La devolución debe ser posterior a la fecha de préstamo.";
      return;
    }

    if (this.loanDays > 15) {
      this.loanError = "El préstamo no puede superar 15 días.";
      return;
    }

    const delivery = this.loanType === 'DELIVERY' ? this.buildDeliveryPayload() : undefined;
    if (this.loanType === 'DELIVERY' && !delivery) {
      return;
    }

    this.requestingLoan = true;
    const requestedLoanType = this.loanType;
    this.loanService.requestLoan({
      idLibro: this.selectedBook.idLibro,
      idLibros: selectedBookIds,
      fechaPrestamo: this.loanStartDate,
      fechaLimite: this.loanEndDate,
      tipoPrestamo: this.loanType,
      delivery
    }).subscribe({
      next: (response) => {
        this.requestingLoan = false;
        this.lastLoan = response;
        this.loanBarcode = response.codigoBarras || this.loanBarcode;
        this.loanSuccess = response.message || "Reserva registrada correctamente.";
        this.openReservationNotice(requestedLoanType, response.titulo);
        this.loadAvailableBooks();
        this.loadMyLoans();
        this.selectedBook = undefined;
        this.reservationCart = [];
        this.loanBarcode = "";
        this.loanType = 'RECOJO_TIENDA';
        this.prepareDeliveryForm();
        this.activeView = 'myLoans';
      },
      error: (error) => {
        this.requestingLoan = false;
        this.loanError = error.message || "No se pudo registrar el préstamo.";
      }
    });
  }

  submitDelivery(): void {
    this.deliveryError = "";
    this.deliverySuccess = "";

    if (!this.lastLoan?.idPrestamo) {
      this.deliveryError = "Primero confirma el préstamo para registrar el delivery.";
      return;
    }

    if (!this.deliveryDireccion.trim() || !this.deliveryDistrito.trim()) {
      this.deliveryError = "Completa la dirección y el distrito.";
      return;
    }

    this.requestingDelivery = true;
    this.loanService.requestDelivery(this.lastLoan.idPrestamo, {
      direccion: this.deliveryDireccion,
      referencia: this.deliveryReferencia,
      distrito: this.deliveryDistrito,
      ciudad: this.deliveryCiudad || "Lima",
      fechaEntrega: this.deliveryFecha || undefined,
      turnoEntrega: this.deliveryTurno,
      observaciones: this.deliveryObservaciones
    }).subscribe({
      next: (response) => {
        this.requestingDelivery = false;
        this.deliverySuccess = response.message || "Delivery registrado como pendiente.";
        this.loadMyLoans();
      },
      error: (error) => {
        this.requestingDelivery = false;
        this.deliveryError = error.message || "No se pudo registrar el delivery.";
      }
    });
  }

  finishDelivery(): void {
    this.activeView = 'myLoans';
    this.loadMyLoans();
  }

  closeReservationNotice(): void {
    this.showReservationNotice = false;
  }

  goToMyLoansFromNotice(): void {
    this.closeReservationNotice();
    this.activeView = 'myLoans';
    this.loadMyLoans();
  }

  formatLoanType(value: string): string {
    return value === 'DELIVERY' ? 'Delivery' : 'Recojo en biblioteca';
  }

  get cartCount(): number {
    return this.reservationCart.length;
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
        this.currentPassword = "";
        this.newPassword = "";
        this.confirmPassword = "";
        this.passwordSuccess = "Contraseña actualizada correctamente.";
      },
      error: (error) => {
        this.savingPassword = false;
        this.passwordError = error.message || "No se pudo cambiar la contraseña.";
      }
    });
  }

  remainingDays(loan: LoanSummary): string {
    if (!loan.fechaLimite) {
      return '-';
    }
    const now = new Date();
    const limit = new Date(loan.fechaLimite);
    const diff = Math.ceil((limit.getTime() - now.getTime()) / (1000 * 60 * 60 * 24));
    if (diff < 0) {
      return 'Vencido';
    }
    return diff + 'd';
  }

  deliveryStatus(loan: LoanSummary): string {
    if (loan.tipoPrestamo !== 'DELIVERY') {
      return 'No aplica';
    }

    const map: Record<string, string> = {
      'PENDIENTE_PAGO': 'Pendiente de pago',
      'PENDIENTE_ENTREGA': 'Pendiente de entrega',
      'EN_PROCESO_ENVIO': 'En proceso de envio',
      'ENTREGADO': 'Entregado'
    };
    const estado = loan.estadoDelivery || 'PENDIENTE_PAGO';
    return map[estado.toUpperCase()] || estado;
  }

  canPayDelivery(loan: LoanSummary): boolean {
    return loan.tipoPrestamo === 'DELIVERY'
      && (!!loan.idDelivery || !!loan.idReserva)
      && (loan.estadoDelivery || '').toUpperCase() === 'PENDIENTE_PAGO'
      && this.isFirstDeliveryPaymentRow(loan);
  }

  shouldShowDeliveryAmount(loan: LoanSummary): boolean {
    return loan.tipoPrestamo === 'DELIVERY' && this.isFirstDeliveryPaymentRow(loan);
  }

  deliveryAmount(loan: LoanSummary): number {
    if (loan.montoDelivery) {
      return Number(loan.montoDelivery);
    }
    const groupSize = this.activeLoans.filter((item) =>
      item.tipoPrestamo === 'DELIVERY' && this.deliveryPaymentKey(item) === this.deliveryPaymentKey(loan)
    ).length;
    return 10 + Math.max(groupSize - 1, 0) * 5;
  }

  activityStatus(loan: LoanSummary): string {
    if (loan.tipoPrestamo === 'DELIVERY') {
      return this.deliveryStatus(loan);
    }
    const estado = loan.estadoReserva || loan.estadoPrestamo;
    if (!estado) return 'Pendiente';
    const map: Record<string, string> = {
      'PENDIENTE': 'Pendiente',
      'ENTREGADO': 'Entregado',
      'DEVUELTO': 'Devuelto'
    };
    return map[estado.toUpperCase()] || estado;
  }

  get availableBooks(): Book[] {
    return this.books.filter((book) => book.disponible !== false);
  }

  get unavailableBooks(): Book[] {
    return this.books.filter((book) => book.disponible === false);
  }

  get activeLoans(): LoanSummary[] {
    return this.myLoans.filter((loan) => !this.isHistoryLoan(loan));
  }

  get returnedLoans(): LoanSummary[] {
    return this.myLoans.filter((loan) => (loan.estadoPrestamo || '').toUpperCase() === 'DEVUELTO');
  }

  get filteredReturnedLoans(): LoanSummary[] {
    const start = this.parseDateOnly(this.returnStartDate);
    const end = this.parseDateOnly(this.returnEndDate);

    return this.returnedLoans.filter((loan) => {
      const returnDate = this.parseDateOnly(loan.fechaDevolucion);
      if (!returnDate) return false;
      if (start && returnDate < start) return false;
      if (end && returnDate > end) return false;
      return true;
    });
  }

  resetReturnRange(): void {
    const range = this.currentWeekRange();
    this.returnStartDate = range.start;
    this.returnEndDate = range.end;
  }

  get loanHistory(): LoanSummary[] {
    return this.myLoans.filter((loan) => this.isHistoryLoan(loan));
  }

  get filteredLoanHistory(): LoanSummary[] {
    const start = this.parseDateOnly(this.loanHistoryStartDate);
    const end = this.parseDateOnly(this.loanHistoryEndDate);

    return this.loanHistory.filter((loan) => {
      const loanDate = this.parseDateOnly(loan.fechaPrestamo);
      if (!loanDate) return false;
      if (start && loanDate < start) return false;
      if (end && loanDate > end) return false;
      return true;
    });
  }

  resetLoanHistoryRange(): void {
    const range = this.currentWeekRange();
    this.loanHistoryStartDate = range.start;
    this.loanHistoryEndDate = range.end;
  }

  historyStatus(loan: LoanSummary): string {
    const estadoPrestamo = (loan.estadoPrestamo || '').toUpperCase();
    const estadoReserva = (loan.estadoReserva || '').toUpperCase();

    if (estadoPrestamo === 'DEVUELTO') {
      return 'Devuelto';
    }

    const map: Record<string, string> = {
      CONFIRMADA: 'Confirmada',
      CANCELADA: 'Cancelada',
      VENCIDA: 'Vencida',
      PAGADA: 'Pagada'
    };

    return map[estadoReserva] || this.activityStatus(loan);
  }

  historyStatusClass(loan: LoanSummary): string {
    const estado = ((loan.estadoPrestamo || loan.estadoReserva || '')).toUpperCase();
    if (estado === 'DEVUELTO' || estado === 'CONFIRMADA' || estado === 'PAGADA') {
      return 'badge-disponible';
    }
    if (estado === 'VENCIDA') {
      return 'badge-atrasado';
    }
    return 'badge-prestado';
  }

  get pendingFines(): Fine[] {
    return this.myFines.filter((fine) => (fine.estado || '').toUpperCase() !== 'PAGADA');
  }

  get billboardBooks(): Book[] {
    return [...this.books].sort((a, b) => (b.idLibro || 0) - (a.idLibro || 0)).slice(0, 4);
  }

  private applyBookFilter(): void {
    if (this.bookFilter === 'disponibles') {
      this.visibleBooks = this.availableBooks;
      return;
    }

    if (this.bookFilter === 'nodisponibles') {
      this.visibleBooks = this.unavailableBooks;
      return;
    }

    this.visibleBooks = [...this.books];
  }

  private updateCategories(books: Book[]): void {
    const defaults = ["Literatura", "Historia", "Ciencia", "Tecnologia", "Arte", "Infantil", "Referencia", "Educacion"];
    const fromBooks = books
      .map((book) => book.categoria?.trim())
      .filter((item): item is string => !!item);

    this.categories = Array.from(new Set([...defaults, ...fromBooks]))
      .sort((first, second) => first.localeCompare(second));
  }

  private loadCurrentUser(): void {
    const numeroDocumento = this.loginService.username;

    if (!numeroDocumento) {
      return;
    }

    this.userService.getMiCuenta().subscribe({
      next: (user) => {
        this.applyUserToAccount(user);
      },
      error: () => {
        this.displayName = numeroDocumento;
        this.userInitials = this.buildInitials("", "", numeroDocumento);
      }
    });
  }

  private applyUserToAccount(user: Usuario): void {
    const firstname = user.firstname?.trim() || "";
    const lastname = user.lastname?.trim() || "";
    const fullName = `${firstname} ${lastname}`.trim();

    this.accountFirstname = firstname;
    this.accountLastname = lastname;
    this.accountDocument = user.numeroDocumento || "";
    this.accountType = user.documentType || "";
    this.accountEmail = user.email || "";
    this.accountPhone = user.phone || "";
    this.accountCreated = user.fechaRegistro || "";
    this.displayName = fullName || user.numeroDocumento || "Usuario BNP";
    this.userInitials = this.buildInitials(firstname, lastname, user.numeroDocumento);
  }

  private loadMyLoans(): void {
    this.loadingLoans = true;
    this.loanService.listMyLoans().subscribe({
      next: (loans) => {
        this.myLoans = loans;
        this.loadingLoans = false;
      },
      error: () => {
        this.myLoans = [];
        this.loadingLoans = false;
      }
    });
  }

  private isHistoryLoan(loan: LoanSummary): boolean {
    const estadoPrestamo = (loan.estadoPrestamo || '').toUpperCase();
    const estadoReserva = (loan.estadoReserva || '').toUpperCase();
    return estadoPrestamo === 'DEVUELTO'
      || ['CONFIRMADA', 'CANCELADA', 'VENCIDA'].includes(estadoReserva);
  }

  payFine(fine: Fine): void {
    this.openPaymentModal('MULTA', fine.idMulta, fine.monto);
  }

  syncMercadoPagoPayment(): void {
    const paymentId = this.mercadoPagoPaymentIdToSync.trim();
    this.fineError = "";
    this.fineSuccess = "";

    if (!paymentId) {
      this.fineError = "Ingresa el número de transacción de Mercado Pago.";
      return;
    }

    this.syncingMercadoPagoPayment = true;
    this.loanService.confirmMercadoPagoPayment({
      paymentId,
      status: 'approved'
    }).subscribe({
      next: () => {
        this.syncingMercadoPagoPayment = false;
        this.mercadoPagoPaymentIdToSync = "";
        this.fineSuccess = "Pago sincronizado con Mercado Pago.";
        this.loadMyFines();
        this.loadAvailableBooks();
      },
      error: (error) => {
        this.syncingMercadoPagoPayment = false;
        this.fineError = error.message || "No se pudo sincronizar el pago.";
      }
    });
  }

  payDelivery(loan: LoanSummary): void {
    if (!loan.idDelivery && !loan.idReserva) {
      return;
    }
    const tipo = loan.idDelivery ? 'DELIVERY' : 'RESERVA_DELIVERY';
    const ref = loan.idDelivery || loan.idReserva!;
    this.openPaymentModal(tipo, ref, this.deliveryAmount(loan));
  }

  private deliveryPaymentKey(loan: LoanSummary): string {
    if (loan.idDelivery) {
      return `delivery-${loan.idDelivery}`;
    }
    if (loan.grupoReserva) {
      return `reserva-grupo-${loan.grupoReserva}`;
    }
    return `reserva-${loan.idReserva || loan.idEjemplar}`;
  }

  private isFirstDeliveryPaymentRow(loan: LoanSummary): boolean {
    const key = this.deliveryPaymentKey(loan);
    return this.activeLoans.findIndex((item) =>
      item.tipoPrestamo === 'DELIVERY' && this.deliveryPaymentKey(item) === key
    ) === this.activeLoans.indexOf(loan);
  }

  formatMoney(value?: number): string {
    return `S/ ${Number(value || 0).toFixed(2)}`;
  }

  onCardNumberChange(value: string): void {
    this.cardNumber = value.replace(/[^\d]/g, '').replace(/(.{4})/g, '$1 ').trim();
  }

  onCardExpiryChange(value: string): void {
    this.cardExpiry = value.replace(/[^\d]/g, '').replace(/^(\d{2})/, '$1/').substring(0, 5);
  }

  onCardCvvChange(value: string): void {
    this.cardCvv = value.replace(/\D/g, '');
  }

  openPaymentModal(type: 'MULTA' | 'DELIVERY' | 'RESERVA_DELIVERY', ref: number, amount: number): void {
    this.paymentType = type;
    this.paymentRef = ref;
    this.paymentAmount = amount;
    this.cardNumber = "";
    this.cardExpiry = "";
    this.cardCvv = "";
    this.cardHolder = "";
    this.paymentProcessing = true;
    this.paymentModalError = "";
    this.showPaymentModal = true;
    this.redirectToMercadoPago();
  }

  closePaymentModal(): void {
    if (this.paymentProcessing) {
      return;
    }
    this.showPaymentModal = false;
    this.paymentRef = null;
  }

  redirectToMercadoPago(): void {
    if (!this.paymentRef) {
      this.paymentProcessing = false;
      this.paymentModalError = "Selecciona un pago válido.";
      return;
    }

    this.loanService.createMercadoPagoPreference({
      tipo: this.paymentType,
      idReferencia: this.paymentRef
    }).subscribe({
      next: (preference) => {
        const checkoutUrl = preference.sandboxInitPoint || preference.initPoint;
        if (!checkoutUrl) {
          this.paymentProcessing = false;
          this.paymentModalError = "Mercado Pago no devolvio una URL de checkout.";
          return;
        }
        this.savePendingMercadoPagoReference(preference.externalReference);
        window.location.href = checkoutUrl;
      },
      error: (error) => {
        this.paymentProcessing = false;
        this.paymentModalError = error.message || "No se pudo abrir Mercado Pago.";
      }
    });
  }

  submitPayment(): void {
    this.paymentModalError = "";

    const numberClean = this.cardNumber.replace(/\s/g, "");
    if (numberClean.length < 13 || numberClean.length > 19 || !/^\d+$/.test(numberClean)) {
      this.paymentModalError = "Número de tarjeta inválido.";
      return;
    }

    if (!/^\d{2}\/\d{2}$/.test(this.cardExpiry)) {
      this.paymentModalError = "Fecha de expiracion invalida (MM/YY).";
      return;
    }

    const [mm, yy] = this.cardExpiry.split("/").map(Number);
    const now = new Date();
    const currentYear = now.getFullYear() % 100;
    const currentMonth = now.getMonth() + 1;
    if (mm < 1 || mm > 12 || yy < currentYear || (yy === currentYear && mm < currentMonth)) {
      this.paymentModalError = "La tarjeta esta vencida.";
      return;
    }

    if (!/^\d{3,4}$/.test(this.cardCvv)) {
      this.paymentModalError = "CVV inválido.";
      return;
    }

    if (!this.cardHolder.trim()) {
      this.paymentModalError = "Ingresa el nombre del titular.";
      return;
    }

    this.paymentProcessing = true;
    const paymentData = {
      numeroTarjeta: numberClean,
      titular: this.cardHolder.trim(),
      fechaExpiracion: this.cardExpiry,
      cvv: this.cardCvv
    };

    if (this.paymentType === 'MULTA') {
      this.loanService.payFine(this.paymentRef!, paymentData).subscribe({
        next: (updatedFine) => {
          this.myFines = this.myFines.map((item) =>
            item.idMulta === updatedFine.idMulta ? updatedFine : item
          );
          this.fineSuccess = "Multa pagada correctamente.";
          this.closePaymentModal();
          this.loadAvailableBooks();
        },
        error: (error) => {
          this.paymentProcessing = false;
          this.paymentModalError = error.message || "No se pudo procesar el pago.";
        }
      });
    } else if (this.paymentType === 'DELIVERY') {
      this.loanService.payDelivery(this.paymentRef!, paymentData).subscribe({
        next: () => {
          this.closePaymentModal();
          this.loadMyLoans();
        },
        error: (err) => {
          this.paymentProcessing = false;
          this.paymentModalError = err.message || "No se pudo procesar el pago.";
        }
      });
    } else {
      this.loanService.payReservationDelivery(this.paymentRef!, paymentData).subscribe({
        next: () => {
          this.closePaymentModal();
          this.loadMyLoans();
        },
        error: (err) => {
          this.paymentProcessing = false;
          this.paymentModalError = err.message || "No se pudo procesar el pago.";
        }
      });
    }
  }

  private handleMercadoPagoReturn(): void {
    if (this.mercadoPagoReturnHandled) {
      return;
    }

    const params = this.route.snapshot.queryParamMap;
    const mpResult = params.get('mp_result');
    const externalReference = params.get('external_reference') || undefined;
    const paymentId = params.get('payment_id') || params.get('collection_id') || undefined;
    const status = params.get('status') || undefined;
    const collectionStatus = params.get('collection_status') || mpResult || undefined;
    if (!externalReference && !paymentId) {
      return;
    }

    this.mercadoPagoReturnHandled = true;
    const finalStatus = status || collectionStatus;

    if (mpResult === 'failure' || finalStatus === 'rejected' || finalStatus === 'cancelled') {
      this.fineError = "Mercado Pago rechazo o cancelo el pago.";
      this.router.navigate(['/inicio'], { replaceUrl: true });
      return;
    }

    this.loanService.confirmMercadoPagoPayment({
      externalReference,
      paymentId,
      status,
      collectionStatus
    }).subscribe({
      next: () => {
        this.fineSuccess = "Pago confirmado con Mercado Pago.";
        this.deliveryPaymentError = "";
        if (externalReference) {
          this.removePendingMercadoPagoReference(externalReference);
        }
        this.loadMyLoans();
        this.loadMyFines();
        this.loadAvailableBooks();
        this.router.navigate(['/inicio'], { replaceUrl: true });
      },
      error: (error) => {
        this.fineError = error.message || "No se pudo confirmar el pago de Mercado Pago.";
        this.router.navigate(['/inicio'], { replaceUrl: true });
      }
    });
  }

  private syncPendingMercadoPagoPayments(): void {
    const references = this.getPendingMercadoPagoReferences();
    if (references.length === 0) {
      return;
    }

    references.forEach((externalReference) => {
      this.loanService.confirmMercadoPagoPayment({ externalReference }).subscribe({
        next: () => {
          this.removePendingMercadoPagoReference(externalReference);
          this.fineSuccess = "Pago confirmado con Mercado Pago.";
          this.deliveryPaymentError = "";
          this.loadMyLoans();
          this.loadMyFines();
          this.loadAvailableBooks();
        },
        error: () => {
          // El pago puede seguir pendiente o cancelado; se conserva para revisarlo al volver al panel.
        }
      });
    });
  }

  private savePendingMercadoPagoReference(externalReference?: string): void {
    if (!externalReference) {
      return;
    }
    const references = this.getPendingMercadoPagoReferences();
    if (!references.includes(externalReference)) {
      references.push(externalReference);
      localStorage.setItem(this.mercadoPagoPendingKey, JSON.stringify(references));
    }
  }

  private removePendingMercadoPagoReference(externalReference: string): void {
    const references = this.getPendingMercadoPagoReferences()
      .filter((reference) => reference !== externalReference);
    localStorage.setItem(this.mercadoPagoPendingKey, JSON.stringify(references));
  }

  private getPendingMercadoPagoReferences(): string[] {
    try {
      const raw = localStorage.getItem(this.mercadoPagoPendingKey);
      const parsed = raw ? JSON.parse(raw) : [];
      return Array.isArray(parsed) ? parsed.filter((item) => typeof item === 'string') : [];
    } catch {
      return [];
    }
  }

  private loadMyFines(): void {
    this.loadingFines = true;
    this.loanService.listMyFines().subscribe({
      next: (fines) => {
        this.myFines = fines;
        this.loadingFines = false;
      },
      error: () => {
        this.myFines = [];
        this.loadingFines = false;
      }
    });
  }

  private loadNotifications(): void {
    this.userService.listarMisNotificaciones().subscribe({
      next: (notifications) => {
        this.notifications = notifications;
      },
      error: () => {
        this.notifications = [];
      }
    });
  }

  private prepareDeliveryForm(): void {
    const date = new Date();
    date.setDate(date.getDate() + 1);
    this.deliveryDireccion = "";
    this.deliveryDistrito = "";
    this.deliveryReferencia = "";
    this.deliveryCiudad = "Lima";
    this.deliveryFecha = this.formatDate(date);
    this.deliveryTurno = "Manana";
    this.deliveryObservaciones = "";
    this.deliveryError = "";
    this.deliverySuccess = "";
  }

  private buildDeliveryPayload(): DeliveryRequest | undefined {
    if (!this.deliveryDireccion.trim() || !this.deliveryDistrito.trim()) {
      this.loanError = "Completa la dirección y el distrito para el delivery.";
      return undefined;
    }

    return {
      direccion: this.deliveryDireccion,
      referencia: this.deliveryReferencia,
      distrito: this.deliveryDistrito,
      ciudad: this.deliveryCiudad || "Lima",
      fechaEntrega: this.deliveryFecha || undefined,
      turnoEntrega: this.deliveryTurno,
      observaciones: this.deliveryObservaciones
    };
  }

  private buildInitials(firstname: string, lastname: string, fallback: string): string {
    const initials = `${firstname.charAt(0)}${lastname.charAt(0)}`.trim();

    if (initials) {
      return initials.toUpperCase();
    }

    return (fallback || "U").charAt(0).toUpperCase();
  }

  private openReservationNotice(type: 'RECOJO_TIENDA' | 'DELIVERY', title: string): void {
    if (type === 'DELIVERY') {
      this.reservationNoticeTitle = "Reserva delivery registrada";
      this.reservationNoticeMessage = `Reservaste "${title}". Debes pagar el delivery dentro de 24 horas; si no se paga, la solicitud se cancela automaticamente y el ejemplar vuelve a estar disponible.`;
    } else {
      this.reservationNoticeTitle = "Reserva para recojo registrada";
      this.reservationNoticeMessage = `Reservaste "${title}". Tienes 72 horas para acercarte a biblioteca y confirmar el recojo; si no se confirma, la solicitud se cancela automaticamente.`;
    }
    this.showReservationNotice = true;
  }

  private initializeLoanHistoryRange(): void {
    if (this.loanHistoryStartDate && this.loanHistoryEndDate) {
      return;
    }

    const range = this.currentWeekRange();
    this.loanHistoryStartDate = range.start;
    this.loanHistoryEndDate = range.end;
  }

  private initializeReturnRange(): void {
    if (this.returnStartDate && this.returnEndDate) {
      return;
    }

    const range = this.currentWeekRange();
    this.returnStartDate = range.start;
    this.returnEndDate = range.end;
  }

  private currentWeekRange(): { start: string; end: string } {
    const end = new Date();
    const start = new Date();
    start.setDate(end.getDate() - 7);
    return {
      start: this.formatDate(start),
      end: this.formatDate(end)
    };
  }

  private parseDateOnly(value?: string): Date | null {
    if (!value) {
      return null;
    }

    const [year, month, day] = value.substring(0, 10).split('-').map(Number);
    if (!year || !month || !day) {
      return null;
    }

    return new Date(year, month - 1, day);
  }

  private formatDate(date: Date): string {
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
  }
}


