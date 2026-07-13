import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { DeliveryRequest, DeliveryResponse, Fine, LoanRequest, LoanResponse, LoanSummary, MercadoPagoConfirmRequest, MercadoPagoPreferenceRequest, MercadoPagoPreferenceResponse, PaymentRequest, ReturnRequest, ReturnResponse, UsuarioResumen } from './loan';

@Injectable({
  providedIn: 'root'
})
export class LoanService {
  private readonly baseUrl = environment.urlApi + 'prestamos';
  private readonly paymentUrl = environment.urlApi + 'pagos';

  constructor(private http: HttpClient) { }

  requestLoan(request: LoanRequest): Observable<LoanResponse> {
    return this.http.post<LoanResponse>(this.baseUrl, request).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudo registrar la reserva.');
        return throwError(() => new Error(message));
      })
    );
  }

  requestDelivery(idPrestamo: number, request: DeliveryRequest): Observable<DeliveryResponse> {
    return this.http.post<DeliveryResponse>(`${this.baseUrl}/${idPrestamo}/delivery`, request).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudo registrar el delivery.');
        return throwError(() => new Error(message));
      })
    );
  }

  listMyLoans(): Observable<LoanSummary[]> {
    return this.http.get<LoanSummary[]>(`${this.baseUrl}/mis-prestamos`).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudieron cargar tus préstamos.');
        return throwError(() => new Error(message));
      })
    );
  }

  findByUserDni(numeroDocumento: string): Observable<LoanSummary[]> {
    return this.http.get<LoanSummary[]>(`${this.baseUrl}/usuario/${numeroDocumento}`).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudieron cargar los préstamos del usuario.');
        return throwError(() => new Error(message));
      })
    );
  }

  findReturnDetailsByUserDni(numeroDocumento: string): Observable<LoanSummary[]> {
    return this.http.get<LoanSummary[]>(`${this.baseUrl}/devoluciones/usuario/${numeroDocumento}`).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudieron cargar los libros pendientes de devolución.');
        return throwError(() => new Error(message));
      })
    );
  }

  listUsersWithActiveReservations(): Observable<UsuarioResumen[]> {
    return this.http.get<UsuarioResumen[]>(`${this.baseUrl}/reservas/usuarios`).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudieron cargar los usuarios con reservas.');
        return throwError(() => new Error(message));
      })
    );
  }

  countActiveLoans(): Observable<number> {
    return this.http.get<number>(`${this.baseUrl}/activos/count`).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudo obtener el conteo de préstamos activos.');
        return throwError(() => new Error(message));
      })
    );
  }

  listUsersWithActiveLoans(): Observable<UsuarioResumen[]> {
    return this.http.get<UsuarioResumen[]>(`${this.baseUrl}/activos/usuarios`).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudieron cargar los usuarios con préstamos activos.');
        return throwError(() => new Error(message));
      })
    );
  }

  sendReminders(): Observable<number> {
    return this.http.post<number>(`${this.baseUrl}/recordatorios`, {}).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudieron enviar los recordatorios.');
        return throwError(() => new Error(message));
      })
    );
  }

  listEmployeeLoans(): Observable<LoanSummary[]> {
    return this.http.get<LoanSummary[]>(`${this.baseUrl}/empleado/mis-prestamos`).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudieron cargar los préstamos realizados.');
        return throwError(() => new Error(message));
      })
    );
  }

  markDelivered(idPrestamo: number): Observable<LoanSummary> {
    return this.http.put<LoanSummary>(`${this.baseUrl}/${idPrestamo}/entregar`, {}).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudo marcar el préstamo como entregado.');
        return throwError(() => new Error(message));
      })
    );
  }

  confirmReservation(idReserva: number): Observable<LoanSummary> {
    return this.http.put<LoanSummary>(`${this.baseUrl}/reservas/${idReserva}/confirmar`, {}).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudo confirmar la reserva.');
        return throwError(() => new Error(message));
      })
    );
  }

  cancelReservation(idReserva: number): Observable<LoanSummary> {
    return this.http.put<LoanSummary>(`${this.baseUrl}/reservas/${idReserva}/cancelar`, {}).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudo cancelar la reserva.');
        return throwError(() => new Error(message));
      })
    );
  }

  registerReturn(idPrestamo: number, request: ReturnRequest): Observable<ReturnResponse> {
    return this.http.post<ReturnResponse>(`${this.baseUrl}/${idPrestamo}/devolucion`, request).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudo registrar la devolución.');
        return throwError(() => new Error(message));
      })
    );
  }

  listFines(): Observable<Fine[]> {
    return this.http.get<Fine[]>(`${this.baseUrl}/multas`).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudieron cargar las multas.');
        return throwError(() => new Error(message));
      })
    );
  }

  listMyFines(): Observable<Fine[]> {
    return this.http.get<Fine[]>(`${this.baseUrl}/mis-multas`).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudieron cargar tus multas.');
        return throwError(() => new Error(message));
      })
    );
  }

  payFine(idMulta: number, payment: PaymentRequest): Observable<Fine> {
    return this.http.put<Fine>(`${this.baseUrl}/multas/${idMulta}/pagar`, payment).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudo pagar la multa.');
        return throwError(() => new Error(message));
      })
    );
  }

  payDelivery(idDelivery: number, payment: PaymentRequest): Observable<LoanSummary> {
    return this.http.put<LoanSummary>(`${this.baseUrl}/delivery/${idDelivery}/pagar`, payment).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudo pagar el delivery.');
        return throwError(() => new Error(message));
      })
    );
  }

  payReservationDelivery(idReserva: number, payment: PaymentRequest): Observable<void> {
    return this.http.put<void>(`${this.baseUrl}/reservas/${idReserva}/delivery/pagar`, payment).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudo pagar el delivery.');
        return throwError(() => new Error(message));
      })
    );
  }

  createMercadoPagoPreference(request: MercadoPagoPreferenceRequest): Observable<MercadoPagoPreferenceResponse> {
    return this.http.post<MercadoPagoPreferenceResponse>(`${this.paymentUrl}/mercado-pago/preferencia`, request).pipe(
      catchError((error) => {
        const message = error.error?.message
          || (typeof error.error === 'string' ? error.error : '')
          || error.message
          || 'No se pudo crear el pago en Mercado Pago.';
        return throwError(() => new Error(message));
      })
    );
  }

  confirmMercadoPagoPayment(request: MercadoPagoConfirmRequest): Observable<void> {
    return this.http.post<void>(`${this.paymentUrl}/mercado-pago/confirmar`, request).pipe(
      catchError((error) => {
        const message = error.error?.message || (typeof error.error === 'string' ? error.error : 'No se pudo confirmar el pago de Mercado Pago.');
        return throwError(() => new Error(message));
      })
    );
  }
}
